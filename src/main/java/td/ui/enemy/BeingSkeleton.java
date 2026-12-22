package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPart;
import td.ui.being.BeingPoint;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.Comparator;
import java.util.Optional;

/**
 * A being's bones as an x-ray shows them, read off its own masses so each being gets its own anatomy and it turns with
 * the being: a head is a skull with its sockets on the side it faces, the largest other mass a ribcage round a spine,
 * a thick limb a spine with ribs, a thin one a bone ending in a knuckle, a wing its veins, and a light a bright core.
 * A sheer mass, a plate (armour, a shield), a halo, a mark or a faint part shows nothing, and a being with next to no
 * bones shows a core in its middle instead. A being that declares its bones shows those alone.
 */
final class BeingSkeleton {

    /** All measures in body radii. A limb or mass at least this thick is a trunk: a spine with ribs. */
    private static final double TRUNK = 0.42;
    private static final double BONE_WIDTH = 0.09;
    private static final double VEIN_WIDTH = 0.05;
    private static final double MIN_KNUCKLE = 0.07;
    private static final double KNUCKLE_SHARE = 0.3;
    private static final double SKULL_SHARE = 0.55;
    private static final double MAX_SKULL = 0.4;
    private static final double CORE_SHARE = 0.45;
    private static final double MAX_CORE = 0.35;
    /** Bones covering less than this share of the body's disc read as none. */
    private static final double BARE = 0.05;
    private static final int RIBS = 3;
    private static final double RIB_WIDTH = 0.62;
    private static final double VEIN_FAN = 0.6;
    /** A part fainter than this is a ghost or a twin, with no bones of its own. */
    private static final double SOLID = 0.5;
    /** The sockets sit this far either side of the way the head faces (radians), and show once turned toward the eye. */
    private static final double SOCKET_SPREAD = 0.45;
    private static final double SOCKET_SEEN = 0.1;

    private BeingSkeleton() {
    }

    /** {@code being}'s bones facing {@code facing}, round its ground centre, in pixels of a body radius {@code radius}. */
    static Shape of(Being being, double facing, double radius) {
        return being.bones().map(bones -> DeclaredBones.of(bones, being.hover(), facing, radius))
                .orElseGet(() -> readOff(being, facing, radius));
    }

    private static Area readOff(Being being, double facing, double radius) {
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        Optional<BeingPart.Ball> chest = chest(being);
        Area bones = new Area();
        Path2D.Double lines = new Path2D.Double();
        Path2D.Double veins = new Path2D.Double();
        for (BeingPart drawn : being.parts()) {
            boolean isChest = chest.map(part -> part == drawn).orElse(false);
            switch (drawn.turned(cos, sin, being.hover())) {
                case BeingPart.Ball ball -> ball(bones, lines, ball, isChest, facing, radius);
                case BeingPart.Limb limb -> limb(bones, lines, limb, radius);
                case BeingPart.Veil veil -> veins(veins, veil, radius);
                case BeingPart.Plate _, BeingPart.Halo _, BeingPart.Mark _, BeingPart.Facet _, BeingPart.Band _, BeingPart.Bend _ -> {
                }
            }
        }
        bones.add(new Area(stroke(radius * BONE_WIDTH).createStrokedShape(lines)));
        bones.add(new Area(stroke(radius * VEIN_WIDTH).createStrokedShape(veins)));
        if (covered(bones) < BARE * Math.PI * radius * radius) {
            // A being of glass, water or mist: a core in its middle, so a shock that bares bones still shows inside it.
            bones.add(core(new BeingPoint(0, 0, being.extent().centre() / BeingPainter.LIFT), MAX_CORE, radius));
        }
        return bones;
    }

