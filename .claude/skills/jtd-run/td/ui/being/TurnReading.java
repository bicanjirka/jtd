package td.ui.being;

import td.ui.paint.SceneLight;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What changes all at once in a being as it turns from one facing to the next, read off its parts as the painter sorts
 * and tones them: two parts that overlap and swap which lies in front, and a flat plane that takes another tone. Lab code.
 */
public final class TurnReading {

    /** A tone that moves less than this, summed over red, green and blue, is not seen to change. */
    private static final int TONE_SEEN = 24;

    private TurnReading() {
    }

    /** One such change from {@code facing} to the next: what it is, and how many square pixels of the screen it covers. */
    public record Change(int facing, double area, String what) {
    }

    private record Seen(BeingPart part, Shape outline, double depth) {
    }

    /**
     * The changes of {@code being} through a turn of {@code facings}, at a body radius of {@code radius} screen pixels,
     * each at least {@code least} square pixels large. Two parts of one colour that swap are left out: it is not seen.
     */
    public static List<Change> through(Being being, int facings, double radius, double least) {
        List<Change> changes = new ArrayList<>();
        for (int facing = 0; facing < facings; facing++) {
            List<Seen> from = seen(being, BeingPictures.facingRadians(facing, facings), radius);
            List<Seen> to = seen(being, BeingPictures.facingRadians(facing + 1, facings), radius);
            for (int i = 0; i < from.size(); i++) {
                tone(being.style(), facing, i, from.get(i), to.get(i), least).ifPresent(changes::add);
                for (int k = i + 1; k < from.size(); k++) {
                    swap(facing, i, k, List.of(from.get(i), from.get(k), to.get(i), to.get(k)), least).ifPresent(changes::add);
                }
            }
        }
        return changes;
    }

    private static List<Seen> seen(Being being, double facing, double radius) {
        List<Seen> seen = new ArrayList<>();
        for (Being.Mass mass : being.masses().stream().filter(mass -> !mass.shed()).toList()) {
            Being.Mass turned = mass.turned(Math.cos(facing), Math.sin(facing), being.hover());
            seen.add(new Seen(turned.part(), BeingOutlines.outline(turned.part(), being.style(), radius, facing, 0), turned.depth()));
        }
        return seen;
    }

    private static Optional<Change> swap(int facing, int i, int k, List<Seen> pair, double least) {
        double before = pair.get(0).depth() - pair.get(1).depth();
        double after = pair.get(2).depth() - pair.get(3).depth();
        if (before * after >= 0 || pair.stream().anyMatch(seen -> seen.outline() == null || turnedAway(seen.part()))
                || colorOf(pair.get(0).part()).equals(colorOf(pair.get(1).part()))) {
            return Optional.empty();
        }
        double area = Math.min(shared(pair.get(0).outline(), pair.get(1).outline()), shared(pair.get(2).outline(), pair.get(3).outline()));
        if (area < least) {
            return Optional.empty();
        }
        boolean firstComesForward = after > 0;
        return Optional.of(new Change(facing, area, named(firstComesForward ? i : k, pair.get(firstComesForward ? 0 : 1).part())
                + " jumps in front of " + named(firstComesForward ? k : i, pair.get(firstComesForward ? 1 : 0).part())));
    }

    private static Optional<Change> tone(Being.Style style, int facing, int i, Seen from, Seen to, double least) {
        if (from.outline() == null || turnedAway(from.part()) || turnedAway(to.part())) {
            return Optional.empty();
        }
        Color before = toneOf(style, from.part());
        Color after = toneOf(style, to.part());
        int moved = Math.abs(before.getRed() - after.getRed()) + Math.abs(before.getGreen() - after.getGreen())
                + Math.abs(before.getBlue() - after.getBlue());
        double area = Math.min(covered(new Area(from.outline())), covered(new Area(to.outline())));
        return moved < TONE_SEEN || area < least ? Optional.empty()
                : Optional.of(new Change(facing, area, named(i, from.part()) + " turns " + hex(before) + " to " + hex(after)));
    }

    /** The one tone a flat plane is painted in; any other part's own colour, which its turn does not change. */
    private static Color toneOf(Being.Style style, BeingPart part) {
        return switch (part) {
            case BeingPart.Plate plate -> BeingPainter.facesTheEye(plate.across(), plate.up()) ? plate.front() : plate.back();
            case BeingPart.Facet facet -> switch (style) {
                case PAINTED -> GouachePainter.toneOf(facet, facet.normal(), SceneLight.none());
                case SMOOTH -> SmoothPainter.toneOf(facet, facet.normal(), SceneLight.none());
            };
            case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Veil _, BeingPart.Halo _, BeingPart.Mark _,
                 BeingPart.Band _, BeingPart.Bend _ -> colorOf(part);
        };
    }

    private static Color colorOf(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.color();
            case BeingPart.Limb limb -> limb.color();
            case BeingPart.Plate plate -> plate.front();
            case BeingPart.Veil veil -> veil.color();
            case BeingPart.Halo halo -> halo.color();
            case BeingPart.Mark mark -> mark.color();
            case BeingPart.Facet facet -> facet.color();
            case BeingPart.Band band -> band.color();
            case BeingPart.Bend bend -> bend.color();
        };
    }

    /** Whether {@code part} is a face that shows only its outer side and has it turned from the eye. */
    private static boolean turnedAway(BeingPart part) {
        return part instanceof BeingPart.Facet facet && facet.normal().y() * BeingPainter.LIFT + facet.normal().z() <= 0;
    }

    private static String named(int index, BeingPart part) {
        return part.getClass().getSimpleName().toLowerCase(Locale.ROOT) + " " + index + " (" + hex(colorOf(part)) + ")";
    }

    private static String hex(Color color) {
        return String.format("#%06X", color.getRGB() & 0xffffff);
    }

    private static double shared(Shape a, Shape b) {
        Rectangle2D box = a.getBounds2D();
        if (!box.intersects(b.getBounds2D())) {
            return 0;
        }
        Area both = new Area(a);
        both.intersect(new Area(b));
        return covered(both);
    }

    private static double covered(Area area) {
        double twice = 0;
        double[] point = new double[6];
        double[] start = new double[2];
        double[] last = new double[2];
        for (PathIterator path = area.getPathIterator(null, 0.1); !path.isDone(); path.next()) {
            int segment = path.currentSegment(point);
            double[] to = segment == PathIterator.SEG_CLOSE ? start : point;
            if (segment == PathIterator.SEG_MOVETO) {
                start = new double[] {point[0], point[1]};
            } else {
                twice += last[0] * to[1] - to[0] * last[1];
            }
            last = new double[] {to[0], to[1]};
        }
        return Math.abs(twice) / 2;
    }
}
