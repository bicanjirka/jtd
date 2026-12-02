package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.render.ZoneArcDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZonePatchDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * What lies on a zone's ground, drawn once into its kept patch: every field's rule (fainter in its middle, a soft band
 * inside its edge and a hairline on it, one even fill however many discs overlap), and the still layer of a Mortar's
 * payload grounds: burning jelly glowing, a glossy pool of tar, a sheet of rimed frost. Nothing here moves: what moves
 * on a zone stands on it ({@link ZonePieces}).
 */
public final class GroundArt {

    /**
     * A patch is fainter in its middle than at its edge: the fill is this share of the patch's alpha, and the rest lies
     * in a soft band inside the outline, so the patch reads as soft while its thin edge line still says where it ends.
     */
    private static final float CENTRE_SHARE = 0.55f;
    private static final float BAND_CELLS = 0.3f;
    private static final float HAIRLINE_CELLS = 0.025f;
    private static final float HAIRLINE_LEAST = 0.8f;
    private static final int EDGE_ALPHA = 95;

    private static final Color BURNING_FIELD = new Color(0x592d14);
    private static final Color BURNING_EDGE = new Color(0x954c1d);
    private static final Color BURNING_GLOW = new Color(0xf07a2a);
    private static final Color EMBER = new Color(0xff9a3a);
    private static final Color TAR_FIELD = new Color(0x2a2236);
    private static final Color TAR_EDGE = new Color(0x8a76aa);
    private static final Color TAR_SHEEN = new Color(0xa898c0);
    /** Frost lies a value step under the ice standing on it, as a lasting state stays calm. */
    private static final Color FROST_FIELD = new Color(0x7ca4b8);
    private static final Color FROST_EDGE = new Color(0xe6f8ff);
    private static final Color RIME = new Color(0xf0faff);

    private static final int EMBERS = 6;
    private static final int FERNS = 6;

    private GroundArt() {
    }

