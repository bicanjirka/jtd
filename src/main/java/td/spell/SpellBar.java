package td.spell;

import td.term.Term;
import td.tower.spell.AimShape;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** The spell bar as the window shows it: one slot a source, in the order each first had a spell to offer. */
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
     * One source's slot: what it offers, nothing once no tower of it is left, how many charges are ready, and how many
     * casts the engine refused so far.
     *
     * @param castsOnSelection whether a tap casts at once, on what is selected now
     * @param opensWith        the round, counted from one, it opens with, while it is locked
     */
    public record Slot(SpellSource source, Optional<Offering> offering, int ready, boolean castsOnSelection,
                       int refusals, OptionalInt opensWith) {

        /** The slot of {@code source} with no tower left to cast it. */
        public static Slot empty(SpellSource source) {
            return new Slot(source, Optional.empty(), 0, false, 0, OptionalInt.empty());
        }

        /** The slot of {@code source} offering {@code spell}, aimed as {@code shape}, with no charge ready. */
        public static Slot offering(SpellSource source, Term spell, AimShape shape) {
            return new Slot(source, Optional.of(new Offering(spell, shape)), 0, false, 0, OptionalInt.empty());
        }

        public Slot withReady(int count) {
            return new Slot(this.source, this.offering, count, this.castsOnSelection, this.refusals, this.opensWith);
        }

        public Slot withCastsOnSelection(boolean casts) {
            return new Slot(this.source, this.offering, this.ready, casts, this.refusals, this.opensWith);
        }

        public Slot withRefusals(int count) {
            return new Slot(this.source, this.offering, this.ready, this.castsOnSelection, count, this.opensWith);
        }

        /** This slot locked until round {@code round}, counted from one. */
        public Slot withOpensWith(int round) {
            return new Slot(this.source, this.offering, this.ready, this.castsOnSelection, this.refusals,
                    OptionalInt.of(round));
        }

        /** Whether it may be cast now, by what it offers and holds. */
        public State state() {
            if (this.offering.isEmpty()) {
                return State.EMPTY;
            }
            if (this.opensWith.isPresent()) {
                return State.LOCKED;
            }
            return this.ready > 0 ? State.READY : State.CHARGING;
        }
    }

    /** Whether a slot may be cast now. */
    public enum State {
        /** A charge is ready. */
        READY,
        /** Its towers are charging, or held, or the level's spell is spent for now. */
        CHARGING,
        /** The level's spell opens only once enough rounds are won. */
        LOCKED,
        /** Not one of its towers is left. */
        EMPTY
    }
}
