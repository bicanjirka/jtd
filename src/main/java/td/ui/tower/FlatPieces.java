package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.geom.Path2D;
import java.util.List;

/**
 * What a payload's blast shares with the ground it leaves: a flame, a crystal of ice, a bubble in tar, the light on tar;
 * and the flare that burns on its ground. In cells.
 */
final class FlatPieces {

    /** A flame's tones, from its outside in, and how large each is against the whole of it. */
    private static final List<EffectLook> FLAME = List.of(EffectLook.BLAST_FIRE_DEEP, EffectLook.BLAST_FIRE, EffectLook.BLAST_FIRE_HOT);
    private static final double[] FLAME_SHARES = {1, 0.78, 0.42};

    /** Where the light on tar that has settled begins, round from the right. */
    static final double TAR_LIGHT = -Math.PI * 0.95;

    /** A lying flare, in shares of its size: where its case starts and where it burns, the case's half width, its light's reach out and in. */
    private static final double[] FLARE_FOOT = {-0.3, 0.2};
    private static final double[] FLARE_END = {0.2, -0.2};
    private static final double FLARE_CASE = 0.09;
    private static final double FLARE_LIGHT = 0.5;
    private static final double FLARE_HEART = 0.32;
    /** Its light's rays, long and short by turns: how many, how long a short one and a notch between two are, how far they breathe. */
    private static final int RAYS = 8;
    private static final double SHORT_RAY = 0.72;
    private static final double NOTCH = 0.42;
    private static final double RAYS_BREATHE = 0.08;

    private FlatPieces() {
    }

    /** A flame standing at {@code x, y}: {@link BlastShapes#tongues} in three tones. */
    static void flame(BlastPen pen, double x, double y, double wide, double tall, double lean, double lick, double split) {
        for (int tone = 0; tone < FLAME_SHARES.length; tone++) {
            double share = FLAME_SHARES[tone];
            pen.fill(BlastShapes.tongues(x, y, wide * share, tall * share, lean * share, lick, split), FLAME.get(tone), 1);
        }
    }

    /** A crystal of ice {@code high}, {@code half} wide to a side, its foot at {@code x, y}: a lit face, a shaded one, a bright edge. */
    static void crystal(BlastPen pen, double x, double y, double lean, double high, double half) {
        double[] tip = {x + lean * high, y - high};
        double[] flank = {x - half + lean * high * 0.65, y - high * 0.66};
        double[] right = {x + half + lean * high * 0.65, y - high * 0.6};
        double[] footLeft = {x - half * 0.7, y};
        double[] footRight = {x + half * 0.7, y};
        double[] foot = {x + half * 0.1, y + half * 0.4};
        double[] ridge = {x + half * 0.15 + lean * high * 0.6, y - high * 0.52};
        pen.fill(FlatShapes.polygon(footLeft, flank, tip, right, footRight, foot), EffectLook.CRYO_ICE, 1);
        pen.fill(FlatShapes.polygon(foot, ridge, tip, right, footRight), EffectLook.CRYO_SHADE, 1);
        pen.fill(FlatShapes.polygon(flank, tip, ridge), EffectLook.CRYO_BRIGHT, 1);
    }

    static void bubble(BlastPen pen, double x, double y, double r) {
        pen.fill(BlastPen.circle(x, y, r), EffectLook.TAR_LIT, 1);
        pen.fill(BlastPen.circle(x + r * 0.16, y + r * 0.18, r * 0.8), EffectLook.TAR_THICK, 1);
    }

    /**
     * The light on tar {@code out} from its middle to its rim, lying along the rim from angle {@code turned} on: a long streak,
     * a short one after it, and a faint one across from them.
     */
    static void gloss(BlastPen pen, double out, double turned, double strength) {
        double along = out * 0.83;
        pen.fill(BlastShapes.streak(along, turned, 0.9, out * 0.09), EffectLook.TAR_GLOSS, strength);
        pen.fill(BlastShapes.streak(along, turned + 1.02, 0.42, out * 0.05), EffectLook.TAR_GLOSS, strength);
        pen.fill(BlastShapes.streak(along, turned + Math.PI + 0.2, 0.5, out * 0.05), EffectLook.TAR_GLOSS, strength * 0.7);
    }

    /** A flare {@code size} large, its case tipped over in the ground, its light's rays breathing as {@code turn} runs round. */
    static void flare(BlastPen pen, double size, double turn) {
        double footX = FLARE_FOOT[0] * size;
        double footY = FLARE_FOOT[1] * size;
        double endX = FLARE_END[0] * size;
        double endY = FLARE_END[1] * size;
        double wide = FLARE_CASE * size;
        double[] litFoot = {footX - wide, footY - wide};
        double[] litEnd = {endX - wide, endY - wide};
        pen.fill(FlatShapes.polygon(litFoot, litEnd, new double[] {endX + wide, endY + wide},
                new double[] {footX + wide, footY + wide}), EffectLook.FLARE_GOLD_DEEP, 1);
        pen.fill(FlatShapes.polygon(litFoot, litEnd, new double[] {endX, endY}, new double[] {footX, footY}),
                EffectLook.FLARE_CASE, 1);
        double breath = RAYS_BREATHE * Math.sin(turn);
        pen.fill(rays(endX, endY, FLARE_LIGHT * size, breath), EffectLook.FLARE_GOLD, 1);
        pen.fill(rays(endX, endY, FLARE_HEART * size, -breath), EffectLook.FLARE, 1);
    }

    /** A burst of rays round {@code x, y}, the long ones {@code out} long, {@code breath} of it longer and the short ones shorter. */
    private static Path2D.Double rays(double x, double y, double out, double breath) {
        double[][] corners = new double[RAYS * 2][];
        for (int i = 0; i < RAYS; i++) {
            double ray = i % 2 == 0 ? 1 + breath : SHORT_RAY - breath;
            corners[2 * i] = cornerAt(x, y, out * ray, i + 0.5);
            corners[2 * i + 1] = cornerAt(x, y, out * NOTCH, i + 1);
        }
        return FlatShapes.polygon(corners);
    }

    private static double[] cornerAt(double x, double y, double out, double ray) {
        double angle = Math.TAU * ray / RAYS;
        return new double[] {x + Math.cos(angle) * out, y + Math.sin(angle) * out};
    }
}