    /**
     * The field's rule for one patch in {@code color} at {@code alpha}, its hairline in {@code edge} at {@code edgeAlpha},
     * {@code unit} pixels to a cell. The band is stroked inside each arc of the outline, not clipped to the patch, so it
     * stays within its own disc and so within the patch.
     */
    static void ground(Graphics2D g2, ZonePatchDraw patch, int unit, Color color, int alpha, Color edge, int edgeAlpha) {
        Path2D discs = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius();
            discs.append(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2), false);
        }
        // The fill and the band are faint and the hairline lies over their edge, so they are filled without
        // antialiasing: a patch is drawn again whenever one of its discs changes, and the coverage is its dearest part.
        Object antialiasing = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setColor(ColorAlpha.withAlpha(color, Math.round(alpha * CENTRE_SHARE)));
        g2.fill(discs);
        Stroke stroke = g2.getStroke();
        float band = BAND_CELLS * unit;
        for (ZoneArcDraw arc : patch.edge()) {
            band = Math.min(band, arc.radius());
        }
        g2.setStroke(new BasicStroke(band, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(color, Math.round(alpha * (1 - CENTRE_SHARE))));
        g2.draw(outline(patch, band / 2));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
        g2.setStroke(new BasicStroke(Math.max(HAIRLINE_LEAST, HAIRLINE_CELLS * unit), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(edge, edgeAlpha));
        g2.draw(outline(patch, 0f));
        g2.setStroke(stroke);
    }

    /** {@link #ground} in one colour, its hairline at the board's usual strength. */
    static void ground(Graphics2D g2, ZonePatchDraw patch, int unit, Color color, int alpha) {
        ground(g2, patch, unit, color, alpha, color, EDGE_ALPHA);
    }

    /**
     * The patch's outline, {@code inset} pixels inside each arc. An inset arc runs on past each end, still within its own
     * disc, so where two rims meet their bands overlap instead of leaving a notch between them.
     */
    private static Path2D outline(ZonePatchDraw patch, float inset) {
        Path2D edge = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneArcDraw arc : patch.edge()) {
            float r = Math.max(0f, arc.radius() - inset);
            double past = r > 0f ? inset / r : 0;
            double sweep = Math.min(Math.TAU, arc.sweepRadians() + 2 * past);
            double start = arc.startRadians() - (sweep - arc.sweepRadians()) / 2;
            edge.append(new Arc2D.Float(arc.centerX() - r, arc.centerY() - r, r * 2, r * 2, (float) -Math.toDegrees(start),
                    (float) -Math.toDegrees(sweep), Arc2D.OPEN), false);
        }
        return edge;
    }

    /** Burning jelly: a dark ember field glowing faintly from within, a few embers lying in it. */
    static void burning(Graphics2D g2, ZonePatchDraw patch, int unit) {
        ground(g2, patch, unit, BURNING_FIELD, 158, BURNING_EDGE, 128);
        for (ZoneDraw zone : patch.discs()) {
            TowerLifeArt.glow(g2, zone.centerX(), zone.centerY(), zone.radius() * 0.75, BURNING_GLOW, 0.16);
            int seed = seedOf(zone);
            for (int i = 0; i < EMBERS; i++) {
                double[] at = spot(zone, seed, i, EMBERS, 0.85);
                ParticleArt.flat(g2, at[0], at[1], unit * 0.02, EMBER, 0.35 + 0.4 * ParticleArt.hash(seed, i));
            }
        }
    }

    /** A thick, glossy pool: a sheen on its lit side. */
    static void tar(Graphics2D g2, ZonePatchDraw patch, int unit) {
        ground(g2, patch, unit, TAR_FIELD, 225, TAR_EDGE, 150);
        for (ZoneDraw zone : patch.discs()) {
            double r = zone.radius();
            g2.setColor(ParticleArt.faded(TAR_SHEEN, 0.28));
            g2.fill(new Ellipse2D.Double(zone.centerX() - r * 0.55, zone.centerY() - r * 0.5, r * 0.6, r * 0.14));
            g2.setColor(ParticleArt.faded(TAR_SHEEN, 0.2));
            g2.fill(new Ellipse2D.Double(zone.centerX() + r * 0.1, zone.centerY() + r * 0.25, r * 0.3, r * 0.07));
        }
    }

    /** A sheet of frost: fern-like rime grown out from where the shell landed. */
    static void frost(Graphics2D g2, ZonePatchDraw patch, int unit) {
        ground(g2, patch, unit, FROST_FIELD, 128, FROST_EDGE, 150);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(1f, unit * 0.02f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ParticleArt.faded(RIME, 0.18));
        for (ZoneDraw zone : patch.discs()) {
            int seed = seedOf(zone);
            for (int i = 0; i < FERNS; i++) {
                double angle = i * Math.PI * 2 / FERNS + ParticleArt.hash(seed, 700) * Math.PI;
                fern(g2, zone.centerX(), zone.centerY(), angle, zone.radius() * 0.78);
            }
        }
        g2.setStroke(stroke);
    }

    /** Retired: what stands on a zone is a {@code ZoneStandingDraw}, and no frame holds one of these. */
    public static void piece(Graphics2D g2, ZoneGroundPieceDraw piece, int unit) {
        // Nothing builds this draw any more; it stays until the draw itself goes.
    }

    private static int seedOf(ZoneDraw zone) {
        return Math.round(zone.centerX() * 7 + zone.centerY() * 13);
    }

    /** A point of disc {@code zone} spread evenly over it by {@code i} of {@code n}, within {@code reach} of its radius. */
    private static double[] spot(ZoneDraw zone, int seed, int i, int n, double reach) {
        double angle = i * 2.4 + ParticleArt.hash(seed, 300 + i);
        double out = zone.radius() * reach * Math.sqrt((i + 0.5) / n);
        return new double[] {zone.centerX() + Math.cos(angle) * out, zone.centerY() + Math.sin(angle) * out};
    }

    /** A branch of rime: a line out from the centre with pairs of twigs off it. */
    private static void fern(Graphics2D g2, double x, double y, double angle, double length) {
        double ex = x + Math.cos(angle) * length;
        double ey = y + Math.sin(angle) * length;
        g2.draw(new Line2D.Double(x, y, ex, ey));
        for (double at : new double[] {0.4, 0.65, 0.85}) {
            double bx = x + Math.cos(angle) * length * at;
            double by = y + Math.sin(angle) * length * at;
            double twig = length * 0.22 * (1.1 - at);
            for (int side = -1; side <= 1; side += 2) {
                double a = angle + side * Math.PI / 4;
                g2.draw(new Line2D.Double(bx, by, bx + Math.cos(a) * twig, by + Math.sin(a) * twig));
            }
        }
    }
}
