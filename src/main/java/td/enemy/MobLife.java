package td.enemy;

import td.damage.DamageMix;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;

import java.util.List;
import java.util.OptionalLong;

/**
 * Where one mob is in its life: waiting out its spawn delay, live on or off the board or away from it, or dead and fading, and what
 * became of it. It enters when its delay runs out, and its end goes to the roster once, as the death moment its fade
 * and what fires on death follow.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobLife {

    private final EnemyRoster roster;
    private final long id;
    private final OptionalLong caller;
    private final MobMoments moments;
    private final MobPhase phase;
    private final MobFight fight;
    private final MobErrand errand;
    private final MobHealth health;

    private Stage stage;
    private Fate fate = Fate.ALIVE;
    // Only meaningful while LIVE: off-board mobs walk in from and out to off-screen untargetable.
    private boolean onBoard = true;
    private int delay;
    private long entryOrdinal;
    private int ticksLived;
    private int ticksOnBoard;
    /** The piece of its course it has last been on the board on. */
    private int pieceOnBoard;
    private int tenthsLost;

    MobLife(long id, EnemyDefinition definition, SpawnParameters spawn, EnemyRoster roster, MobMoments moments, MobHealth health) {
        this.roster = roster;
        this.id = id;
        this.caller = spawn.caller();
        this.moments = moments;
        this.health = health;
        this.phase = new MobPhase(definition.phases(), health, moments, spawn.split().map(SplitBirth::phase).orElse(0));
        this.fight = MobFight.of(id, definition, spawn, roster);
        this.errand = MobErrand.of(definition.abilities());
        this.delay = spawn.delayTicks();
        // From the rounded tick count, not the slot position: a fractional delay can round to zero
        // ticks, and an inactive mob with no delay to count down would never activate.
        this.stage = spawn.delayTicks() > 0 ? Stage.WAITING : Stage.LIVE;
        this.entryOrdinal = this.stage == Stage.LIVE ? roster.recordEntry() : 0;
    }

    /** Which phase of its fight it is in, if it is a boss. */
    MobPhase phase() {
        return this.phase;
    }

    /** Once per live tick, on {@code piece} of its course: follows its fight through its phases, as {@link MobPhase#follow} says. */
    boolean followPhase(int gameTime, int piece) {
        if (this.onBoard) {
            this.pieceOnBoard = piece;
        }
        int lost = HurtMarksTrait.passedAt(this.health.lowest());
        if (lost > this.tenthsLost) {
            this.tenthsLost = lost;
            this.moments.record(Moment.TENTH_LOST, gameTime);
        }
        return this.phase.follow(gameTime, this.ticksOnBoard, this.called().called(), this.pieceOnBoard);
    }

    /** Once per live tick, after its {@code abilities}: the game stands still for its phase, once it is not {@code inIce}. */
    void standStill(PhaseTurn turn, MobAbilities abilities, boolean inIce) {
        if (this.phase.owesTurn() && !inIce && !abilities.waitsToBegin(this.phase.reached())) {
            this.phase.standStill(turn);
        }
    }

    /** Once per tick it is dead and listed; {@code now} on the one that shows it died, when a fight that ends with it takes {@code turn}. */
    void followEnd(boolean now, PhaseTurn turn) {
        if (!now) {
            this.phase.liesStill();
        } else if (this.fate == Fate.KILLED && !this.fight.goesOn()) {
            this.phase.fell(turn);
        }
    }

    /** How many tenths of its health it has ever lost. */
    int tenthsLost() {
        return this.tenthsLost;
    }

    /** What became of the bodies it called. */
    CalledTally called() {
        return this.roster.calledBy(this.id);
    }

    /** The bodies it called that are still listed, dead ones too, in the order they came. */
    List<DefinedEnemyMob> calledBodies() {
        return this.roster.bodiesCalledBy(this.id);
    }

    /** The fight it is a body of. */
    MobFight fight() {
        return this.fight;
    }

    /** Those it sends in its place, and whether it is away: a live mob that is nowhere, which the roster keeps counting. */
    MobErrand errand() {
        return this.errand;
    }

    /** Whether {@code mob}, whose life this is, is away through this tick. */
    boolean keepsAway(DefinedEnemyMob mob, int gameTime) {
        return this.errand.keepsAway(mob, this.roster, gameTime);
    }

    /** The damage that has reached its health. */
    DamageMix taken() {
        return this.health.taken();
    }

    boolean isWaiting() {
        return this.stage == Stage.WAITING;
    }

    boolean isDead() {
        return this.stage == Stage.DEAD;
    }

    /** Spawned, on the board, alive and not away. */
    boolean isReachable() {
        return this.stage == Stage.LIVE && this.onBoard && !this.errand.isAway();
    }

    boolean isOnBoard() {
        return this.onBoard;
    }

    Fate fate() {
        return this.fate;
    }

    long entryOrdinal() {
        return this.entryOrdinal;
    }

    /** The live ticks it has had since it entered. */
    int ticksLived() {
        return this.ticksLived;
    }

    /** A tick of its spawn delay; whether it entered with it. */
    boolean countDown() {
        this.delay--;
        if (this.delay != 0) {
            return false;
        }
        this.stage = Stage.LIVE;
        this.entryOrdinal = this.roster.recordEntry();
        return true;
    }

    /** A live tick that left it on the board, or off it; its health is written down now and then. */
    void liveTick(boolean nowOnBoard) {
        this.onBoard = nowOnBoard;
        this.ticksLived++;
        this.ticksOnBoard += nowOnBoard ? 1 : 0;
        if (this.ticksLived % MobHealth.SAMPLE_TICKS == 0) {
            this.health.record();
        }
    }

    /** {@code walk} died to damage: the roster pays its bounty and its score, and the fade starts. */
    void killed(EnemyWalk walk) {
        this.end(Fate.KILLED, walk);
    }

    /**
     * {@code walk} reached the end: the roster takes a life and the score its bounty would have paid, and it fades
     * like a kill. It does not loop back, so no tower gets a second chance at its bounty.
     */
    void leaked(EnemyWalk walk) {
        this.end(Fate.LEAKED, walk);
    }

    /** It was replaced by its own spawn: it is gone, but neither killed nor leaked. */
    void hatched() {
        this.fate = Fate.HATCHED;
    }

    private void end(Fate how, EnemyWalk walk) {
        this.stage = Stage.DEAD;
        this.moments.markPending(Moment.DEATH);
        this.phase.ended();
        this.fate = how;
        this.roster.reportEnded(walk);
        this.caller.ifPresent(by -> this.roster.calledEnded(by, how));
    }

    private enum Stage {
        /** Counting down its spawn delay: not on the board yet. */
        WAITING,
        LIVE,
        /** Fading out; stays in the roster until the fade completes. */
        DEAD
    }
}
