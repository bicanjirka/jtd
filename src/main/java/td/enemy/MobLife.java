package td.enemy;

import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;
import td.util.TickRate;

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
    private final MobHealth health;

    private Stage stage;
    private Fate fate = Fate.ALIVE;
    // Only meaningful while LIVE: a mob walking in from or out to off-screen is untargetable, and so is one the roster
    // lists no more.
    private boolean onBoard = true;
    private boolean listed = true;
    private int delay;
    private long entryOrdinal;
    private int ticksLived;
    /** Counts from spawn, so a fresh mob does not trivially satisfy an idle threshold. */
    private int ticksSinceLastHit;
    private int ticksOnBoard;
    /** The piece of its course it has last been on the board on. */
    private int pieceOnBoard;
    private MobErrand errand = MobErrand.none();
    private int sentInPlace;
    /** A body stood again in its place once it was killed. */
    private boolean rose;
    /** It died because the one that called it did. */
    private boolean fell;

    MobLife(long id, EnemyDefinition definition, SpawnParameters spawn, EnemyRoster roster, MobMoments moments,
            int healthPoints) {
        this.roster = roster;
        this.id = id;
        this.caller = spawn.caller();
        this.moments = moments;
        this.health = new MobHealth(DamageUnits.ofPoints(healthPoints));
        this.phase = new MobPhase(definition.fight().phases(), this.health, moments, spawn.split().map(SplitBirth::phase).orElse(0));
        this.fight = MobFight.of(id, definition, spawn, roster);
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
        return this.phase.isFight() && this.phase.follow(gameTime, this.ticksOnBoard, this.called(), this.pieceOnBoard);
    }

    /**
     * Once per live tick, after the abilities of {@code mob}, whose life this is: its fight follows the shields on it, and
     * the game stands still for its phase, once it is out of ice, by {@code turn}.
     */
    void fightOn(DefinedEnemyMob mob, PhaseTurn turn, int gameTime) {
        if (!this.phase.isFight()) {
            return;
        }
        this.phase.followShields(mob.hasEffect(EffectKind.SHIELD), this.moments.isNow(Moment.SHIELD_BROKEN, gameTime));
        if (this.phase.owesTurn() && !mob.hasEffect(EffectKind.FREEZE) && !mob.abilities().waitsToBegin(this.phase.reached())) {
            this.phase.standStill(turn);
        }
    }

    MobHealth health() {
        return this.health;
    }

    /** Once per tick it is dead and listed; {@code now} on the one that shows it died, when a fight that ends with it takes {@code turn}. */
    void followEnd(boolean now, PhaseTurn turn) {
        if (!now) {
            this.phase.liesStill();
        } else if (this.fate == Fate.KILLED && !this.fight.goesOn()) {
            this.phase.fell(turn);
        }
    }

    /** Every enemy alive and on the board, itself among them if it is. */
    List<DefinedEnemyMob> board() {
        return this.roster.allOnBoard();
    }

    /** The roster it is listed in. */
    EnemyRoster roster() {
        return this.roster;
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
        if (!this.errand.isAway()) {
            return false;
        }
        MobErrand before = this.errand;
        this.errand = before.aTickLater(this.roster);
        if (!this.errand.isAway()) {
            before.comeBack(mob, gameTime);
        }
        return this.errand.isAway();
    }

    /** {@code others} were sent in its place, as {@link MobErrand#sending} says. */
    void sendsInPlace(List<DefinedEnemyMob> others, Homecoming back) {
        this.errand = MobErrand.sending(others, back);
        this.sentInPlace++;
    }

    /** How often others were sent in its place so far. */
    int sentInPlace() {
        return this.sentInPlace;
    }

    /** It is taken off the board for {@code ticks}, as {@link MobErrand#away} says. */
    void goesAway(int ticks, Homecoming back) {
        this.errand = MobErrand.away(ticks, back);
    }

    /** It steps off the board for {@code ticks}. */
    void stepsOff(int ticks) {
        this.errand = this.errand.steppingOff(ticks);
    }

    /** The damage that has reached its health. */
    DamageMix taken() {
        return this.health.taken();
    }

    /** Whether it is still to enter, and will within {@code ticks}. */
    boolean entersWithin(int ticks) {
        return this.isWaiting() && this.delay <= ticks;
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

    /** What it has been through so far, {@code dodges} hits dodged among it. */
    EnemyRecord record(int dodges) {
        return new EnemyRecord(Math.round(DamageUnits.inPoints(this.health.damageTaken())), dodges,
                (int) (this.ticksOnBoard / TickRate.TICKS_PER_SECOND));
    }

    /**
     * A live tick that left it on the board, or off it; its health is written down now and then.
     *
     * @return whether it was written down now
     */
    boolean liveTick(boolean nowOnBoard) {
        this.onBoard = nowOnBoard;
        this.ticksLived++;
        this.ticksSinceLastHit = Math.min(this.ticksSinceLastHit, Integer.MAX_VALUE - 1) + 1;
        this.ticksOnBoard += nowOnBoard ? 1 : 0;
        if (this.ticksLived % TickSamples.EVERY_TICKS == 0) {
            this.health.record();
            return true;
        }
        return false;
    }

    /** How often its health is written down in the {@code ticks} live ticks to come. */
    int writtenDownIn(int ticks) {
        return (this.ticksLived + ticks) / TickSamples.EVERY_TICKS - this.ticksLived / TickSamples.EVERY_TICKS;
    }

    /** Whether it may stand again, killed and not risen yet; if so, it is risen from now on. */
    boolean rises() {
        if (this.fate != Fate.KILLED || this.rose) {
            return false;
        }
        this.rose = true;
        return true;
    }

    /** It dies because the one that called it did: it leaves nothing behind. */
    void fellWithCaller() {
        this.fell = true;
    }

    /** Whether what answers its death fires: not for a body that fell with its caller. */
    boolean answersItsDeath() {
        return !this.fell;
    }

    /** A hit that it did not dodge came to it. */
    void hit() {
        this.ticksSinceLastHit = 0;
    }

    int ticksSinceLastHit() {
        return this.ticksSinceLastHit;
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
        this.takenOff();
    }

    /** The roster lists it no more: what is still on its way to it reaches nobody. */
    void takenOff() {
        this.onBoard = false;
        this.listed = false;
    }

    /** Whether it walks no more, nor will: dead, or listed no more. */
    boolean isGone() {
        return this.stage == Stage.DEAD || !this.listed;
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
