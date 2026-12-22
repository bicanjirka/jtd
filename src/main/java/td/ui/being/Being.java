package td.ui.being;

import java.util.List;
import java.util.Optional;

/**
 * A being as it stands in one pose, facing {@code +x} on its ground centre: the hand it is painted by, its masses in the
 * order they were laid, how far it hovers over its shadow, how wide that shadow is, and the bones it declares, all in body
 * radii. One may declare that it has none, where one that declares nothing shows bones read off its masses.
 */
public record Being(Style style, List<Mass> masses, double hover, double shadow, Optional<List<Bone>> bones) {

    /** A long tail or antenna shouldn't lift the signs off the body they belong to. */
    private static final double SIGNS_LIMIT = 1.3;

    /** The hand a being is painted by: how each of its matters (soft, stone, cut faces, light) takes the light. */
    public enum Style {
        /** Gouache: planes of shade and light with brush dabs over them. */
        PAINTED,
        /** Round and smooth in two or three flat tones with crisp edges; a cut face keeps its tone as the being turns. */
        SMOOTH
    }

    /**
     * One part of a being. One with a {@code seat} lies before or behind its neighbours as if it stood at that point, so
     * what sits on a body goes with the body however the being turns; of two on one seat the later laid is in front.
     * One that is {@code shed} has fallen or flown off it.
     */
    record Mass(BeingPart part, Optional<BeingPoint> seat, boolean shed) {

        static Mass of(BeingPart part) {
            return new Mass(part, Optional.empty(), false);
        }

        Mass turned(double cos, double sin, double by) {
            return new Mass(this.part.turned(cos, sin, by), this.seat.map(point -> point.turned(cos, sin, by)), this.shed);
        }

        Mass squashed(double height, double width) {
            return new Mass(this.part.squashed(height, width), this.seat.map(point -> point.squashed(height, width)), this.shed);
        }

        /** Nearer the eye is later: further down the board, or higher. */
        double depth() {
            return this.seat.map(point -> point.y() + point.z()).orElseGet(() -> PlacedMass.depth(this.part));
        }
    }

    public Being {
        masses = List.copyOf(masses);
        bones = bones.map(List::copyOf);
    }

    /** A being painted in gouache that sheds nothing, whose bones are read off its masses. */
    public Being(List<BeingPart> parts, double hover, double shadow) {
        this(Style.PAINTED, parts.stream().map(Mass::of).toList(), hover, shadow, Optional.empty());
    }

    /** Its own parts, without what it sheds. */
    public List<BeingPart> parts() {
        return this.masses.stream().filter(mass -> !mass.shed()).map(Mass::part).toList();
    }

    /** What falls or flies off it: painted with it but no part of its body. */
    public List<BeingPart> shed() {
        return this.masses.stream().filter(Mass::shed).map(Mass::part).toList();
    }

    /**
     * How far this being reaches round its point, whichever way it faces, in body radii: its body alone, since what
     * it sheds comes and goes.
     */
    public BodyExtent extent() {
        double reach = this.shadow;
        double above = 0;
        double beneath = 0;
        for (BeingPart part : this.masses.stream().filter(mass -> !mass.shed()).flatMap(mass -> mass.part().stretches().stream()).toList()) {
            double radius = radiusOf(part);
            for (BeingPoint corner : corners(part)) {
                double plan = Math.hypot(corner.x(), corner.y()) + radius;
                double rise = BeingPainter.LIFT * (corner.z() + this.hover);
                reach = Math.max(reach, plan);
                above = Math.max(above, plan + rise);
                beneath = Math.max(beneath, plan - rise);
            }
        }
        // What wraps a standing being must also reach from its feet to its top.
        boolean smooth = this.style == Style.SMOOTH;
        // What hangs under a flier leaves its veil, and the floor between the two, to be seen.
        double lowest = smooth && this.hover > 0 ? Math.max(beneath, SmoothPainter.shadowOf(this, 1).getMaxY()) : beneath;
        return BodyExtent.of(Math.max(reach, (above + beneath) / 2), above, lowest, 0, (above - beneath) / 2,
                Math.min(above, SIGNS_LIMIT + (smooth ? BeingPainter.LIFT * this.hover : 0)));
    }

    private static List<BeingPoint> corners(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> List.of(ball.at());
            // An upright limb turns round its middle, reaching its half length from there whichever way it faces.
            case BeingPart.Limb limb when limb.upright() -> List.of(middleOf(limb, limb.from()), middleOf(limb, limb.to()));
            case BeingPart.Limb limb -> List.of(limb.from(), limb.to());
            case BeingPart.Plate plate -> spread(plate.middle(), plate.across(), plate.up());
            case BeingPart.Veil veil -> spread(veil.middle(), veil.across(), veil.up());
            // A halo is light, not body, and a band lies on a mass: nothing measures round them.
            case BeingPart.Halo _, BeingPart.Band _ -> List.of();
            case BeingPart.Bend bend -> bend.path().stream().map(BeingPart.Knot::at).toList();
            case BeingPart.Mark mark -> mark.path();
            case BeingPart.Facet facet -> facet.corners();
        };
    }

    private static double radiusOf(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.radius();
            case BeingPart.Limb limb when limb.upright() -> Math.max(limb.fromRadius(), limb.toRadius())
                    + Math.hypot(limb.to().x() - limb.from().x(), limb.to().y() - limb.from().y()) / 2;
            case BeingPart.Limb limb -> Math.max(limb.fromRadius(), limb.toRadius());
            case BeingPart.Plate _, BeingPart.Veil _, BeingPart.Halo _, BeingPart.Mark _, BeingPart.Facet _,
                 BeingPart.Band _ -> 0;
            case BeingPart.Bend bend -> bend.path().stream().mapToDouble(BeingPart.Knot::radius).max().orElse(0);
        };
    }

    /** The middle of a limb in plan, at the height of one of its ends. */
    private static BeingPoint middleOf(BeingPart.Limb limb, BeingPoint end) {
        return new BeingPoint((limb.from().x() + limb.to().x()) / 2, (limb.from().y() + limb.to().y()) / 2, end.z());
    }

    private static List<BeingPoint> spread(BeingPoint middle, BeingPoint across, BeingPoint up) {
        return List.of(
                new BeingPoint(middle.x() + across.x(), middle.y() + across.y(), middle.z() + across.z()),
                new BeingPoint(middle.x() - across.x(), middle.y() - across.y(), middle.z() - across.z()),
                new BeingPoint(middle.x() + up.x(), middle.y() + up.y(), middle.z() + up.z()),
                new BeingPoint(middle.x() - up.x(), middle.y() - up.y(), middle.z() - up.z()));
    }
}