    /** The largest faceless solid mass thick enough to hold ribs, or none: only one mass of a being is its chest. */
    private static Optional<BeingPart.Ball> chest(Being being) {
        return being.parts().stream()
                .filter(BeingPart.Ball.class::isInstance)
                .map(BeingPart.Ball.class::cast)
                .filter(ball -> ball.face().isEmpty() && ball.alpha() >= SOLID && bony(ball.material())
                        && ball.radius() >= TRUNK)
                .max(Comparator.comparingDouble(BeingPart.Ball::radius));
    }

    private static boolean bony(BeingPart.Material material) {
        return material == BeingPart.Material.SOFT || material == BeingPart.Material.STONE;
    }

    private static void ball(Area bones, Path2D.Double lines, BeingPart.Ball ball, boolean chest, double facing,
                             double radius) {
        if (ball.alpha() < SOLID) {
            return;
        } else if (ball.material() == BeingPart.Material.LAMP) {
            bones.add(core(ball.at(), Math.min(ball.radius() * CORE_SHARE, MAX_CORE), radius));
        } else if (!bony(ball.material())) {
            return;
        } else if (ball.face().isPresent()) {
            bones.add(skull(ball, facing, radius));
        } else if (chest) {
            cage(lines, ball.at(), new BeingPoint(0, 0, ball.radius()), ball.radius(), radius);
        } else if (ball.radius() < TRUNK) {
            bones.add(knuckle(ball.at(), ball.radius() * KNUCKLE_SHARE, radius));
        }
    }

    private static void limb(Area bones, Path2D.Double lines, BeingPart.Limb limb, double radius) {
        double thick = Math.max(limb.fromRadius(), limb.toRadius());
        BeingPoint from = limb.from();
        BeingPoint to = limb.to();
        BeingPoint middle = new BeingPoint((from.x() + to.x()) / 2, (from.y() + to.y()) / 2, (from.z() + to.z()) / 2);
        if (limb.alpha() < SOLID) {
            return;
        } else if (limb.material() == BeingPart.Material.LAMP) {
            bones.add(core(middle, Math.min(thick * CORE_SHARE, MAX_CORE), radius));
        } else if (!bony(limb.material())) {
            return;
        } else if (thick >= TRUNK) {
            BeingPoint half = new BeingPoint((to.x() - from.x()) / 2, (to.y() - from.y()) / 2, (to.z() - from.z()) / 2);
            cage(lines, middle, half, thick, radius);
        } else {
            lines.moveTo(from.x() * radius, from.screenY() * radius);
            lines.lineTo(to.x() * radius, to.screenY() * radius);
            bones.add(knuckle(to, thick * KNUCKLE_SHARE, radius));
        }
    }

    /** A spine along {@code axis} either side of {@code middle}, ribs across it {@code thick} wide. */
    private static void cage(Path2D.Double lines, BeingPoint middle, BeingPoint axis, double thick, double radius) {
        double ax = axis.x();
        double ay = axis.screenY();
        double length = Math.hypot(ax, ay);
        if (length < thick * 0.1) {
            // Seen end on, the spine shows as standing up the screen.
            ax = 0;
            ay = -thick;
            length = thick;
        }
        double ux = ax / length;
        double uy = ay / length;
        double reach = Math.max(length, thick * 0.6);
        double mx = middle.x();
        double my = middle.screenY();
        lines.moveTo((mx - ux * reach) * radius, (my - uy * reach) * radius);
        lines.lineTo((mx + ux * reach) * radius, (my + uy * reach) * radius);
        for (int i = 0; i < RIBS; i++) {
            double along = (2.0 * i / (RIBS - 1) - 1) * 0.36;
            double width = thick * RIB_WIDTH * (1 - Math.abs(along) * 0.6);
            double cx = mx + ux * reach * along;
            double cy = my + uy * reach * along;
            lines.moveTo((cx - uy * width) * radius, (cy + ux * width) * radius);
            lines.quadTo((cx - ux * width * 0.35) * radius, (cy - uy * width * 0.35) * radius,
                    (cx + uy * width) * radius, (cy - ux * width) * radius);
        }
    }

