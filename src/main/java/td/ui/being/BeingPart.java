package td.ui.being;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/** One mass of a being, in its own space ({@link BeingPoint}); a being is a handful of them. */
public sealed interface BeingPart permits BeingPart.Ball, BeingPart.Limb, BeingPart.Plate, BeingPart.Veil, BeingPart.Halo,
        BeingPart.Mark, BeingPart.Facet, BeingPart.Band,
        BeingPart.Bend {

    /**
     * How a part's paint takes the light: soft and round, lumpy stone, a light that shines in one flat tone, or sheer (a
     * pale see-through tone, a lit edge and a glint: glass, a cloud, a sheet).
     */
    enum Material {
        SOFT,
        STONE,
        LAMP,
        SHEER
    }

    /** The point it lies round. */
    BeingPoint middle();

    /** This part with the being turned {@code cos, sin} in plan and raised {@code by}. */
    BeingPart turned(double cos, double sin, double by);

    /** The masses it is made of where it is swept through more than two places, else itself alone. */
    default List<BeingPart> stretches() {
        return List.of(this);
    }

    /** This part with every height the being has scaled by {@code height}, and every length in plan by {@code width}. */
    BeingPart squashed(double height, double width);

    private static BeingPoint meanOf(List<BeingPoint> points) {
        double x = 0;
        double y = 0;
        double z = 0;
        for (BeingPoint point : points) {
            x += point.x() / points.size();
            y += point.y() / points.size();
            z += point.z() / points.size();
        }
        return new BeingPoint(x, y, z);
    }

    /**
     * A round mass of {@code radius}, with a face if it is a head, {@code alpha} opaque, and with a round {@code bite}
     * taken out of it if it is a crescent.
     */
    record Ball(BeingPoint at, double radius, Color color, Material material, Optional<Face> face, double alpha,
            Optional<Bite> bite) implements BeingPart {

        public static Ball of(BeingPoint at, double radius, Color color, Material material) {
            return new Ball(at, radius, color, material, Optional.empty(), 1, Optional.empty());
        }

        public Ball withFace(Face shown) {
            return new Ball(this.at, this.radius, this.color, this.material, Optional.of(shown), this.alpha, this.bite);
        }

        public Ball withAlpha(double opacity) {
            return new Ball(this.at, this.radius, this.color, this.material, this.face, opacity, this.bite);
        }

        public Ball withBite(Bite taken) {
            return new Ball(this.at, this.radius, this.color, this.material, this.face, this.alpha, Optional.of(taken));
        }

        @Override
        public BeingPoint middle() {
            return this.at;
        }

        @Override
        public Ball turned(double cos, double sin, double by) {
            return new Ball(this.at.turned(cos, sin, by), this.radius, this.color, this.material, this.face, this.alpha,
                    this.bite.map(taken -> new Bite(taken.at().turned(cos, sin, by), taken.radius())));
        }

        @Override
        public Ball squashed(double height, double width) {
            return new Ball(this.at.squashed(height, width), this.radius, this.color, this.material, this.face, this.alpha,
                    this.bite.map(taken -> new Bite(taken.at().squashed(height, width), taken.radius())));
        }
    }

    /** A round piece missing from a ball, as the eye sees it: a disc of {@code radius} round {@code at}. */
    record Bite(BeingPoint at, double radius) {
    }

    /**
     * A ball swept from one place to another, changing its radius on the way: a body, an arm, a tail, a hood's tip. An
     * {@code upright} one is held square to the eye whichever way the being faces: it goes where the being goes but never
     * turns with it, as a sign is held up to be read.
     */
    record Limb(BeingPoint from, double fromRadius, BeingPoint to, double toRadius, Color color, Material material,
            double alpha, boolean upright) implements BeingPart {

        public static Limb soft(BeingPoint from, double fromRadius, BeingPoint to, double toRadius, Color color) {
            return new Limb(from, fromRadius, to, toRadius, color, Material.SOFT, 1, false);
        }

        public Limb as(Material other) {
            return new Limb(this.from, this.fromRadius, this.to, this.toRadius, this.color, other, this.alpha, this.upright);
        }

        public Limb withAlpha(double opacity) {
            return new Limb(this.from, this.fromRadius, this.to, this.toRadius, this.color, this.material, opacity,
                    this.upright);
        }

        public Limb heldUpright() {
            return new Limb(this.from, this.fromRadius, this.to, this.toRadius, this.color, this.material, this.alpha, true);
        }

        @Override
        public BeingPoint middle() {
            return new BeingPoint(this.from.x() + (this.to.x() - this.from.x()) / 2,
                    this.from.y() + (this.to.y() - this.from.y()) / 2, this.from.z() + (this.to.z() - this.from.z()) / 2);
        }

        @Override
        public Limb turned(double cos, double sin, double by) {
            if (!this.upright) {
                return new Limb(this.from.turned(cos, sin, by), this.fromRadius, this.to.turned(cos, sin, by), this.toRadius,
                        this.color, this.material, this.alpha, false);
            }
            double hx = (this.to.x() - this.from.x()) / 2;
            double hy = (this.to.y() - this.from.y()) / 2;
            double hz = (this.to.z() - this.from.z()) / 2;
            BeingPoint middle = this.middle().turned(cos, sin, by);
            return new Limb(new BeingPoint(middle.x() - hx, middle.y() - hy, middle.z() - hz), this.fromRadius,
                    new BeingPoint(middle.x() + hx, middle.y() + hy, middle.z() + hz), this.toRadius, this.color, this.material,
                    this.alpha, true);
        }

        @Override
        public Limb squashed(double height, double width) {
            return new Limb(this.from.squashed(height, width), this.fromRadius, this.to.squashed(height, width), this.toRadius,
                    this.color, this.material, this.alpha, this.upright);
        }
    }

    /**
     * A thin plate round {@code middle}, reaching {@code across} and {@code up} from it (half-axes in space); a
     * {@code squareness} below one squares its corners. It shows {@code front} where it faces the eye, {@code back}
     * where it is turned away.
     */
    record Plate(BeingPoint middle, BeingPoint across, BeingPoint up, double squareness, Color front, Color back)
            implements BeingPart {

        public static Plate of(BeingPoint middle, BeingPoint across, BeingPoint up, Color front, Color back) {
            return new Plate(middle, across, up, 1, front, back);
        }

        public Plate withSquareness(double share) {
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

        public static Veil wing(BeingPoint middle, BeingPoint across, BeingPoint up, Color color) {
            return new Veil(middle, across, up, color, 1);
        }

        public Veil withAlpha(double opacity) {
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
        public BeingPoint middle() {
            return this.at;
        }

        @Override
        public Halo turned(double cos, double sin, double by) {
            return new Halo(this.at.turned(cos, sin, by), this.radius, this.color, this.alpha);
        }

        @Override
        public Halo squashed(double height, double width) {
            return new Halo(this.at.squashed(height, width), this.radius, this.color, this.alpha);
        }
    }

    /**
     * A flat mark painted on a surface (a clock's hands, a rune, a cross): a line {@code width} wide through
     * {@code path}, shown only while {@code normal}, the way its surface faces, is turned toward the eye.
     */
    record Mark(List<BeingPoint> path, BeingPoint normal, double width, Color color) implements BeingPart {

        public Mark {
            path = List.copyOf(path);
        }

        @Override
        public BeingPoint middle() {
            return meanOf(this.path);
        }

        @Override
        public Mark turned(double cos, double sin, double by) {
            return new Mark(this.path.stream().map(point -> point.turned(cos, sin, by)).toList(), this.normal.spun(cos, sin),
                    this.width, this.color);
        }

        @Override
        public Mark squashed(double height, double width) {
            return new Mark(this.path.stream().map(point -> point.squashed(height, width)).toList(), this.normal, this.width,
                    this.color);
        }
    }

    /** A place on the way of a mass and how far round it the mass reaches there. */
    record Knot(BeingPoint at, double radius) {

        Knot moved(UnaryOperator<BeingPoint> move) {
            return new Knot(move.apply(this.at), this.radius);
        }
    }

    /**
     * A stripe round a mass, between two rings about the axis through their middles. Only the side of it turned to the eye
     * shows.
     */
    record Band(Knot from, Knot to, Color color) implements BeingPart {

        @Override
        public BeingPoint middle() {
            return meanOf(List.of(this.from.at(), this.to.at()));
        }

        @Override
        public Band turned(double cos, double sin, double by) {
            return this.moved(point -> point.turned(cos, sin, by));
        }

        @Override
        public Band squashed(double height, double width) {
            return this.moved(point -> point.squashed(height, width));
        }

        private Band moved(UnaryOperator<BeingPoint> move) {
            return new Band(this.from.moved(move), this.to.moved(move), this.color);
        }
    }

    /**
     * One soft mass swept through many places, from the {@code tipFrom}th on in another tone: a tail, a tongue, a hood's
     * peak. It has no edge at its root, which lies in the mass it grows out of.
     */
    record Bend(List<Knot> path, Color color, Color tip, int tipFrom) implements BeingPart {

        public Bend {
            path = List.copyOf(path);
        }

        /** The stretches between its places, from its root on. */
        List<Limb> limbs() {
            List<Limb> stretches = new ArrayList<>(this.path.size());
            for (int i = 0; i + 1 < this.path.size(); i++) {
                Knot a = this.path.get(i);
                Knot b = this.path.get(i + 1);
                stretches.add(Limb.soft(a.at(), a.radius(), b.at(), b.radius(), i < this.tipFrom ? this.color : this.tip));
            }
            return stretches;
        }

        @Override
        public List<BeingPart> stretches() {
            return List.copyOf(this.limbs());
        }

        @Override
        public BeingPoint middle() {
            return this.path.get(this.path.size() / 2).at();
        }

        @Override
        public Bend turned(double cos, double sin, double by) {
            return this.moved(point -> point.turned(cos, sin, by));
        }

        @Override
        public Bend squashed(double height, double width) {
            return this.moved(point -> point.squashed(height, width));
        }

        private Bend moved(UnaryOperator<BeingPoint> move) {
            return new Bend(this.path.stream().map(knot -> knot.moved(move)).toList(), this.color,
                    this.tip, this.tipFrom);
        }
    }

    /**
     * A flat face of cut stone round {@code corners}, all of one tone, which its {@code finish} chooses: a tone of
     * {@code color}, or of {@code shaded} where a flat one is turned from the light. It shows only its outer side, which its
     * corners turn round as the first three do.
     */
    record Facet(List<BeingPoint> corners, Color color, Color shaded, Finish finish) implements BeingPart {

        /** How a face takes its tone from the light. */
        public enum Finish {
            /** Any tone from shade to light, by how it faces the light. */
            CUT,
            /** One of three tones: the shade of its shaded colour, its own colour, light. */
            FLAT,
            /** The light one of those three, however it faces the light. */
            LIT,
            /** Its own colour whatever the light. */
            SHINING
        }

        public Facet {
            corners = List.copyOf(corners);
        }

        @Override
        public Facet turned(double cos, double sin, double by) {
            return this.moved(point -> point.turned(cos, sin, by));
        }

        @Override
        public Facet squashed(double height, double width) {
            return this.moved(point -> point.squashed(height, width));
        }

        Facet moved(UnaryOperator<BeingPoint> move) {
            return new Facet(this.corners.stream().map(move).toList(), this.color, this.shaded, this.finish);
        }

        @Override
        public BeingPoint middle() {
            return meanOf(this.corners);
        }

        /** The way its outer side faces. */
        public BeingPoint normal() {
            BeingPoint a = this.corners.get(0);
            BeingPoint b = this.corners.get(1);
            BeingPoint c = this.corners.get(2);
            return new BeingPoint((b.y() - a.y()) * (c.z() - a.z()) - (b.z() - a.z()) * (c.y() - a.y()),
                    (b.z() - a.z()) * (c.x() - a.x()) - (b.x() - a.x()) * (c.z() - a.z()),
                    (b.x() - a.x()) * (c.y() - a.y()) - (b.y() - a.y()) * (c.x() - a.x()));
        }
    }
}
