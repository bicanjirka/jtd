package td.ui.enemy;

import java.util.List;

/**
 * A being as it stands in one pose, facing {@code +x} on its ground centre: its masses, how far it hovers over its
 * shadow, and how wide that shadow is, all in body radii.
 */
record Being(List<BeingPart> parts, double hover, double shadow) {

    Being {
        parts = List.copyOf(parts);
    }

    /** How far this being reaches round its point, whichever way it faces, in body radii. */
    BodyExtent extent() {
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
            case BeingPart.Limb limb -> List.of(limb.from(), limb.to());
            case BeingPart.Plate plate -> spread(plate.middle(), plate.across(), plate.up());
            case BeingPart.Veil veil -> spread(veil.middle(), veil.across(), veil.up());
            // A halo is light, not body: nothing measures round it.
            case BeingPart.Halo _ -> List.of();
            case BeingPart.Mark mark -> mark.path();
        };
    }

    private static double radiusOf(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.radius();
            case BeingPart.Limb limb -> Math.max(limb.fromRadius(), limb.toRadius());
            case BeingPart.Plate _, BeingPart.Veil _, BeingPart.Halo _, BeingPart.Mark _ -> 0;
        };
    }

    private static List<BeingPoint> spread(BeingPoint middle, BeingPoint across, BeingPoint up) {
        return List.of(
                new BeingPoint(middle.x() + across.x(), middle.y() + across.y(), middle.z() + across.z()),
                new BeingPoint(middle.x() - across.x(), middle.y() - across.y(), middle.z() - across.z()),
                new BeingPoint(middle.x() + up.x(), middle.y() + up.y(), middle.z() + up.z()),
                new BeingPoint(middle.x() - up.x(), middle.y() - up.y(), middle.z() - up.z()));
    }
}
