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
    private static final Color LIT = new Color(0x7a88b4);
    private static final Color UNDER = new Color(0x262a3e);
    /** What a strike lights under the cloud. */
    private static final Color STRUCK = new Color(0x8496ff);
    private static final Color STRUCK_BODY = new Color(0x4a5584);
    /** Its heads, each x, y and radius in its sizes; how far each may differ between clouds. */
    private static final double[][] HEADS = {{-0.4, -0.01, 0.2}, {-0.14, -0.17, 0.29}, {0.17, -0.13, 0.26}, {0.41, -0.01, 0.18}};
    private static final double HEADS_DIFFER = 0.035;
    private static final int VARIANTS = 3;
    /** How far the lit edge reaches in from the upper left, in its sizes. */
    private static final double LIT_X = 0.05;
    private static final double LIT_Y = 0.07;
    /** From how far under its middle the cloud is dark. */
    private static final double UNDER_FROM = 0.05;
    /** A cloud is kept in steps of this many pixels across, and lit in this many steps. */
    private static final double SIZE_STEP = 2;
    private static final int LIT_STEPS = 6;

    private record CloudLook(int variant, int across, int lit) {
    }

    private StormCloudArt() {
    }

    /**
     * The cloud with its middle at {@code x, y}, {@code size} pixels from its middle to its widest head's edge, lit
     * beneath by a strike as far as {@code lit}, {@code alpha} opaque; {@code seed} picks which of its cuts.
     */
    static void paint(Graphics2D g2, double x, double y, double size, double lit, double alpha, int seed) {
        if (alpha <= 0.01 || size <= 0) {
            return;
        }
        int across = (int) Math.max(1, Math.round(size / SIZE_STEP));
        double kept = across * SIZE_STEP;
        CloudLook look = new CloudLook(Math.floorMod(seed, VARIANTS), across,
                (int) Math.round(Math.clamp(lit, 0, 1) * LIT_STEPS));
        Composite composite = g2.getComposite();
        if (alpha < 1) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        }
        double reach = kept * 0.62;
        Stamps.paint(g2, look, (float) x, (float) y, -reach, -kept * 0.52, reach, kept * (BASE + 0.02),
                g -> cut(g, look, kept));
        g2.setComposite(composite);
    }

    private static void cut(Graphics2D g, CloudLook look, double size) {
        Area body = new Area(new RoundRectangle2D.Double(-0.56, -0.06, 1.12, 0.19, 0.2, 0.2));
        for (int i = 0; i < HEADS.length; i++) {
            double[] head = HEADS[i];
            double dy = (ParticleArt.hash(look.variant() * 7 + 3, i) - 0.5) * 2 * HEADS_DIFFER;
            double dr = (ParticleArt.hash(look.variant() * 7 + 5, i) - 0.5) * 2 * HEADS_DIFFER;
            double r = head[2] + dr;
            body.add(new Area(new Ellipse2D.Double(head[0] - r, head[1] + dy - r, r * 2, r * 2)));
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
