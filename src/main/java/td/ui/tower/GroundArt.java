package td.ui.tower;

import td.ui.paint.FieldRule;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZonePatchDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/**
 * The still layer of a Mortar's payload grounds, drawn once into its kept patch: each one's field, and what lies on it:
 * a dark field of embers under the flames, a glossy pool of tar, a pale sheet of frost. Nothing here moves: what
 * moves on a zone stands on it ({@link ZonePieces}).
 */
public final class GroundArt {

    private static final Color BURNING_FIELD = new Color(0x592d14);
    private static final Color BURNING_EDGE = new Color(0x954c1d);
    private static final Color TAR_FIELD = new Color(0x2a2236);
    private static final Color TAR_EDGE = new Color(0x8a76aa);
    private static final Color TAR_SHEEN = new Color(0xa898c0);
    /** Frost lies a value step under the ice standing on it, as a lasting state stays calm. */
    private static final Color FROST_FIELD = new Color(0x7ca4b8);
    private static final Color FROST_EDGE = new Color(0xe6f8ff);

    static final FieldRule BURNING = FieldRule.of(BURNING_FIELD, 158).withRim(BURNING_EDGE, 128);
    static final FieldRule TAR = FieldRule.of(TAR_FIELD, 225).withRim(TAR_EDGE, 150);
    static final FieldRule FROST = FieldRule.of(FROST_FIELD, 128).withRim(FROST_EDGE, 150);

    private GroundArt() {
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

    /** Retired: what stands on a zone is a {@code ZoneStandingDraw}, and no frame holds one of these. */
    public static void piece(Graphics2D g2, ZoneGroundPieceDraw piece, int unit) {
        // Nothing builds this draw any more; it stays until the draw itself goes.
    }
}
