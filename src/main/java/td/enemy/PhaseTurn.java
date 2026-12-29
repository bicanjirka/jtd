package td.enemy;

import td.util.ThreadConfined;

import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.ToDoubleFunction;

/**
 * The standstill a boss's fight makes of the game as a later phase begins, perhaps as it ends, and at an event of its
 * fight: no tick runs while it lasts, so the boss breaks out of the phase before, or does what it does, in front of
 * everyone. It says what the game stands still for and how far through that
 * it is; how long that takes is up to whoever {@link #reach}es on through it. A simulation with no one watching never
 * stands still.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class PhaseTurn {

    /** Where in it the boss breaks into its new phase: it gathers itself up to here. */
    public static final float BREAK_SHARE = 0.5f;

    private final Set<Object> takers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Occasion> occasions = EnumSet.noneOf(Occasion.class);
    private final AtomicReference<State> state = new AtomicReference<>(State.OFF);
    private int begun;
    private float share = 1f;

    /** What the game stands still for. */
    public enum Occasion {
        PHASE_BEGAN,
        /** A phase began that is led over to by a few bars. */
        DRAWN_OUT_PHASE_BEGAN,
        /** A phase began that is led over to at length. */
        LONG_PHASE_BEGAN,
        FIGHT_ENDED,
        /** A fight ended, and what is left of its boss is taken off the board. */
        BOSS_TAKEN,
        /** A boss turned time back a little. */
        TIME_REWOUND,
        /** A boss turned time back far, as it came to its stand. */
        TIME_TURNED,
        /** A boss turned time back far once more, and turned its glass over. */
        GLASS_TURNED,
        /** A boss broke through a wall. */
        WALL_BROKEN,
        /** A boss threw the last of itself as it died. */
        LAST_THROW
    }

    private enum State {
        OFF,
        ON,
        /** On, and to end as it is next taken on. */
        SKIPPED
    }

    /** Holds the game still for {@code by}, from the start again if another holds it already. */
    void begin(Object by, Occasion occasion) {
        this.begun++;
        this.share = 0f;
        this.takers.add(by);
        this.occasions.add(occasion);
        this.state.set(State.ON);
    }

    /** Takes it on to {@code share} of the way through, 0 to 1; at 1, or if it was asked to, it ends. */
    public void reach(float share) {
        if (!this.isOn()) {
            return;
        }
        this.share = share;
        if (this.state.get() == State.SKIPPED || this.share >= 1f) {
            this.end();
        }
    }

    /** Ends it at once, as a level that is left does. */
    public void end() {
        this.share = 1f;
        this.takers.clear();
        this.occasions.clear();
        this.state.set(State.OFF);
    }

    /** {@code by} needs it no more: it ends, unless it holds the game for another too. */
    void end(Object by) {
        if (this.takers.remove(by) && this.takers.isEmpty()) {
            this.end();
        }
    }

    /** Whether it holds the game for {@code by}, perhaps among others. */
    boolean isTakenBy(Object by) {
        return this.takers.contains(by);
    }

    /** Any thread: asks for its end; whether there was one to end. */
    public boolean skip() {
        return this.state.updateAndGet(now -> now == State.ON ? State.SKIPPED : now) != State.OFF;
    }

    /** Any thread. */
    public boolean isOn() {
        return this.state.get() != State.OFF;
    }

    /** How many have begun, so that one begun during another can be told from it. */
    public int begun() {
        return this.begun;
    }

    /** What the game stands still for now: all that began since it last played. */
    public Set<Occasion> occasions() {
        return Set.copyOf(this.occasions);
    }

    /** How long it lasts where each occasion takes {@code length}: as long as the longest it is for, and 0 while there is none. */
    public double lastsFor(ToDoubleFunction<Occasion> length) {
        return this.occasions.stream().mapToDouble(length).reduce(0, Math::max);
    }

    /** How far it has got, 0 to 1; 1 while there is none. */
    public float share() {
        return this.share;
    }
}
