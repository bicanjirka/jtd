package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;
import java.util.OptionalDouble;

/** Where each body of a retinue walks along its caller's course, and how it keeps there: the law of an {@link AttendRule}. */
public sealed interface RetinuePlaces {

    /**
     * How far ahead of its caller, in cells, the place of a body is, negative behind.
     *
     * @param came   how many of its kin came before it, dead ones too
     * @param living how many of those live
     */
    double cellsAhead(int came, int living);

    /**
     * How a body walks now.
     *
     * @param missing how far along the course it still is from its place, in pixels, negative once past it
     * @param callers how fast its caller walks now
     * @param slowed  whether something slows or stops it
     */
    Step step(double missing, float callers, boolean slowed);

    /** What the sheet of the caller says of it, {@code living} of its retinue alive. */
    TraitEntry told(int living);

    /**
     * How fast a body walks: {@code lift} times its own speed, and no faster than {@code cap} if it has one.
     *
     * @param keeps whether it has come up to its place
     */
    record Step(OptionalDouble cap, float lift, boolean keeps) {
    }

    /**
     * One behind another, {@code firstCells} behind the caller and {@code apartCells} more for each after, closing up as
     * one falls: each catches up at its own pace, and from there walks no faster than the caller.
     */
    record File(float firstCells, float apartCells) implements RetinuePlaces {

        @Override
        public double cellsAhead(int came, int living) {
            return -(this.firstCells + living * this.apartCells);
        }

        @Override
        public Step step(double missing, float callers, boolean slowed) {
            boolean keeps = missing <= 0;
            return new Step(keeps ? OptionalDouble.of(callers) : OptionalDouble.empty(), 1f, keeps);
        }

        @Override
        public TraitEntry told(int living) {
            return TraitEntry.of(TraitTerm.IN_STEP, TermText.of("each of its retinue it called catches up with it at its own pace,"
                    + " then walks behind it at its pace, and at its own again once it falls; what its retinue spreads on those near"
                    + " never reaches it"));
        }
    }

    /**
     * Each at a post of its own, {@code cellsAhead} of the caller in the order they come, which stays empty once its
     * body falls. One past its post waits for the caller there; one short of it walks at {@code catchUp} times its own
     * speed until it is back, unless something slows it.
     */
    record Posts(List<Float> cellsAhead, float catchUp) implements RetinuePlaces {

        public Posts {
            cellsAhead = List.copyOf(cellsAhead);
            if (cellsAhead.isEmpty() || catchUp < 1f) {
                throw new IllegalArgumentException("Some have a post, and come up to it: " + cellsAhead + ", " + catchUp);
            }
        }

        /** One that comes when every post is taken walks at the last. */
        @Override
        public double cellsAhead(int came, int living) {
            return this.cellsAhead.get(Math.min(came, this.cellsAhead.size() - 1));
        }

        @Override
        public Step step(double missing, float callers, boolean slowed) {
            return new Step(OptionalDouble.of(Math.max(0, callers + missing)), missing > 0 && !slowed ? this.catchUp : 1f, missing <= callers);
        }

        @Override
        public TraitEntry told(int living) {
            TraitEntry entry = TraitEntry.of(TraitTerm.IN_STEP, TermText.of("each it called keeps a place of its own by it and walks at its"
                    + " pace: one ahead waits for it, one left behind comes up at " + TermNumbers.times(this.catchUp)
                    + " its own pace once nothing slows it, and the place of one that falls stays empty"));
            return living > 0 ? entry : entry.asDormant();
        }
    }
}
