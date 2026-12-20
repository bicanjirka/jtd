package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.FieldRule;
import td.ui.render.EffectLook;
import td.ui.render.ZoneDraw;
import td.ui.render.ZonePatchDraw;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The still layer of the grounds a Mortar's shells leave, drawn once into its kept patch: each one's field, and what
 * lies on it: a dark field of embers under the flames, a glossy pool of tar, a pale sheet of frost, a flare's dim light. Nothing here moves: what
 * moves on a zone stands on it ({@link ZonePieces}).
 */
public final class GroundArt {

    private static final Color BURNING_FIELD = new Color(0x592d14);
    private static final Color BURNING_EDGE = new Color(0x954c1d);
    private static final Color TAR_EDGE = new Color(0x8a76aa);
    private static final double TAR_GLOSS = 0.55;
    /** Frost lies a value step under the ice standing on it, as a lasting state stays calm. */
    private static final Color FROST_FIELD = new Color(0x5a98b8);
    private static final Color FROST_EDGE = new Color(0xe6f8ff);
    private static final Color FLARE_FIELD = new Color(0xcdbf94);
    private static final Color FLARE_EDGE = new Color(0xffe9a8);

    static final FieldRule BURNING = FieldRule.of(BURNING_FIELD, 158).withRim(BURNING_EDGE, 128);
    static final FieldRule TAR = FieldRule.of(EffectLooks.color(EffectLook.TAR_FIELD), 225).withRim(TAR_EDGE, 200);
    static final FieldRule FROST = FieldRule.of(FROST_FIELD, 128).withRim(FROST_EDGE, 150);

    static final FieldRule FLARE = FieldRule.of(FLARE_FIELD, 84).withRim(FLARE_EDGE, 130);

    private GroundArt() {
    }

    /** A thick, glossy pool: streaks of light along its lit side, as they lie on a tar shell's splash. */
    static void tar(Graphics2D g2, ZonePatchDraw patch, int unit) {
        for (ZoneDraw zone : patch.discs()) {
            BlastPen.round(g2, zone.centerX(), zone.centerY(), unit,
                    pen -> FlatPieces.gloss(pen, zone.radius() / unit, FlatPieces.TAR_LIGHT, TAR_GLOSS));
        }
    }
}
