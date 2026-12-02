package td.ui.tower;

import td.ui.paint.FieldRule;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZonePatchDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * The still layer of a Mortar's payload grounds, drawn once into its kept patch: each one's field, and what lies on it:
 * burning jelly glowing, a glossy pool of tar, a sheet of rimed frost. Nothing here moves: what moves on a zone stands
 * on it ({@link ZonePieces}).
 */
public final class GroundArt {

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

    static final FieldRule BURNING = FieldRule.of(BURNING_FIELD, 158).withRim(BURNING_EDGE, 128);
    static final FieldRule TAR = FieldRule.of(TAR_FIELD, 225).withRim(TAR_EDGE, 150);
    static final FieldRule FROST = FieldRule.of(FROST_FIELD, 128).withRim(FROST_EDGE, 150);

    private static final int EMBERS = 6;
    private static final int FERNS = 6;

    private GroundArt() {
    }

    /** Burning jelly: a dark ember field glowing faintly from within, a few embers lying in it. */
    static void burning(Graphics2D g2, ZonePatchDraw patch, int unit) {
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
