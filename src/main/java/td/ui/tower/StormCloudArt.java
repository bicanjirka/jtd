package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Stamps;
import td.ui.render.StormCloudDraw;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * A piece of the Stormcaller's storm, cut flat: a few round heads over a level base, lit along their upper left, dark
 * beneath where its lightning leaves. A Storm Cloud hangs as one; a Thunderstrike, rarer, falls from a larger one.
 */
final class StormCloudArt {

    /** Where the base lies under the cloud's middle, in its sizes: bolts leave from there. */
    static final double BASE = StormCloudDraw.BASE_SHARE;
    private static final Color BODY = new Color(0x4b5476);
    private static final Color LIT = new Color(0x8f9cc8);
    private static final Color UNDER = new Color(0x262a3e);
    /** What a strike lights under the cloud. */
    private static final Color STRUCK = new Color(0x8496ff);
    private static final Color STRUCK_BODY = new Color(0x4a5584);
    /** How many cuts it has, each with its own heads: three to five, the middle ones larger, lumps on the largest. */
    private static final int VARIANTS = 8;
    private static final int FEWEST_HEADS = 3;
    private static final int MORE_HEADS = 3;
    /** As it goes it breaks up: its heads drift apart and shrink, its base gone first. Kept in this many steps. */
    private static final int GONE_STEPS = 4;
    private static final double DRIFTS = 0.35;
    private static final double SHRINKS = 0.5;
    /** How far the lit edge reaches in from the upper left, in its sizes. */
    private static final double LIT_X = 0.05;
    private static final double LIT_Y = 0.07;
    /** From how far under its middle the cloud is dark. */
    private static final double UNDER_FROM = 0.05;
    /** A cloud is kept in steps of this many pixels across, and lit in this many steps. */
    private static final double SIZE_STEP = 2;
    private static final int LIT_STEPS = 6;

    private record CloudLook(int variant, int across, int lit, int gone) {
    }

    private StormCloudArt() {
    }

    /**
     * The cloud with its middle at {@code x, y}, {@code size} pixels from its middle to its widest head's edge, lit
     * beneath by a strike as far as {@code lit}, {@code alpha} opaque, broken up as far as {@code gone}; {@code seed}
     * picks which of its cuts.
     */
    static void paint(Graphics2D g2, double x, double y, double size, double lit, double alpha, double gone, int seed) {
        if (alpha <= 0.01 || size <= 0) {
            return;
        }
        int across = (int) Math.max(1, Math.round(size / SIZE_STEP));
        double kept = across * SIZE_STEP;
        CloudLook look = new CloudLook(Math.floorMod(seed, VARIANTS), across,
                (int) Math.round(Math.clamp(lit, 0, 1) * LIT_STEPS), (int) Math.round(Math.clamp(gone, 0, 1) * GONE_STEPS));
        Composite composite = g2.getComposite();
        if (alpha < 1) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        }
        double reach = kept * 0.62 * (1 + DRIFTS);
        Stamps.paint(g2, look, (float) x, (float) y, -reach, -kept * 0.75, reach, kept * (BASE + 0.02),
                g -> cut(g, look, kept));
        g2.setComposite(composite);
    }

    private static void cut(Graphics2D g, CloudLook look, double size) {
        double gone = look.gone() / (double) GONE_STEPS;
        Area body = new Area();
        if (gone < 1) {
            double deep = 0.19 * (1 - gone);
            body.add(new Area(new RoundRectangle2D.Double(-0.56 * (1 - gone * SHRINKS), BASE - deep, 1.12 * (1 - gone * SHRINKS),
                    deep, 0.2, 0.2)));
        }
        int variant = look.variant();
        int heads = FEWEST_HEADS + (int) (ParticleArt.hash(variant * 11 + 1, 0) * MORE_HEADS);
        for (int i = 0; i < heads; i++) {
            double across = heads == 1 ? 0 : -0.42 + 0.84 * i / (heads - 1);
            double x = across + (ParticleArt.hash(variant * 11 + 2, i) - 0.5) * 0.08;
            double r = (0.16 + 0.13 * (1 - Math.abs(across) / 0.42) + (ParticleArt.hash(variant * 11 + 3, i) - 0.5) * 0.07)
                    * (1 - gone * SHRINKS);
            double y = -r * 0.8 + (ParticleArt.hash(variant * 11 + 4, i) - 0.5) * 0.06 - gone * 0.05;
            x *= 1 + gone * DRIFTS;
            body.add(new Area(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2)));
            if (r > 0.25 * (1 - gone * SHRINKS)) {
                double lump = r * 0.38;
                double side = ParticleArt.hash(variant * 11 + 5, i) < 0.5 ? -1 : 1;
                body.add(new Area(new Ellipse2D.Double(x + side * r * 0.35 - lump, y - r * 0.78 - lump, lump * 2, lump * 2)));
            }
        }
        body.intersect(new Area(new Rectangle2D.Double(-1, -1, 2, 1 + BASE)));
        body.transform(AffineTransform.getScaleInstance(size, size));
        double struck = look.lit() / (double) LIT_STEPS;
        g.setColor(BeingPainter.mix(BODY, STRUCK_BODY, struck));
        g.fill(body);
        Area edge = new Area(body);
        edge.subtract(body.createTransformedArea(AffineTransform.getTranslateInstance(LIT_X * size, LIT_Y * size)));
        g.setColor(LIT);
        g.fill(edge);
        Area under = new Area(body);
        under.intersect(new Area(new Rectangle2D.Double(-size, UNDER_FROM * size, size * 2, size)));
        g.setColor(BeingPainter.mix(UNDER, STRUCK, struck));
        g.fill(under);
    }
}
