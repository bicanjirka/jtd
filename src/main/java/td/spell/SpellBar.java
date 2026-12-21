package td.spell;

import td.term.Term;
import td.tower.spell.AimShape;

import java.util.List;
import java.util.Optional;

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
     */
    public record Slot(SpellSource source, Optional<Offering> offering, int ready, boolean castsOnSelection,
                       int refusals) {

        /** The slot of {@code source} with no tower left to cast it. */
        public static Slot empty(SpellSource source) {
            return new Slot(source, Optional.empty(), 0, false, 0);
        }

        /** The slot of {@code source} offering {@code spell}, aimed as {@code shape}, with no charge ready. */
        public static Slot offering(SpellSource source, Term spell, AimShape shape) {
            return new Slot(source, Optional.of(new Offering(spell, shape)), 0, false, 0);
        }

        public Slot withReady(int count) {
            return new Slot(this.source, this.offering, count, this.castsOnSelection, this.refusals);
        }

        public Slot withCastsOnSelection(boolean casts) {
            return new Slot(this.source, this.offering, this.ready, casts, this.refusals);
        }

        public Slot withRefusals(int count) {
            return new Slot(this.source, this.offering, this.ready, this.castsOnSelection, count);
        }

        /** Whether it may be cast now, by what it offers and holds. */
        public State state() {
            if (this.offering.isEmpty()) {
                return State.EMPTY;
            }
            return this.ready > 0 ? State.READY : State.CHARGING;
        }
    }

    /** Whether a slot may be cast now. */
    public enum State {
        /** A charge is ready. */
        READY,
        /** Its towers are charging, or held. */
        CHARGING,
        /** Not one of its towers is left. */
        EMPTY
    }
}
