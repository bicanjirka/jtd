package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.Halo;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.render.MarkerLook;
import td.ui.render.TowerGlowDraw;
import td.ui.render.TowerSpriteDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/**
 * Paints a jammed or blinded tower's glow: a soft light of the enemies' disruption colour hugging its outline, as a hex
 * shows on an enemy, wider and more solid the harder it is jammed, breathing slowly; a jammed one also throws one small
 * pale spark near its top, struck afresh in another place every so often.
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
    private static final double LIFT = TowerAnchors.LIFT;
    private static final Color SPARK = BeingPainter.mix(MarkerLooks.color(MarkerLook.DISRUPTION), Color.WHITE, 0.65);
    /** How many sparks strike a second. */
    private static final double SPARK_PACE = 0.9;
    /** A spark's length and width in cells; it is never thinner than this many device pixels. */
    private static final float SPARK_LENGTH = 0.07f;
    private static final float SPARK_WIDTH = 0.008f;
    private static final float SPARK_LEAST_PIXELS = 0.8f;
    private static final float SPARK_ALPHA = 0.7f;
    /** How far either side of the middle a spark may strike, in cells, and how far under the top. */
    private static final float SPARK_WANDER = 0.25f;
    private static final float SPARK_UNDER_TOP = 0.1f;
    /** Steps each spark's place along by a share no other repeats soon. */
    private static final double SPARK_STEP = 0.618;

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
        if (!glow.blinded()) {
            spark(g2, glow.sprite(), scale);
        }
    }

    /** A tick of lightning near the top of {@code tower}, fading before the next strikes elsewhere. */
    private static void spark(Graphics2D g2, TowerSpriteDraw tower, int scale) {
        double strikes = tower.lifeSeconds() * SPARK_PACE;
        double flick = strikes - Math.floor(strikes);
        double place = Math.floor(strikes) * SPARK_STEP % 1.0;
        double top = TowerWorks.designOf(tower.look())
                .map(design -> TowerWorks.anchorsOf(design, tower.look(), tower.tier(), tower.pose()).top())
                .orElseGet(() -> WorkFooting.top(tower.tier()));
        float x = (float) (tower.centerX() + (place * 2 - 1) * SPARK_WANDER * scale);
        float y = (float) (tower.centerY() - LIFT * (top - SPARK_UNDER_TOP) * scale);
        float length = SPARK_LENGTH * scale;
        Path2D.Float tick = new Path2D.Float();
        tick.moveTo(x, y);
        tick.lineTo(x + length * 0.4f, y + length * 0.05f);
        tick.lineTo(x + length * 0.55f, y + length * 0.35f);
        tick.lineTo(x + length, y + length * 0.5f);
        double device = Math.max(1e-6, g2.getTransform().getScaleX());
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(SPARK_LEAST_PIXELS / device, SPARK_WIDTH * scale),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(SPARK.getRed(), SPARK.getGreen(), SPARK.getBlue(),
                Math.round(255 * SPARK_ALPHA * (float) (1 - flick))));
        g2.draw(tick);
        g2.setStroke(stroke);
    }

    /** The glow round the middle of a tower that has no outline of its own to hug, as wide as its footing. */
    private static void paintRound(Graphics2D g2, TowerSpriteDraw tower, JamGlow jam, float alpha, int scale) {
        Glows.paint(g2, tower.centerX(), tower.centerY(), scale * (FOOTING_REACH + jam.coat().reach()),
                new Color(jam.coat().rgb()), alpha);
    }
}
