package td.ui.being;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints a face on the head of a being in gouache: its opening and its eyes, moved round the head as it turns. */
final class GouacheFace {

    private static final Color BROW = new Color(0, 0, 0, 80);
    private static final Color GLINT = new Color(255, 255, 255, 235);
    /** Below this, an eye or a patch is turned too far from the eye to show. */
    private static final double EYE_SEEN = 0.15;
    private static final double PATCH_SEEN = -0.22;
    /** How far round the head a slit runs past each eye, in eye spreads, and in how many steps either side. */
    private static final double SLIT_REACH = 1.35;
    private static final int SLIT_STEPS = 8;

    private GouacheFace() {
    }

    static void paint(Graphics2D g, Face face, Shape head, double cx, double cy, double r, double share, double facing) {
        double[] toward = direction(facing, 0.1);
        Shape clip = g.getClip();
        g.clip(head);
        face.patch().filter(_ -> face.opening() == Face.Opening.SLIT).ifPresent(patch -> slit(g, face, patch, cx, cy, r, facing));
        face.patch().filter(_ -> face.opening() == Face.Opening.ROUND && seen(toward) > PATCH_SEEN).ifPresent(patch -> {
            double px = cx + toward[0] * r * 0.5;
            double py = cy + (toward[1] - BeingPainter.LIFT * toward[2]) * r * 0.5;
            double pr = r * face.patchSize();
            Ellipse2D opening = new Ellipse2D.Double(px - pr, py - pr, pr * 2, pr * 2);
            g.setColor(patch);
            g.fill(opening);
            // The hood's own shadow across the top of its opening.
            Shape inner = g.getClip();
            g.clip(opening);
            g.setColor(BROW);
            g.fill(GouachePainter.outside(new Ellipse2D.Double(px - pr * 0.78, py - pr * 0.7, pr * 2, pr * 2), opening.getBounds2D()));
            g.setClip(inner);
        });
        Face.Eyes eyes = face.eyes();
        for (int side = -1; side <= 1; side += 2) {
            double[] at = direction(facing + side * eyes.spread(), eyes.lift());
            double seen = seen(at);
            if (seen < EYE_SEEN) {
                continue;
            }
            double ex = cx + at[0] * r * 0.96;
            double ey = cy + (at[1] - BeingPainter.LIFT * at[2]) * r * 0.96;
            double wide = eyes.size() * r / share;
            double tall = wide * Math.clamp(0.5 + seen, 0.5, 1.05);
            if (eyes.glowing()) {
                BeingPainter.glow(g, ex, ey, wide * 2.4, eyes.color(), 0.4);
            }
            g.setColor(eyes.color());
            g.fill(new Ellipse2D.Double(ex - wide, ey - tall, wide * 2, tall * 2));
            if (!eyes.glowing()) {
                double glint = wide * 0.4;
                g.setColor(GLINT);
                g.fill(new Ellipse2D.Double(ex - wide * 0.45 - glint / 2, ey - tall * 0.5 - glint / 2, glint * 1.3, glint * 1.3));
            }
        }
        g.setClip(clip);
    }

    /** A helm's slit: a dark band round the head at the height of its eyes, through both, on the side the eye sees. */
    private static void slit(Graphics2D g, Face face, Color patch, double cx, double cy, double r, double facing) {
        Face.Eyes eyes = face.eyes();
        Path2D.Double band = new Path2D.Double();
        for (int k = -SLIT_STEPS; k <= SLIT_STEPS; k++) {
            double[] at = direction(facing + SLIT_REACH * eyes.spread() * k / SLIT_STEPS, eyes.lift());
            if (seen(at) < 0) {
                continue;
            }
            double x = cx + at[0] * r;
            double y = cy + (at[1] - BeingPainter.LIFT * at[2]) * r;
            if (band.getCurrentPoint() == null) {
                band.moveTo(x, y);
            } else {
                band.lineTo(x, y);
            }
        }
        if (band.getCurrentPoint() == null) {
            return;
        }
        g.setColor(patch);
        g.setStroke(new BasicStroke((float) (r * face.patchSize()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(band);
    }

    /** A unit direction {@code lift} radians above the ground, turned {@code yaw} in plan. */
    private static double[] direction(double yaw, double lift) {
        return new double[] {Math.cos(yaw) * Math.cos(lift), Math.sin(yaw) * Math.cos(lift), Math.sin(lift)};
    }

    /** How squarely a direction faces the eye: one straight at it, zero edge-on, below zero turned away. */
    private static double seen(double[] direction) {
        return (direction[1] * BeingPainter.LIFT + direction[2]) / BeingPainter.VIEW_LENGTH;
    }
}
