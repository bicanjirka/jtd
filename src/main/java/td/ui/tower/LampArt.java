package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Stamps;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints a work's lamps: a soft glow kept as a stamp at the board's own pixels, whose strength comes in a few steps,
 * so a lamp breathing or guttering costs a placed stamp, never a fill.
 */
final class LampArt {

    /** The widest any lamp's glow reaches, in cells, on an act's beat; an idle one reaches half as far. */
    static final double MOST_REACH = 0.6;
    /** How many strengths a glow comes in, dark included. */
    static final int STRENGTH_STEPS = 8;
    /** A glow's reach is kept in this many steps to a cell. */
    private static final double REACH_STEPS_PER_CELL = 32;

    private LampArt() {
    }

    /** One kept glow: its colour, how far it reaches in steps, its strength step and the board's scale. */
    private record GlowLook(int rgb, int reachSteps, int strength, int scale) {
    }

    /**
     * A glow in {@code colour} round {@code x, y} in board pixels, {@code reachCells} of a cell of {@code scale} pixels
     * wide, {@code strength} 0..1 of its colour's own alpha.
     */
    static void glow(Graphics2D g2, Color colour, float x, float y, double reachCells, int scale, double strength) {
        int step = (int) Math.round(Math.clamp(strength, 0, 1) * colour.getAlpha() / 255.0 * (STRENGTH_STEPS - 1));
        int reachSteps = (int) Math.round(Math.min(reachCells, MOST_REACH) * REACH_STEPS_PER_CELL);
        if (step <= 0 || reachSteps <= 0) {
            return;
        }
        double reach = reachSteps / REACH_STEPS_PER_CELL * scale;
        float share = step / (float) (STRENGTH_STEPS - 1);
        Stamps.paint(g2, new GlowLook(colour.getRGB() & 0xffffff, reachSteps, step, scale), x, y, reach,
                g -> paintGlow(g, colour, reach, share));
    }

    /** One kept rim: its colour, how far it reaches in steps, its strength step and the board's scale. */
    private record RimLook(int rgb, int reachSteps, int strength, int scale) {
    }

    /**
     * A soft ring in {@code colour} round {@code x, y} in board pixels, {@code reachCells} of a cell out at its edge,
     * {@code strength} 0..1 of its colour's own alpha: a light standing on a lamp from outside.
     */
    static void rim(Graphics2D g2, Color colour, float x, float y, double reachCells, int scale, double strength) {
        int step = (int) Math.round(Math.clamp(strength, 0, 1) * colour.getAlpha() / 255.0 * (STRENGTH_STEPS - 1));
        int reachSteps = (int) Math.round(Math.min(reachCells, MOST_REACH) * REACH_STEPS_PER_CELL);
        if (step <= 0 || reachSteps <= 0) {
            return;
        }
        double reach = reachSteps / REACH_STEPS_PER_CELL * scale;
        float share = step / (float) (STRENGTH_STEPS - 1);
        Stamps.paint(g2, new RimLook(colour.getRGB() & 0xffffff, reachSteps, step, scale), x, y, reach,
                g -> paintRim(g, colour, reach, share));
    }

    /** One kept star: its colour, how far it reaches in steps, its strength step and the board's scale. */
    private record StarLook(int rgb, int reachSteps, int strength, int scale) {
    }

    /**
     * A four-point star in {@code colour} round {@code x, y} in board pixels, its points {@code reachCells} of a cell
     * out, over a small glow, {@code strength} 0..1 of its colour's own alpha: a glint that stays.
     */
    static void star(Graphics2D g2, Color colour, float x, float y, double reachCells, int scale, double strength) {
        int step = (int) Math.round(Math.clamp(strength, 0, 1) * colour.getAlpha() / 255.0 * (STRENGTH_STEPS - 1));
        int reachSteps = (int) Math.round(Math.min(reachCells, MOST_REACH) * REACH_STEPS_PER_CELL);
        if (step <= 0 || reachSteps <= 0) {
            return;
        }
        double reach = reachSteps / REACH_STEPS_PER_CELL * scale;
        float share = step / (float) (STRENGTH_STEPS - 1);
        Stamps.paint(g2, new StarLook(colour.getRGB() & 0xffffff, reachSteps, step, scale), x, y, reach,
                g -> paintStar(g, colour, reach, share));
    }

    private static void paintStar(Graphics2D g, Color colour, double reach, float share) {
        paintGlow(g, colour, reach * 0.7, share);
        double waist = reach * 0.2;
        Path2D.Double star = new Path2D.Double();
        star.moveTo(0, -reach);
        star.lineTo(waist, -waist);
        star.lineTo(reach, 0);
        star.lineTo(waist, waist);
        star.lineTo(0, reach);
        star.lineTo(-waist, waist);
        star.lineTo(-reach, 0);
        star.lineTo(-waist, -waist);
        star.closePath();
        g.setColor(faded(BeingPainter.mix(colour, Color.WHITE, 0.25), share));
        g.fill(star);
    }

    private static void paintRim(Graphics2D g, Color colour, double reach, float share) {
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) reach, new float[] {0f, 0.45f, 0.7f, 1f},
                new Color[] {faded(colour, 0f), faded(colour, share * 0.25f), faded(colour, share), faded(colour, 0f)}));
        g.fill(new Ellipse2D.Double(-reach, -reach, reach * 2, reach * 2));
    }

    private static void paintGlow(Graphics2D g, Color colour, double reach, float share) {
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) reach, new float[] {0f, 0.35f, 1f},
                new Color[] {faded(colour, share), faded(colour, share * 0.45f), faded(colour, 0f)}));
        g.fill(new Ellipse2D.Double(-reach, -reach, reach * 2, reach * 2));
    }

    private static Color faded(Color colour, float share) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), Math.round(255 * share));
    }
}