    /** A skull in {@code head}, its sockets on the side it faces where that side turns toward the eye. */
    private static Area skull(BeingPart.Ball head, double facing, double radius) {
        double size = Math.min(head.radius() * SKULL_SHARE, MAX_SKULL);
        double cx = head.at().x();
        double cy = head.at().screenY();
        Area skull = disc(cx, cy, size, radius);
        double view = Math.hypot(1, BeingPainter.LIFT);
        for (int side = -1; side <= 1; side += 2) {
            double bearing = facing + side * SOCKET_SPREAD;
            BeingPoint normal = new BeingPoint(Math.cos(bearing) * 0.9, Math.sin(bearing) * 0.9, 0.2);
            double seen = (normal.y() + normal.z() * BeingPainter.LIFT) / view;
            if (seen > SOCKET_SEEN) {
                double socket = size * 0.3 * Math.min(1, seen * 1.6);
                skull.subtract(disc(cx + normal.x() * size * 0.75, cy + normal.screenY() * size * 0.75, socket, radius));
            }
        }
        return skull;
    }

    /** A wing's veins, fanning from its root to its far edge. */
    private static void veins(Path2D.Double veins, BeingPart.Veil wing, double radius) {
        if (wing.alpha() < SOLID) {
            return;
        }
        BeingPoint middle = wing.middle();
        BeingPoint across = wing.across();
        BeingPoint up = wing.up();
        BeingPoint root = new BeingPoint(middle.x() - across.x(), middle.y() - across.y(), middle.z() - across.z());
        for (int k = -1; k <= 1; k++) {
            double fan = k * VEIN_FAN;
            BeingPoint tip = new BeingPoint(middle.x() + across.x() + up.x() * fan, middle.y() + across.y() + up.y() * fan,
                    middle.z() + across.z() + up.z() * fan);
            veins.moveTo(root.x() * radius, root.screenY() * radius);
            veins.lineTo(tip.x() * radius, tip.screenY() * radius);
        }
    }

    /** How much of the board {@code shape} covers, in square pixels. */
    private static double covered(Area shape) {
        double twice = 0;
        double[] point = new double[6];
        double startX = 0;
        double startY = 0;
        double lastX = 0;
        double lastY = 0;
        for (PathIterator path = shape.getPathIterator(null, 0.25); !path.isDone(); path.next()) {
            switch (path.currentSegment(point)) {
                case PathIterator.SEG_MOVETO -> {
                    startX = point[0];
                    startY = point[1];
                    lastX = startX;
                    lastY = startY;
                }
                case PathIterator.SEG_LINETO -> {
                    twice += lastX * point[1] - point[0] * lastY;
                    lastX = point[0];
                    lastY = point[1];
                }
                default -> {
                    twice += lastX * startY - startX * lastY;
                    lastX = startX;
                    lastY = startY;
                }
            }
        }
        // An area's holes wind against its outlines, so the signed sum is what it covers.
        return Math.abs(twice) / 2;
    }

    private static Area knuckle(BeingPoint at, double size, double radius) {
        return disc(at.x(), at.screenY(), Math.max(MIN_KNUCKLE, size), radius);
    }

    /** A light's core: a four-point star. */
    private static Area core(BeingPoint at, double size, double radius) {
        Path2D.Double star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            double reach = (i % 2 == 0 ? size : size * 0.35) * radius;
            double x = at.x() * radius + Math.cos(angle) * reach;
            double y = at.screenY() * radius + Math.sin(angle) * reach;
            if (i == 0) {
                star.moveTo(x, y);
            } else {
                star.lineTo(x, y);
            }
        }
        star.closePath();
        return new Area(star);
    }

    private static Area disc(double x, double y, double size, double radius) {
        return new Area(new Ellipse2D.Double((x - size) * radius, (y - size) * radius, size * 2 * radius, size * 2 * radius));
    }

    private static BasicStroke stroke(double width) {
        return new BasicStroke((float) Math.max(0.8, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
}
