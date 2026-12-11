package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Hud;
import td.ui.paint.Stamps;
import td.ui.render.CrackDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Paints the cracks in a maze's walls over the ground: a split in the stone, and the light that leaks through it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CrackPainter {

    private static final Color WARM = new Color(0xF2B860);
    private static final Color RED = new Color(0xFF5A3C);
    private static final Color VOID = new Color(0x14110C);
    private static final Color DUST = new Color(0xA8987C);
    private static final int RED_STEPS = 8;
    /** The fan of light is this many beams, so that what passes behind the wall darkens them one by one. */
    private static final int BEAMS = 7;
    private static final float FAN_ALPHA = 0.42f;
    /** In cells, as every length here is: how far the fan falls, and half as wide as it is at its ends. */
    private static final double FAN_REACH = 1.35;
    private static final double FAN_NEAR = 0.1;
    private static final double FAN_FAR = 0.46;
    /** The split's joints: how far along the wall each is, how far off its middle, and how wide the split is there. */
    private static final double[][] SPLIT = {{-0.44, 0.0, 0.0}, {-0.33, 0.028, 0.012}, {-0.25, 0.004, 0.018}, {-0.17, -0.03, 0.026},
            {-0.07, -0.004, 0.05}, {-0.02, 0.03, 0.056}, {0.07, -0.012, 0.044}, {0.15, -0.034, 0.028}, {0.21, 0.012, 0.022},
            {0.33, 0.03, 0.012}, {0.45, -0.01, 0.0}};
    private static final double VOID_WIDE = 1.7;
    private static final double LIGHT_WIDE = 1.25;
    private static final double CORE_WIDE = 0.55;
    private static final double GLOW = 0.36;
    private static final double GLOW_ALPHA = 0.32;
    /** How much of a blow's time what strikes the wall takes to pass behind it. */
    private static final double PASSES = 0.22;
    private static final double DARKEST = 0.9;
    private static final int GRAINS = 9;

    private CrackPainter() {
    }

    private record SplitLook(double heading, int red, int scale) {
    }

    private record ShutLook(double heading, int scale) {
    }

    private record BeamLook(double heading, int beam, int red, int scale) {
    }

    static void paint(Graphics2D g2, CrackDraw crack, int scale) {
        int red = Math.round(Math.clamp(crack.charged(), 0f, 1f) * RED_STEPS);
        Color light = Hud.mix(WARM, RED, (float) red / RED_STEPS);
        Composite composite = g2.getComposite();
        fan(g2, crack, scale, red, light);
        g2.setComposite(composite);
        float shut = shade(crack.blow(), 0.5);
        Glows.paint(g2, crack.x(), crack.y(), GLOW * scale, light, GLOW_ALPHA * crack.light() * (1 - shut));
        Stamps.paint(g2, new SplitLook(heading(crack), red, scale), crack.x(), crack.y(), scale * 0.6,
                g -> split(g, crack, scale, light));
        if (shut > 0f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, shut));
            Stamps.paint(g2, new ShutLook(heading(crack), scale), crack.x(), crack.y(), scale * 0.6, g -> {
                face(g, crack, scale);
                g.setColor(VOID);
                g.fill(splitAsWideAs(LIGHT_WIDE));
            });
            g2.setComposite(composite);
        }
        dust(g2, crack, scale);
    }

    private static void fan(Graphics2D g2, CrackDraw crack, int scale, int red, Color light) {
        for (int i = 0; i < BEAMS; i++) {
            int beam = i;
            float lit = crack.light() * (1f - shade(crack.blow(), (beam + 0.5) / BEAMS));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(lit * FAN_ALPHA * (1 + crack.charged()), 0f, 1f)));
            Stamps.paint(g2, new BeamLook(heading(crack), beam, red, scale), crack.x(), crack.y(), scale * 1.5, g -> {
                face(g, crack, scale);
                beam(g, beam, light);
            });
        }
    }

    /** Turns {@code g} so that it draws in cells, to the right the way the light falls. */
    private static void face(Graphics2D g, CrackDraw crack, int scale) {
        g.rotate(heading(crack));
        g.scale(scale, scale);
    }

    private static double heading(CrackDraw crack) {
        return Math.atan2(crack.towardY(), crack.towardX());
    }

    /** How dark what passes behind the wall makes the light {@code across} of the way over it, 0 to 1. */
    private static float shade(float blow, double across) {
        double passing = blow / PASSES;
        double off = Math.abs(passing * 1.8 - 0.4 - across) / 0.4;
        return passing >= 1 ? 0f : (float) (DARKEST * Easing.inOut(1 - off));
    }

    private static void beam(Graphics2D g, int beam, Color light) {
        double from = 2.0 * beam / BEAMS - 1;
        double to = 2.0 * (beam + 1) / BEAMS - 1;
        double middle = 1 - Math.abs(from + to) / 2;
        int alpha = (int) Math.round(255 * (0.15 + 0.85 * middle));
        g.setPaint(new GradientPaint(0.06f, 0, ColorAlpha.withAlpha(light, alpha), (float) FAN_REACH, 0, ColorAlpha.withAlpha(light, 0)));
        Path2D.Double wedge = new Path2D.Double();
        wedge.moveTo(0.06, from * FAN_NEAR);
        wedge.lineTo(FAN_REACH, from * FAN_FAR);
        wedge.lineTo(FAN_REACH, to * FAN_FAR);
        wedge.lineTo(0.06, to * FAN_NEAR);
        wedge.closePath();
        g.fill(wedge);
    }

    private static void split(Graphics2D g, CrackDraw crack, int scale, Color light) {
        face(g, crack, scale);
        g.setColor(VOID);
        g.fill(splitAsWideAs(VOID_WIDE));
        g.setColor(light);
        g.fill(splitAsWideAs(LIGHT_WIDE));
        g.setColor(Hud.mix(light, Color.WHITE, 0.6f));
        g.fill(splitAsWideAs(CORE_WIDE));
    }

    private static Path2D splitAsWideAs(double wide) {
        Path2D.Double split = new Path2D.Double();
        int last = SPLIT.length - 1;
        for (int k = 0; k <= 2 * last + 1; k++) {
            boolean there = k <= last;
            double[] joint = SPLIT[there ? k : 2 * last + 1 - k];
            double x = joint[1] + (there ? 1 : -1) * joint[2] * wide / 2;
            if (k == 0) {
                split.moveTo(x, joint[0]);
            } else {
                split.lineTo(x, joint[0]);
            }
        }
        split.closePath();
        return split;
    }

    /** What a blow shakes out of the crack, sliding down off it. */
    private static void dust(Graphics2D g2, CrackDraw crack, int scale) {
        for (int i = 0; i < GRAINS; i++) {
            double begins = 0.08 + 0.12 * (1 + GroundPainter.jitter(i, 41));
            double fallen = (crack.blow() - begins) / (1 - begins);
            if (fallen > 0 && fallen < 1) {
                double along = 0.8 * ((i + 0.5) / GRAINS - 0.5);
                double out = 0.1 + (0.2 + 0.16 * GroundPainter.jitter(i, 47)) * Easing.out(fallen);
                double x = crack.x() + (crack.towardX() * out - crack.towardY() * along) * scale;
                double y = crack.y() + (crack.towardY() * out + crack.towardX() * along + 0.1 * fallen) * scale;
                Glows.paint(g2, x, y, scale * (0.05 + 0.06 * fallen), DUST, 0.6 * (1 - fallen));
            }
        }
    }
}
