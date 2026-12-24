package td.ui.board;

import td.ui.paint.FlatShapes;
import td.ui.paint.Stamps;
import td.ui.paint.Tones;
import td.ui.render.AimDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;

/** Paints where each shell of an aimed strike lands: on the ground, so no enemy or health bar is lost under it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimLandingArt {

    /** In cells: a landing's ring and dot, a Nuke's against them, and a calling Flare's star, its arm and its waist. */
    private static final float HEART_RING = 0.17f;
    private static final float HEART_DOT = 0.085f;
    private static final float NUKE_HEART = 1.6f;
    private static final float FLARE_ARM = 0.24f;
    private static final float FLARE_WAIST = 0.06f;
    /** How far a dot's colour goes toward the hand's white. */
    private static final float DOT_WHITE = 0.45f;

    private record HeartLook(AimInk ink, AimDraw.Shell shell) {
    }

    private AimLandingArt() {
    }

    /** A landing's middle: a ringed dot for a shell, a larger one for a Nuke, a star for a Flare that calls more. */
    static void paint(Graphics2D g2, AimDraw.Landing landing, AimInk ink) {
        Stamps.paint(g2, new HeartLook(ink, landing.shell()), landing.circle().x(),
                landing.circle().y(), ink.scale() * 2 * FLARE_ARM, g -> drawHeart(g, landing.shell(), ink));
    }

    private static void drawHeart(Graphics2D g2, AimDraw.Shell shell, AimInk ink) {
        int scale = ink.scale();
        Color inner = Tones.toward(ink.hue(), AimInk.WHITE, DOT_WHITE);
        switch (shell) {
            case PLAIN, NUKE -> {
                float size = scale * (shell == AimDraw.Shell.NUKE ? NUKE_HEART : 1f);
                AimSignArt.stroke(g2, AimInk.circle(0, 0, HEART_RING * size), AimInk.WHITE, scale);
                AimSignArt.edged(g2, AimInk.circle(0, 0, HEART_DOT * size), inner, scale);
            }
            case CALLING -> AimSignArt.edged(g2, flare(scale), AimInk.WHITE, scale);
        }
    }

    /** A four-pointed star, a flare's burst, round the origin. */
    private static Shape flare(int scale) {
        double[][] corners = new double[8][];
        for (int i = 0; i < corners.length; i++) {
            double angle = i * Math.PI / 4;
            double out = scale * (i % 2 == 0 ? FLARE_ARM : FLARE_WAIST);
            corners[i] = new double[] {Math.cos(angle) * out, Math.sin(angle) * out};
        }
        return FlatShapes.polygon(corners);
    }
}
