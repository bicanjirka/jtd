package td.ui.being;

import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A mass of a being placed for one picture: the part turned and raised, its outline on the screen, the seed of all that
 * varies in it, and how near the eye it is.
 */
record PlacedMass(BeingPart part, Shape outline, long seed, double depth) {

    /** A mark is sorted just in front of the nearest point it is painted through, so its own surface never covers it. */
    private static final double MARK_LEAD = 0.05;
    /** The masses of {@code being} turned to {@code facing}, back to front. */
    static List<PlacedMass> of(Being being, double facing, double radius, long seed) {
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        List<PlacedMass> placed = new ArrayList<>(being.masses().size());
        for (int i = 0; i < being.masses().size(); i++) {
            Being.Mass mass = being.masses().get(i).turned(cos, sin, being.hover());
            long partSeed = seed * 104_729L + 7919L * (i + 1);
            placed.add(new PlacedMass(mass.part(), BeingOutlines.outline(mass.part(), being.style(), radius, facing, partSeed), partSeed,
                    mass.depth()));
        }
        placed.sort(Comparator.comparingDouble(PlacedMass::depth));
        return placed;
    }

    /** Everything {@code placed} covers, as one path: to be measured. */
    static Shape silhouette(List<PlacedMass> placed) {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (PlacedMass mass : placed) {
            if (mass.outline() != null) {
                all.append(mass.outline(), false);
            }
        }
        return all;
    }

    /**
     * What {@code placed} covers, in as few shapes as can be filled one after another: one of all the
     * masses that run the same way round, and each other mass alone, since in one fill it would be cut out of the rest.
     */
    static List<Shape> fills(List<PlacedMass> placed) {
        Path2D.Double together = new Path2D.Double(Path2D.WIND_NON_ZERO);
        List<Shape> fills = new ArrayList<>();
        for (PlacedMass mass : placed) {
            if (mass.outline() == null) {
                continue;
            }
            if (BeingOutlines.runsOneWay(mass.part(), mass.outline())) {
                together.append(mass.outline(), false);
            } else {
                fills.add(mass.outline());
            }
        }
        if (together.getCurrentPoint() != null) {
            fills.add(together);
        }
        return fills;
    }

    /** How near the eye {@code part} is by itself, for one that has no seat: the further down the board or the higher, the nearer. */
    static double depth(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.at().y() + ball.at().z();
            case BeingPart.Limb limb -> (limb.fromRadius() * (limb.from().y() + limb.from().z())
                    + limb.toRadius() * (limb.to().y() + limb.to().z())) / (limb.fromRadius() + limb.toRadius());
            case BeingPart.Plate plate -> plate.middle().y() + plate.middle().z();
            case BeingPart.Veil veil -> veil.middle().y() + veil.middle().z();
            case BeingPart.Halo halo -> halo.at().y() + halo.at().z();
            case BeingPart.Mark mark -> mark.path().stream().mapToDouble(point -> point.y() + point.z()).max().orElse(0)
                    + MARK_LEAD;
            case BeingPart.Facet facet -> facet.middle().y() + facet.middle().z();
            case BeingPart.Bend bend -> bend.middle().y() + bend.middle().z();
            case BeingPart.Band band -> band.middle().y() + band.middle().z() + Math.max(band.from().radius(), band.to().radius());
        };
    }
}
