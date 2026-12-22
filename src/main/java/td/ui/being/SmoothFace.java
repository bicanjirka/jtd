package td.ui.being;

import td.ui.paint.BoardProjection;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * A face laid on its round head as it would lie there: the dark of a hood and the eyes are caps of the ball, so as the head
 * turns away they narrow at its rim until nothing of them is left, and none of them comes or goes at once.
 */
final class SmoothFace {

    private static final double VIEW_LENGTH = Math.hypot(BoardProjection.LIFT, 1);
    private static final Color GLINT = new Color(255, 255, 255, 235);
    private static final int CORNERS = 28;
    /** How far a head seen from the side is turned toward the player, in radians, so its face is never seen on edge. */
    private static final double LOOKS_OUT = 0.5;
    /** How high up its head a hood's opening is, in shares of how high its eyes are. */
    private static final double OPENING_LIFT = 0.7;
    /** How much of its opening a hood turned away keeps, and how square to the eye of the player it shows it whole. */
    private static final double OPENING_BEHIND = 0.6;
    private static final double OPENS_AT = 0.4;
    /** An eye lies a little inside the rim, and is this much taller than wide. */
    private static final double EYE_DEPTH = 0.86;
    private static final double EYE_TALL = 1.12;
    /** How square to the eye of the player one of the being's eyes must be to show at all, and to show whole. */
    private static final double EYE_SHUT = 0.16;
    private static final double EYE_OPENS = 0.5;
    /** A narrowed eye: how much of its height is left, how much broader it grows, and how far its inner end leans down. */
    private static final double NARROW_TALL = 0.62;
    private static final double NARROW_WIDE = 1.15;
    private static final double NARROW_SLANT = 0.45;
    /** How far aside of the middle of the face, in head radii, an eye leans in full. */
    private static final double SLANT_FULL = 0.2;
    /** How far round the head a slit runs past each eye, in eye spreads. */
    private static final double SLIT_REACH = 1.35;

    private SmoothFace() {
    }

    static void paint(Graphics2D g, Face face, Shape head, double cx, double cy, double r, double radius, double ahead) {
        double facing = ahead + LOOKS_OUT * Math.cos(ahead);
        face.patch().ifPresent(patch -> {
            g.setColor(patch);
            if (face.opening() == Face.Opening.SLIT) {
                slit(g, face, head, cx, cy, r, facing);
            } else {
                double[] middle = direction(facing, face.eyes().lift() * OPENING_LIFT);
                double open = Math.clamp(OPENING_BEHIND + (1 - OPENING_BEHIND) * seen(middle) / OPENS_AT, OPENING_BEHIND, 1);
                g.fill(cap(middle, Math.asin(Math.min(1, face.patchSize())) * open, cx, cy, r));
            }
        });
        double middle = across(direction(facing, face.eyes().lift()));
        for (int side = -1; side <= 1; side += 2) {
            eye(g, face.eyes(), direction(facing + side * face.eyes().spread(), face.eyes().lift()), middle, cx, cy, r, radius);
        }
    }

    private static void eye(Graphics2D g, Face.Eyes eyes, double[] at, double middle, double cx, double cy, double r, double radius) {
        double open = Math.min(1, (seen(at) - EYE_SHUT) / (EYE_OPENS - EYE_SHUT));
        if (open <= 0) {
            return;
        }
        double wide = eyes.size() * radius;
        AffineTransform place = AffineTransform.getTranslateInstance(cx + across(at) * r * EYE_DEPTH, cy + down(at) * r * EYE_DEPTH);
        double rim = Math.atan2(down(at), across(at));
        place.rotate(rim);
        place.scale(open, 1);
        place.rotate(-rim);
        if (eyes.narrowed()) {
            place.rotate(-NARROW_SLANT * Math.clamp((across(at) - middle) / SLANT_FULL, -1, 1));
            place.scale(NARROW_WIDE, NARROW_TALL);
        }
        g.setColor(eyes.color());
        g.fill(place.createTransformedShape(new Ellipse2D.Double(-wide, -wide * EYE_TALL, wide * 2, wide * 2 * EYE_TALL)));
        if (!eyes.glowing()) {
            double glint = wide * 0.55;
            g.setColor(GLINT);
            g.fill(place.createTransformedShape(new Ellipse2D.Double(-wide * 0.62, -wide * 0.8, glint, glint)));
        }
    }

    /** What the eye sees of the part of a ball within {@code round} radians of {@code middle}: up to the ball's rim. */
    private static Shape cap(double[] middle, double round, double cx, double cy, double r) {
        double plan = Math.hypot(middle[0], middle[1]);
        double[] side = {-middle[1] / plan, middle[0] / plan, 0};
        double[] up = {-middle[0] * middle[2] / plan, -middle[1] * middle[2] / plan, plan};
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < CORNERS; i++) {
            double a = 2 * Math.PI * i / CORNERS;
            double[] at = new double[3];
            for (int k = 0; k < at.length; k++) {
                at[k] = middle[k] * Math.cos(round) + (side[k] * Math.cos(a) + up[k] * Math.sin(a)) * Math.sin(round);
            }
            // What has turned past the rim is hidden behind it: the part still seen ends at the rim.
            double out = seen(at) < 0 ? 1 / Math.hypot(across(at), down(at)) : 1;
            double x = cx + across(at) * out * r;
            double y = cy + down(at) * out * r;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    /** A helm's slit: a dark band round the head at the height of its eyes, through both, on the side the eye sees. */
    private static void slit(Graphics2D g, Face face, Shape head, double cx, double cy, double r, double facing) {
        Path2D.Double band = new Path2D.Double();
        for (int k = -CORNERS / 2; k <= CORNERS / 2; k++) {
            double[] at = direction(facing + SLIT_REACH * face.eyes().spread() * k * 2 / CORNERS, face.eyes().lift());
            if (seen(at) < 0) {
                continue;
            }
            if (band.getCurrentPoint() == null) {
                band.moveTo(cx + across(at) * r, cy + down(at) * r);
            } else {
                band.lineTo(cx + across(at) * r, cy + down(at) * r);
            }
        }
        if (band.getCurrentPoint() != null) {
            Shape clip = g.getClip();
            g.clip(head);
            g.setStroke(new BasicStroke((float) (r * face.patchSize()), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g.draw(band);
            g.setClip(clip);
        }
    }

    /** A unit direction {@code lift} radians above the ground, turned {@code yaw} in plan. */
    private static double[] direction(double yaw, double lift) {
        return new double[] {Math.cos(yaw) * Math.cos(lift), Math.sin(yaw) * Math.cos(lift), Math.sin(lift)};
    }

    /** Where the point of a ball in {@code direction} shows from its middle, in its radii: across the screen, and down it. */
    private static double across(double[] direction) {
        return direction[0];
    }

    private static double down(double[] direction) {
        return (direction[1] - BoardProjection.LIFT * direction[2]) / VIEW_LENGTH;
    }

    /** How squarely a direction faces the eye: one straight at it, zero at the rim, below zero turned away. */
    private static double seen(double[] direction) {
        return (direction[1] * BoardProjection.LIFT + direction[2]) / VIEW_LENGTH;
    }
}
