package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * The half of the Immaculate's lotus behind it, or before it.
 *
 * @param petals all its petals, the outermost first
 */
public record ImmaculateLotusDraw(float x, float y, List<Petal> petals, float alpha, boolean behind)
        implements ImmaculateBossDraw {

    public ImmaculateLotusDraw {
        petals = List.copyOf(petals);
    }

    /**
     * One petal.
     *
     * @param angle   the way it points on the ground
     * @param reach   how long it is, in cells
     * @param raised  how far it stands up, in radians from lying flat
     * @param stain   what stains it, if anything does
     * @param stained how deep, 0 to 1
     * @param lit     how far it shines, 0 to 1
     * @param mended  whether a crack in it is mended with gold
     */
    public record Petal(float angle, float reach, float raised, Optional<MarkerLook> stain, float stained, float lit,
                        boolean mended) {

        /** Whether it points away from the eye. */
        public boolean isBehind() {
            return Math.sin(this.angle) < 0;
        }

        public Petal stainedWith(Optional<MarkerLook> with, float depth) {
            return new Petal(this.angle, this.reach, this.raised, with, depth, this.lit, this.mended);
        }
    }

    /** The half before it, of the same petals. */
    public ImmaculateLotusDraw front() {
        return new ImmaculateLotusDraw(this.x, this.y, this.petals, this.alpha, false);
    }

    @Override
    public boolean floatsBefore() {
        return !this.behind;
    }

    @Override
    public DrawHeight drawHeight() {
        return this.behind ? DrawHeight.GROUND : DrawHeight.STANDING;
    }
}
