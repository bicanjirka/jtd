package td.ui.enemy;

import java.awt.Color;
import java.util.Optional;

/** One mass of a being, in its own space ({@link BeingPoint}); a being is a handful of them. */
sealed interface BeingPart permits BeingPart.Ball, BeingPart.Limb, BeingPart.Plate, BeingPart.Veil, BeingPart.Halo {

    /** How a part's paint takes the light: soft and round, lumpy stone, or a light that shines in one flat tone. */
    enum Material {
        SOFT,
        STONE,
        LAMP
    }

    /** This part with the being turned {@code cos, sin} in plan and raised {@code by}. */
    BeingPart turned(double cos, double sin, double by);

    /** This part with every height the being has scaled by {@code height}, and every length in plan by {@code width}. */
    BeingPart squashed(double height, double width);

    /** A round mass of {@code radius}, with a face if it is a head. */
    record Ball(BeingPoint at, double radius, Color color, Material material, Optional<Face> face) implements BeingPart {

        static Ball of(BeingPoint at, double radius, Color color, Material material) {
            return new Ball(at, radius, color, material, Optional.empty());
        }

        Ball withFace(Face shown) {
            return new Ball(this.at, this.radius, this.color, this.material, Optional.of(shown));
        }

        @Override
        public Ball turned(double cos, double sin, double by) {
            return new Ball(this.at.turned(cos, sin, by), this.radius, this.color, this.material, this.face);
        }

        @Override
        public Ball squashed(double height, double width) {
            return new Ball(this.at.squashed(height, width), this.radius, this.color, this.material, this.face);
        }
    }

    /** A ball swept from one place to another, changing its radius on the way: a body, an arm, a tail, a hood's tip. */
    record Limb(BeingPoint from, double fromRadius, BeingPoint to, double toRadius, Color color, Material material)
            implements BeingPart {

        static Limb soft(BeingPoint from, double fromRadius, BeingPoint to, double toRadius, Color color) {
            return new Limb(from, fromRadius, to, toRadius, color, Material.SOFT);
        }

        Limb as(Material other) {
            return new Limb(this.from, this.fromRadius, this.to, this.toRadius, this.color, other);
        }

        @Override
        public Limb turned(double cos, double sin, double by) {
            return new Limb(this.from.turned(cos, sin, by), this.fromRadius, this.to.turned(cos, sin, by), this.toRadius,
                    this.color, this.material);
        }

        @Override
        public Limb squashed(double height, double width) {
            return new Limb(this.from.squashed(height, width), this.fromRadius, this.to.squashed(height, width), this.toRadius,
                    this.color, this.material);
        }
    }

    /**
     * A thin plate round {@code middle}, reaching {@code across} and {@code up} from it (half-axes in space); a
     * {@code squareness} below one squares its corners. It shows {@code front} where it faces the eye, {@code back}
     * where it is turned away.
     */
    record Plate(BeingPoint middle, BeingPoint across, BeingPoint up, double squareness, Color front, Color back)
            implements BeingPart {

        static Plate of(BeingPoint middle, BeingPoint across, BeingPoint up, Color front, Color back) {
            return new Plate(middle, across, up, 1, front, back);
        }

        Plate withSquareness(double share) {
            return new Plate(this.middle, this.across, this.up, share, this.front, this.back);
        }

        @Override
        public Plate turned(double cos, double sin, double by) {
            return new Plate(this.middle.turned(cos, sin, by), this.across.spun(cos, sin), this.up.spun(cos, sin),
                    this.squareness, this.front, this.back);
        }

        @Override
        public Plate squashed(double height, double width) {
            return new Plate(this.middle.squashed(height, width), this.across.squashed(height, width),
                    this.up.squashed(height, width), this.squareness, this.front, this.back);
        }
    }

    /** A see-through oval, a wing: round {@code middle}, reaching {@code across} and {@code up}, {@code alpha} opaque. */
    record Veil(BeingPoint middle, BeingPoint across, BeingPoint up, Color color, double alpha) implements BeingPart {

        static Veil wing(BeingPoint middle, BeingPoint across, BeingPoint up, Color color) {
            return new Veil(middle, across, up, color, 1);
        }

        Veil withAlpha(double opacity) {
            return new Veil(this.middle, this.across, this.up, this.color, opacity);
        }

        @Override
        public Veil turned(double cos, double sin, double by) {
            return new Veil(this.middle.turned(cos, sin, by), this.across.spun(cos, sin), this.up.spun(cos, sin), this.color,
                    this.alpha);
        }

        @Override
        public Veil squashed(double height, double width) {
            return new Veil(this.middle.squashed(height, width), this.across.squashed(height, width),
                    this.up.squashed(height, width), this.color, this.alpha);
        }
    }

    /** The soft halo round a light, painted over every mass: {@code radius} wide, {@code alpha} strong at its middle. */
    record Halo(BeingPoint at, double radius, Color color, double alpha) implements BeingPart {

        @Override
        public Halo turned(double cos, double sin, double by) {
            return new Halo(this.at.turned(cos, sin, by), this.radius, this.color, this.alpha);
        }

        @Override
        public Halo squashed(double height, double width) {
            return new Halo(this.at.squashed(height, width), this.radius, this.color, this.alpha);
        }
    }
}
