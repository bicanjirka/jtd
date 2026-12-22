package td.ui.render;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * The bars under a live enemy, stacked downward on one track.
 *
 * @param x     the centre of the stack
 * @param y     the top of the first bar
 * @param width every bar's width when full
 * @param alpha {@code 1} in full view, fading with a cloaked body
 * @param dots  the phases of a boss's fight beside its health bar
 */
public record EnemyBarsDraw(float x, float y, float width, float alpha, List<Bar> bars, PhaseDots dots)
        implements EnemyOverlayDraw {

    /** In board pixels: how tall a health bar is, and how far the plate stands out round its rows. */
    public static final float HEALTH_HEIGHT = 2.2f;
    public static final float RIM = 0.9f;
    /** About what each bar under the first takes. */
    private static final float LOWER_ROW = 1.8f;

    /** About how tall the plate is, one rim of it counted: what another must lie lower by to be clear of it. */
    public float height() {
        return HEALTH_HEIGHT + RIM + (this.bars.size() - 1) * LOWER_ROW;
    }

    /** The same stack, {@code by} lower. */
    public EnemyBarsDraw lowered(float by) {
        return new EnemyBarsDraw(this.x, this.y + by, this.width, this.alpha, this.bars, this.dots);
    }

    /**
     * One dot for each phase of a fight, filled for those it has come to.
     *
     * @param count   how many phases the fight has; {@code 0} for an enemy that fights in none
     * @param reached how many of them it has come to, the one it shows among them
     */
    public record PhaseDots(int count, int reached) {

        private static final PhaseDots NONE = new PhaseDots(0, 0);

        public static PhaseDots none() {
            return NONE;
        }
    }

    /**
     * One bar: what it measures, how full it is from {@code 0} to {@code 1}, and the mark past its end.
     *
     * @param gives the status a cast gives, whose colour its thread takes; empty for every other bar and for a cast
     *              that gives none
     * @param seal  the lock on it, if there is one
     * @param notches where along it something waits, as shares of its width: the phases still ahead of a boss
     * @param doom    the part of it a Doom will take as it ends; none on every bar but health
     * @param backTo  where along it a turn of time being wound up will bring it back to; empty but on such a caster's health
     */
    public record Bar(EnemyBarLook look, float fill, BarMark mark, Optional<MarkerLook> gives, List<Float> notches,
                      Optional<Seal> seal, Doom doom, OptionalDouble backTo) {

        public Bar {
            notches = List.copyOf(notches);
        }

        /** A bar with no mark. */
        public Bar(EnemyBarLook look, float fill) {
            this(look, fill, BarMark.NONE);
        }

        /** A bar that is no cast giving a status. */
        public Bar(EnemyBarLook look, float fill, BarMark mark) {
            this(look, fill, mark, Optional.empty());
        }

        /** A cast's bar. */
        public Bar(EnemyBarLook look, float fill, BarMark mark, Optional<MarkerLook> gives) {
            this(look, fill, mark, gives, List.of(), Optional.empty(), Doom.none(), OptionalDouble.empty());
        }

        public Bar withNotches(List<Float> at) {
            return new Bar(this.look, this.fill, this.mark, this.gives, at, this.seal, this.doom, this.backTo);
        }

        public Bar withSeal(Seal on) {
            return new Bar(this.look, this.fill, this.mark, this.gives, this.notches, Optional.of(on), this.doom, this.backTo);
        }

        public Bar withDoom(Doom taken) {
            return new Bar(this.look, this.fill, this.mark, this.gives, this.notches, this.seal, taken, this.backTo);
        }

        public Bar withBackTo(OptionalDouble at) {
            return new Bar(this.look, this.fill, this.mark, this.gives, this.notches, this.seal, this.doom, at);
        }
    }

    /**
     * What the Dooms on an enemy will take of its health as they end, at the end of its health bar.
     *
     * @param share what they take, as a share of the bar's width, no more than it is filled
     * @param kills whether that is all of its health
     */
    public record Doom(float share, boolean kills) {

        private static final Doom NONE = new Doom(0f, false);

        public static Doom none() {
            return NONE;
        }
    }

    /**
     * A lock on a bar, which it can't fill past.
     *
     * @param at      where along it, as a share of its width
     * @param pressed how far it has come down on it, 0 to 1
     * @param strains whether the bar is filled up to it
     */
    public record Seal(float at, float pressed, boolean strains) {
    }

    /** The mark past a bar's end: a cast's, hollow on the move, filled while the enemy stands to cast. */
    public enum BarMark {
        NONE,
        HOLLOW,
        FILLED
    }
}
