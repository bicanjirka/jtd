package td.ui.being;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A being as it stands in one pose, facing {@code +x} on its ground centre: its masses, what falls or flies off it
 * ({@code shed}, painted with it but no part of its body), how far it hovers over its shadow, how wide that shadow is, and
 * the bones it declares, all in body radii. One may declare that it has none, where
 * one that declares nothing shows bones read off its masses.
 */
public record Being(List<BeingPart> parts, List<BeingPart> shed, double hover, double shadow, Optional<List<Bone>> bones) {

    public Being {
        parts = List.copyOf(parts);
        shed = List.copyOf(shed);
        bones = bones.map(List::copyOf);
    }

    /** A being that sheds nothing, whose bones are read off its masses. */
    public Being(List<BeingPart> parts, double hover, double shadow) {
        this(parts, List.of(), hover, shadow, Optional.empty());
    }

    /** All that is painted of it: its own masses, then what it sheds. */
    List<BeingPart> painted() {
        return this.shed.isEmpty() ? this.parts : Stream.concat(this.parts.stream(), this.shed.stream()).toList();
    }

    /**
     * How far this being reaches round its point, whichever way it faces, in body radii: its body alone, since what it
     * sheds comes and goes.
     */
    public BodyExtent extent() {
        double reach = this.shadow;
        double above = 0;
        double beneath = 0;
        for (BeingPart part : this.parts) {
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
        return BodyExtent.of(Math.max(reach, (above + beneath) / 2), above, beneath, 0, (above - beneath) / 2);
    }

    private static List<BeingPoint> corners(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> List.of(ball.at());
            // An upright limb turns round its middle, reaching its half length from there whichever way it faces.
            case BeingPart.Limb limb when limb.upright() -> List.of(middleOf(limb, limb.from()), middleOf(limb, limb.to()));
            case BeingPart.Limb limb -> List.of(limb.from(), limb.to());
            case BeingPart.Plate plate -> spread(plate.middle(), plate.across(), plate.up());
            case BeingPart.Veil veil -> spread(veil.middle(), veil.across(), veil.up());
            // A halo is light, not body: nothing measures round it.
            case BeingPart.Halo _ -> List.of();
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
            case BeingPart.Plate _, BeingPart.Veil _, BeingPart.Halo _, BeingPart.Mark _, BeingPart.Facet _ -> 0;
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
