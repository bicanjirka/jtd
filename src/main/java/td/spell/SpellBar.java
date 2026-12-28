package td.spell;

import td.term.Term;
import td.tower.spell.AimShape;
import td.tower.spell.CooldownLeft;
import td.util.TickRate;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** The spell bar as the window shows it: one slot a source, in the order of their keys, or none before the first spell. */
public record SpellBar(List<Slot> slots) {

    private static final SpellBar EMPTY = new SpellBar(List.of());

    public SpellBar {
        slots = List.copyOf(slots);
    }

    public static SpellBar empty() {
        return EMPTY;
    }

    /** What a slot offers: the spell of the tower that would cast next, and how it is aimed. */
    public record Offering(Term spell, AimShape shape) {
    }

    /**
     * How long until the first of a slot's towers is ready, in whole steps, so the bar changes only as often as the tile
     * does.
     *
     * @param seconds the seconds left, rounded up; empty when the cooldown is over but its tower cannot cast now
     * @param steps   how many of {@link #STEPS} it has run down
     */
    public record Wait(OptionalInt seconds, int steps) {

        public static final int STEPS = 40;

        static Wait of(CooldownLeft left) {
            int steps = left.totalTicks() == 0 ? STEPS
                    : (left.totalTicks() - left.remainingTicks()) * STEPS / left.totalTicks();
            int seconds = (int) Math.ceil(left.remainingTicks() / TickRate.TICKS_PER_SECOND);
            return new Wait(seconds > 0 ? OptionalInt.of(seconds) : OptionalInt.empty(), steps);
        }

        /** How far it has run down, 0 to 1. */
        public float share() {
            return (float) this.steps / STEPS;
        }
    }

    /**
     * One source's slot: what it offers, nothing while no tower of it has a spell, how many casts are ready, and how many
     * casts the engine refused so far.
     *
     * @param untilReady       how long until a tower of it is ready, while none is; empty for a level's spell
     * @param castsOnSelection whether a tap casts at once, on what is selected now
     * @param opensWith        the round, counted from one, it opens with, while it is locked
     * @param endless          whether it casts without end, whatever count is ready
     */
    public record Slot(SpellSource source, Optional<Offering> offering, int ready, Optional<Wait> untilReady,
                       boolean castsOnSelection, int refusals, OptionalInt opensWith, boolean endless) {

        /** The slot of {@code source} while no tower casts it. */
        public static Slot empty(SpellSource source) {
            return new Slot(source, Optional.empty(), 0, Optional.empty(), false, 0, OptionalInt.empty(), false);
        }

        /** The slot of {@code source} offering {@code spell}, aimed as {@code shape}, with none ready. */
        public static Slot offering(SpellSource source, Term spell, AimShape shape) {
            return new Slot(source, Optional.of(new Offering(spell, shape)), 0, Optional.empty(), false, 0,
                    OptionalInt.empty(), false);
        }

        public Slot withReady(int count) {
            return new Slot(this.source, this.offering, count, this.untilReady, this.castsOnSelection, this.refusals,
                    this.opensWith, this.endless);
        }

        public Slot withWait(Wait until) {
            return new Slot(this.source, this.offering, this.ready, Optional.of(until), this.castsOnSelection,
                    this.refusals, this.opensWith, this.endless);
        }

        public Slot withCastsOnSelection(boolean casts) {
            return new Slot(this.source, this.offering, this.ready, this.untilReady, casts, this.refusals, this.opensWith, this.endless);
        }

        public Slot withRefusals(int count) {
            return new Slot(this.source, this.offering, this.ready, this.untilReady, this.castsOnSelection, count,
                    this.opensWith, this.endless);
        }

        /** This slot locked until round {@code round}, counted from one. */
        public Slot withOpensWith(int round) {
            return new Slot(this.source, this.offering, this.ready, this.untilReady, this.castsOnSelection, this.refusals,
                    OptionalInt.of(round), this.endless);
        }

        public Slot withEndless(boolean without) {
            return new Slot(this.source, this.offering, this.ready, this.untilReady, this.castsOnSelection, this.refusals,
                    this.opensWith, without);
        }

        /** Whether it may be cast now, by what it offers and holds. */
        public State state() {
            if (this.offering.isEmpty()) {
                return State.EMPTY;
            }
            if (this.opensWith.isPresent()) {
                return State.LOCKED;
            }
            return this.endless || this.ready > 0 ? State.READY : State.WAITING;
        }
    }

    /** Whether a slot may be cast now. */
    public enum State {
        /** A cast is ready. */
        READY,
        /** Its towers wait out their cooldowns, or are held, or the level's spell is spent for now. */
        WAITING,
        /** The level's spell opens only once enough rounds are won. */
        LOCKED,
        /** No tower on the board casts it: none has its spell yet, or the last one was sold. */
        EMPTY
    }
}
