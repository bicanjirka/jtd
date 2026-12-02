package td.ui.tower;

import td.ui.being.Halo;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.render.MarkerLook;
import td.ui.render.TowerGlowDraw;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Paints a jammed or blinded tower's glow: a soft light of the enemies' disruption colour hugging its outline, as a hex
 * shows on an enemy, wider and more solid the harder it is jammed, breathing slowly.
 */
final class TowerGlowArt {

    /** How far the glow reaches past the outline, in cells, at no jam and how much further at the hardest. */
    private static final float REACH_LEAST = 0.2f;
    private static final float REACH_GROWTH = 0.18f;
    private static final float ALPHA_LEAST = 0.25f;
    private static final float ALPHA_GROWTH = 0.55f;
    private static final float BREATH = 0.15f;
    private static final double BREATH_PACE = 2.1;
    /** A glow with no outline starts this far from the middle, in cells: about a footing. */
    private static final float FOOTING_REACH = 0.35f;

    /** The glow of a jam {@code strength} hard (0 to 1): its coat, kept per reach step, and how strong it shows. */
    record JamGlow(Halo coat, float alpha) {

        static JamGlow of(float strength) {
            float s = Math.clamp(strength, 0f, 1f);
            return new JamGlow(Halo.of(MarkerLooks.color(MarkerLook.DISRUPTION), REACH_LEAST + REACH_GROWTH * s),
                    ALPHA_LEAST + ALPHA_GROWTH * s);
        }
    }

    private TowerGlowArt() {
    }

    static void paint(Graphics2D g2, TowerGlowDraw glow, int scale, SceneLight light) {
        JamGlow jam = JamGlow.of(glow.strength());
        float breath = (float) (1 - BREATH + BREATH * Math.sin(glow.sprite().lifeSeconds() * BREATH_PACE));
        if (!TowerSprites.paintGlow(g2, glow.sprite(), jam.coat().rgb(), jam.coat().reachSteps(), jam.alpha() * breath,
                scale)) {
            paintRound(g2, glow.sprite(), jam, jam.alpha() * breath, scale);
        }
    }

    /** The glow round the middle of a tower that has no outline of its own to hug, as wide as its footing. */
    private static void paintRound(Graphics2D g2, TowerSpriteDraw tower, JamGlow jam, float alpha, int scale) {
        Glows.paint(g2, tower.centerX(), tower.centerY(), scale * (FOOTING_REACH + jam.coat().reach()),
                new Color(jam.coat().rgb()), alpha);
    }
}
