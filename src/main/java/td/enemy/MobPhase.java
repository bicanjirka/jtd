package td.enemy;

import td.board.BoardMood;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Predicate;

/**
 * Which of its {@link Phases} one mob has fought its way to. It follows how the fight stands, so nothing that holds the
 * mob or keeps its abilities from running holds a phase back. What shows of a phase the game stands still for waits for
 * its {@link PhaseTurn} to break. A body that another broke into is born into its phase, and the first born into one turn the
 * fight into it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobPhase {

    private final Phases phases;
    private final MobHealth health;
    private final MobMoments moments;
    private final Predicate<Moment> came;
    /** By phase, so the frame build makes no list of its own. */
    private final List<List<Float>> marksAhead;
    private final boolean fight;

    private final boolean born;

    private int reached;
    private int before;
    private boolean begun;
    private int bornAt;
    private boolean shielded;
    private int shieldedSince;
    /** What {@link #shieldedSince} was for the shields broken last: breaking more of one phase's is no turn of its own. */
    private int brokenSince;
    private boolean fellStill;
    /** It has come to the phase the game stands still for, which it has yet to. */
    private boolean owesTurn;
    /** What the game stood still by for the last event of its fight that held it. */
    private Optional<PhaseTurn> eventTurn = Optional.empty();
    private int eventTurnBegun;
    private int eventAt;
    private Optional<PhaseTurn> turning = Optional.empty();

    /** @param bornInto the phase of the fight it is born into, 0 if the fight begins with it */
    MobPhase(Phases phases, MobHealth health, MobMoments moments, int bornInto) {
        this.phases = phases;
        this.health = health;
        this.moments = moments;
        this.came = moment -> moments.cameSince(moment, Moment.PHASE_BEGAN);
        this.marksAhead = phases.marksAhead();
        this.fight = phases.isFight();
        this.reached = Math.min(bornInto, phases.later().size());
        this.born = this.reached > 0;
        this.begun = this.born;
        this.before = Math.max(0, this.reached - 1);
    }

    /**
     * It was born into its phase at {@code gameTime}, and if it is {@code first} takes {@code turn} for it, where the
     * phase is one the game stands still for; until that breaks it is not to be seen.
     */
    void bornAt(int gameTime, boolean first, PhaseTurn turn) {
        this.bornAt = gameTime;
        if (first && this.born && this.phases.isStill(this.reached)) {
            this.moments.record(Moment.PHASE_BEGAN, gameTime);
            this.take(turn, this.phases.occasionOf(this.reached));
        }
    }

    private void take(PhaseTurn turn, PhaseTurn.Occasion occasion) {
        this.turning = Optional.of(turn);
        turn.begin(this, occasion);
    }

    /** Its fight ended as it was killed: it takes {@code turn} for that, if the game stands still for it. */
    void fell(PhaseTurn turn) {
        if (this.phases.end() != Phases.End.PLAYS_ON) {
            this.before = this.reached;
            this.fellStill = true;
            this.take(turn, this.isTaken() ? PhaseTurn.Occasion.BOSS_TAKEN : PhaseTurn.Occasion.FIGHT_ENDED);
        }
    }

    /**
     * Something its fight does at {@code gameTime} holds the game still by {@code turn} for {@code occasion}, each time
     * this is called: whoever calls it decides how often.
     */
    void holdsStill(PhaseTurn turn, PhaseTurn.Occasion occasion, int gameTime) {
        turn.begin(this, occasion);
        this.eventTurn = Optional.of(turn);
        this.eventTurnBegun = turn.begun();
        this.eventAt = gameTime;
    }

    /**
     * How far the game is through standing still for what its fight did at {@code gameTime}, 0 to 1; empty if nothing it
     * did then held the game, 1 once through.
     */
    public Optional<Float> stillFor(int gameTime) {
        return this.eventTurn.filter(_ -> this.eventAt == gameTime)
                .map(turn -> turn.isOn() && turn.begun() == this.eventTurnBegun ? turn.share() : 1f);
    }

    /** Whether the game stood still, or does, as its fight ended with it. */
    public boolean fellStill() {
        return this.fellStill;
    }

    private boolean isTaken() {
        return this.phases.end() == Phases.End.IS_TAKEN;
    }

    /** How far the game is through standing still while what is left of it is taken away, 0 to 1; empty at any other time. */
    public OptionalDouble takenShare() {
        return this.fellStill && this.isTaken() && this.turning.isPresent() && this.turning.get().isTakenBy(this)
                ? OptionalDouble.of(this.turning.get().share()) : OptionalDouble.empty();
    }

    /** It is dead, and any turn it took for that is over: what another takes is none of its own. */
    void liesStill() {
        this.turning = Optional.empty();
    }

    /** It ended on the tick: the game does not stand still for what is no longer there. */
    void ended() {
        this.owesTurn = false;
        this.turning.ifPresent(turn -> turn.end(this));
        this.turning = Optional.empty();
    }

    /** Whether it has been in phase {@code number} of its fight, or past it, since before {@code gameTime}. */
    boolean cameTo(int number, int gameTime) {
        return this.reached >= number && !(this.born && this.bornAt == gameTime);
    }

    /** Whether the body it breaks off still stands in its place. */
    public boolean isUnborn() {
        return this.born && this.isGathering();
    }

    /**
     * Once per live tick: begins its first phase, then each its fight has come to, {@code ticksOnBoard} after it came on
     * the board, with {@code called} of its bodies called and on {@code piece} of its course.
     *
     * @return whether it began a later phase now
     */
    boolean follow(int gameTime, int ticksOnBoard, CalledTally called, int piece) {
        int now = this.phases.reached(this.reached, new FightStanding(this.health.lowest(), ticksOnBoard, called, piece, this.came));
        this.turning = Optional.empty();
        boolean later = this.begun && now > this.reached;
        if (!this.begun || later) {
            this.moments.record(Moment.PHASE_BEGAN, gameTime);
        }
        if (later) {
            this.before = this.reached;
            this.owesTurn = this.phases.isStill(now);
        }
        this.health.capHeals(this.phases.healsTo(now));
        this.begun = true;
        this.reached = now;
        return later;
    }

    /**
     * Whether it has come to the phase the game stands still for, which it has yet to: a boss in ice has its moment once
     * it is out.
     */
    boolean owesTurn() {
        return this.owesTurn;
    }

    /** It takes {@code turn} for the phase the game stands still for. */
    void standStill(PhaseTurn turn) {
        this.owesTurn = false;
        this.take(turn, this.phases.occasionOf(this.reached));
    }

    /**
     * Once per live tick, after its abilities: follows the shields on it. One kept on from its opening phase counts from
     * the next, since the opening phase is no turn of the fight.
     *
     * @param now    whether any holds on it
     * @param broken whether a hit broke the last of those before
     */
    void followShields(boolean now, boolean broken) {
        if (broken) {
            this.brokenSince = Math.max(this.brokenSince, this.shieldedSince);
        }
        boolean newlyOn = !this.shielded || broken || this.shieldedSince == 0;
        if (now && newlyOn) {
            this.shieldedSince = this.reached;
        }
        this.shielded = now;
    }

    /** The phase whose shields a hit broke now, the first time one did; empty if it broke some of that phase's before. */
    OptionalInt firstBrokenOfPhase() {
        return this.shieldedSince > this.brokenSince ? OptionalInt.of(this.shieldedSince) : OptionalInt.empty();
    }

    /** The phase in which the first of the shields on it, or of those last on it, went on; 0 if none has since its first. */
    public int shieldedSince() {
        return this.shieldedSince;
    }

    /** Whether it fights in phases at all: whether it is a boss that has any. */
    public boolean isFight() {
        return this.fight;
    }

    /** The phase it has fought its way to, the first being 0; what shows of it waits for its turn. */
    public int reached() {
        return this.reached;
    }

    /** How many phases its fight has, the first among them. */
    public int count() {
        return this.marksAhead.size();
    }

    /** The phase it shows, the first being 0. */
    public int shown() {
        return this.owesTurn || this.turnShare() < PhaseTurn.BREAK_SHARE ? this.before : this.reached;
    }

    /** Whether the phase it shows is its fight's last. */
    public boolean isLast() {
        return this.phases.isLast(this.shown());
    }

    /** Whether it gathers itself for a later phase, which does not show yet. */
    boolean isGathering() {
        return this.shown() != this.reached;
    }

    /**
     * How far it is through the turn into its phase, 0 to 1; 1 once it is through. One that is away since has not let go of
     * the turn it took, which may hold the game for another by now. One that is taken away at its end is past the break from
     * the start, since it broke as it was killed.
     */
    public float turnShare() {
        if (this.turning.isEmpty() || !this.turning.get().isTakenBy(this)) {
            return 1f;
        }
        float share = this.turning.get().share();
        return this.takenShare().isPresent() ? PhaseTurn.BREAK_SHARE + (1f - PhaseTurn.BREAK_SHARE) * share : share;
    }

    /** Whether the phase it shows came without a sign. */
    public boolean cameQuietly() {
        return this.shown() > 0 && this.phases.isQuiet(this.shown());
    }

    /** Whether it broke into the phase it shows while the game played on, and is not on its way into another. */
    public boolean brokeInPlay() {
        return this.shown() > 0 && !this.isGathering() && !this.cameQuietly() && !this.phases.isStill(this.shown());
    }

    /** The mood this phase puts the board in. */
    public BoardMood mood() {
        return this.phases.moodIn(this.shown());
    }

    /** The mood the board was in before the phase it has come to; this one's if it is the first. */
    public BoardMood moodBefore() {
        return this.phases.moodIn(this.before);
    }

    /** How much of the health the phase it shows lasts for is left, 1 as it begins to 0 where the next one does. */
    public float left() {
        float from = this.phases.beganWith(this.shown());
        float to = this.marksAhead().isEmpty() ? 0f : this.marksAhead().getFirst();
        return Math.clamp((this.health.fraction() - to) / (from - to), 0f, 1f);
    }

    /** The share of its health that no heal takes it past, once it shows a phase that holds it down. */
    public OptionalDouble sealedAt() {
        return this.phases.sealedAt(this.shown());
    }

    /** The shares of its health at which the phases still ahead begin, the nearest first. */
    public List<Float> marksAhead() {
        return this.marksAhead.get(this.shown());
    }
}
