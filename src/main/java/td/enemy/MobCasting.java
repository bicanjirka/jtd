package td.enemy;

import td.util.ThreadConfined;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * One mob's casts: the one it is winding up, the ones whose trigger held meanwhile, in the order they held, and how
 * its last cast ended. Abilities are named by their place in the mob's list.
 * <p>
 * The mob hands this part out as it is: readers outside the package see only what the frame build reads.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobCasting {

    private final Deque<Integer> waiting = new ArrayDeque<>();

    // Null while it casts nothing; never exposed as null.
    private Running running;
    // Null until a cast first ends; never exposed as null.
    private CastEnd lastEnd;
    // Null until a turn of time was first let go before it was wound up; never exposed as null.
    private CastEnd turnCut;
    private boolean breakPending;

    MobCasting() {
    }

    /** Whether ability {@code index} is being cast or waits its turn. */
    boolean holds(int index) {
        return this.running != null && this.running.index == index || this.waiting.contains(index);
    }

    /** How many ticks of ability {@code index}'s wind-up are done; empty while it isn't being cast. */
    OptionalDouble woundTicks(int index) {
        return this.running != null && this.running.index == index
                ? OptionalDouble.of(Math.min(this.running.progressTicks, this.running.ability.cast().windUpTicks()))
                : OptionalDouble.empty();
    }

    /** Ability {@code index} casts once those that held before it have. */
    void await(int index) {
        this.waiting.addLast(index);
    }

    /** Ability {@code index} casts before anything else that waits. */
    void awaitFirst(int index) {
        this.waiting.addFirst(index);
    }

    /** Starts the cast that waits longest, if nothing is being cast; which one it started. */
    OptionalInt startNext(List<Ability> abilities) {
        if (this.running != null || this.waiting.isEmpty()) {
            return OptionalInt.empty();
        }
        int index = this.waiting.removeFirst();
        this.running = new Running(index, abilities.get(index));
        return OptionalInt.of(index);
    }

    /** Winds the running cast up by {@code ticks} on tick {@code gameTime}; whether it is now wound up. */
    boolean windUp(float ticks, int gameTime) {
        if (this.running == null) {
            return false;
        }
        this.running.progressTicks += ticks;
        this.running.lastTicks = ticks;
        this.running.lastTickAt = gameTime;
        return this.running.progressTicks >= this.running.ability.cast().windUpTicks();
    }

    /**
     * Forgets the casts of every ability of {@code abilities} whose phases are over by phase {@code reached}, the running
     * one as broken at {@code gameTime}; whether the running one was among them.
     */
    boolean forgetLapsed(List<Ability> abilities, int reached, int gameTime) {
        Iterator<Integer> waits = this.waiting.iterator();
        while (waits.hasNext()) {
            if (!abilities.get(waits.next()).phases().holds(reached)) {
                waits.remove();
            }
        }
        if (this.running == null || this.running.ability.phases().holds(reached)) {
            return false;
        }
        this.end(CastOutcome.BROKEN, gameTime);
        return true;
    }

    /** Ends the running cast as released at {@code gameTime}; which ability it was. */
    int release(int gameTime) {
        return this.end(CastOutcome.RELEASED, gameTime);
    }

    /** Ends the running cast, if any, as broken at {@code gameTime}; which ability it was. */
    OptionalInt breakRunning(int gameTime) {
        this.breakPending = false;
        return this.running == null ? OptionalInt.empty() : OptionalInt.of(this.end(CastOutcome.BROKEN, gameTime));
    }

    private int end(CastOutcome outcome, int gameTime) {
        Running ended = this.running;
        this.running = null;
        this.lastEnd = new CastEnd(ended.shown(), outcome, gameTime);
        if (outcome == CastOutcome.BROKEN && ended.turnsTime()) {
            this.turnCut = this.lastEnd;
        }
        return ended.index;
    }

    /** A hit asked to break the running cast; it breaks on the mob's next tick, which knows the time. */
    void requestBreak() {
        this.breakPending = this.running != null;
    }

    boolean isBreakPending() {
        return this.breakPending;
    }

    /** Whether it winds up a cast that no hit is breaking yet and no shot has claimed to break. */
    boolean castsUnclaimed() {
        return this.running != null && !this.running.claimed && !this.breakPending;
    }

    /**
     * Claims the cast it winds up for the one shot that will break it; empty when it could not. Letting go frees that
     * cast only, never one begun since.
     */
    Optional<CastClaim> claim() {
        if (!this.castsUnclaimed()) {
            return Optional.empty();
        }
        Running claimed = this.running;
        claimed.claimed = true;
        return Optional.of(() -> claimed.claimed = false);
    }

    /** Forgets every cast, as a mob that died by {@code gameTime} does; nothing but a turn of time is said to have ended. */
    void drop(int gameTime) {
        if (this.running != null && this.running.turnsTime()) {
            this.turnCut = new CastEnd(this.running.shown(), CastOutcome.BROKEN, gameTime);
        }
        this.running = null;
        this.waiting.clear();
        this.breakPending = false;
    }

    /** Whether it stands still to cast. */
    boolean isFocused() {
        return this.running != null && this.running.stance() == CastStance.FOCUSED;
    }

    /** The turn of time it is winding up now, among those it may have. */
    public Optional<TurnBackTimeAction> turnOfTime() {
        return this.running == null ? Optional.empty() : this.running.turnOfTime;
    }

    /** Whether it winds up a turn of time for the whole board. */
    public boolean turnsTime() {
        return this.running != null && this.running.turnsTime();
    }

    /**
     * The last turn of time it wound up in part only, broken or lost with its life, if that ended no more than {@code
     * ticks} before {@code gameTime}.
     */
    public Optional<CastEnd> turnCutWithin(int gameTime, int ticks) {
        CastEnd cut = this.turnCut;
        return cut != null && gameTime - cut.tick() <= ticks ? Optional.of(cut) : Optional.empty();
    }

    /** In how many ticks, each winding it up by {@code perTick}, the running cast is released; empty if none runs or none would. */
    OptionalInt ticksLeft(float perTick) {
        if (this.running == null || perTick <= 0f) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) Math.ceil((this.running.ability.cast().windUpTicks() - this.running.progressTicks) / perTick));
    }

    /** The cast it is winding up now. */
    public Optional<CastWindUp> windUp() {
        Running now = this.running;
        return now == null ? Optional.empty() : Optional.of(now.shown());
    }

    /** How far the cast it winds up now has come {@code share} of the way through tick {@code gameTime}; 0 when it casts none. */
    public float woundUpAt(int gameTime, double share) {
        Running now = this.running;
        if (now == null) {
            return 0f;
        }
        double ahead = now.lastTickAt == gameTime ? now.lastTicks * (1 - share) : 0;
        return (float) Math.clamp((now.progressTicks - ahead) / now.ability.cast().windUpTicks(), 0, 1);
    }

    /** How its last cast ended, if no more than {@code ticks} before {@code gameTime}. */
    public Optional<CastEnd> endedWithin(int gameTime, int ticks) {
        CastEnd end = this.lastEnd;
        return end != null && gameTime - end.tick() <= ticks ? Optional.of(end) : Optional.empty();
    }

    private static final class Running {

        private final int index;
        private final Ability ability;
        /** What it does, if that is to turn time back for the whole board. */
        private final Optional<TurnBackTimeAction> turnOfTime;
        private float progressTicks;
        // How much of that the last tick that wound it up brought, and which tick it was: a held cast has none this tick.
        private float lastTicks;
        private int lastTickAt = -1;
        // A shot that may break it is on its way: no other is spent on it until that one arrives.
        private boolean claimed;

        private Running(int index, Ability ability) {
            this.index = index;
            this.ability = ability;
            this.turnOfTime = Optional.of(ability.action()).filter(TurnBackTimeAction.class::isInstance).map(TurnBackTimeAction.class::cast);
        }

        private boolean turnsTime() {
            return this.turnOfTime.isPresent();
        }

        private CastStance stance() {
            return this.ability.cast().stance();
        }

        private CastWindUp shown() {
            return new CastWindUp(CastFamily.of(this.ability.action()), AbilityCast.givenBy(this.ability.action()), this.stance(),
                    Math.min(1f, this.progressTicks / this.ability.cast().windUpTicks()));
        }
    }
}
