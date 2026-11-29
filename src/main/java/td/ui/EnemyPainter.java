package td.ui;

import td.ui.paint.ColorAlpha;
import td.ui.paint.GlyphShapes;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.SoftLine;
import td.ui.render.AffixPipsDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectPulseDraw;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.HexRuneDraw;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** Paints the enemies: their bodies and fades, what lies on or over them, and where a hit sparked or missed. */
final class EnemyPainter {

    private static final int EFFECT_PULSE_ALPHA = 130;
    private static final float EFFECT_PULSE_STROKE_WIDTH = 0.9f;
    private static final Font MISS_MARK_FONT = Hud.LABEL_FONT.deriveFont(10f);
    private static final String MISS_TEXT = "miss";
    private static final float MISS_MARK_RISE = 10f;
    private static final float MISS_MARK_GAP = 3f;

    private final EnemyMarkPainter marks = new EnemyMarkPainter();

    /** Draws enemy bodies and their rank badges and affix pips alone, for the wave preview. */
    void paintEnemies(Graphics2D g2, List<EnemyDraw> enemies, List<EnemyOverlayDraw> badges) {
        for (EnemyDraw enemy : enemies) {
            this.paintEnemy(g2, enemy, SceneLight.none());
        }
        for (EnemyOverlayDraw badge : badges) {
            this.paintOverlay(g2, badge);
        }
    }

    void paintEnemy(Graphics2D g2, EnemyDraw enemy, SceneLight light) {
        switch (enemy) {
            case EnemyBodyDraw body -> EnemySprites.paint(g2, body, light);
            case EnemyFadeDraw fade -> paintEnemyFade(g2, fade);
            case EnemyEmissionDraw emission -> EnemyEffects.paintEmission(g2, emission);
        }
    }

    void paintOverlay(Graphics2D g2, EnemyOverlayDraw overlay) {
        switch (overlay) {
            case EnemyRingDraw ring -> paintEnemyRing(g2, ring);
            case EffectPulseDraw pulse -> paintEffectPulse(g2, pulse);
            case EnemyIceDraw ice -> EnemyEffects.paintIce(g2, ice);
            case HexRuneDraw rune -> SpellArt.rune(g2, rune);
            case MissMarkDraw miss -> paintMissMark(g2, miss);
            case EnemyBarsDraw bars -> this.marks.paintEnemyBars(g2, bars);
            case EnemyDotsDraw dots -> this.marks.paintEnemyDots(g2, dots);
            case RankBadgeDraw badge -> this.marks.paintRankBadge(g2, badge);
            case AffixPipsDraw pips -> this.marks.paintAffixPips(g2, pips);
            case EnemyEggDraw egg -> EnemyEffects.paintEgg(g2, egg);
            case EnemyBurstDraw burst -> EnemyEffects.paintBurst(g2, burst);
            case EnemyEmissionDraw emission -> EnemyEffects.paintEmission(g2, emission);
            case EnemyTintDraw tint -> EnemyEffects.paintTint(g2, tint);
            case TollMarkDraw toll -> this.marks.paintTollMark(g2, toll);
            case SilenceMarkDraw silence -> this.marks.paintSilenceMark(g2, silence);
        }
    }

    /** A fading four-point sparkle where a critical hit landed, distinct from the five-point star, turned its own way. */
    void paintCritSpark(Graphics2D g2, CritSparkDraw spark) {
        AffineTransform save = g2.getTransform();
        g2.translate(spark.x(), spark.y());
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(spark.look()),
                Math.round((1f - spark.fadeProgress()) * 255f)));
        float sparkScale = spark.scale() * (1f + spark.fadeProgress());
        g2.rotate(spark.rotation());
        g2.fill(GlyphShapes.starShape(4, sparkScale, sparkScale * 0.25f));
        g2.setTransform(save);
    }

    private static void paintEnemyFade(Graphics2D g2, EnemyFadeDraw fade) {
        EnemyLooks.Row row = EnemyLooks.of(fade.look());
        AffineTransform save = g2.getTransform();
        g2.translate(fade.x(), fade.y());
        g2.rotate(fade.facingRadians());
        g2.setColor(ColorAlpha.withAlpha(row.color(), Math.round((1f - fade.fadeProgress()) * 255f)));
        for (Shape outline : row.fade().at(fade.scale(), fade.scale() + fade.growth())) {
            g2.draw(outline);
        }
        g2.setTransform(save);
    }

    /** A grey "miss" beside the enemy that dodged, rising a little as it fades. */
    private static void paintMissMark(Graphics2D g2, MissMarkDraw miss) {
        g2.setFont(MISS_MARK_FONT);
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(MarkerLook.MISS),
                Math.round((1f - miss.fadeProgress()) * 255f)));
        float baseline = miss.y() + g2.getFontMetrics().getAscent() / 2f - MISS_MARK_RISE * miss.fadeProgress();
        g2.drawString(MISS_TEXT, miss.x() + MISS_MARK_GAP, baseline);
    }

    /** A thin ring around an enemy: its selection or an aura's reach. */
    private static void paintEnemyRing(Graphics2D g2, EnemyRingDraw ring) {
        if (ring.radius() <= 0) {
            return;
        }
        SoftLine.paint(g2, new Ellipse2D.Float(ring.centerX() - ring.radius(), ring.centerY() - ring.radius(),
                ring.radius() * 2, ring.radius() * 2),
                ColorAlpha.withAlpha(MarkerLooks.color(ring.look()), Math.round(ring.alpha() * 255)));
    }

    /** A ring growing from nothing as it fades, for a cast or a spawn; quiet, since many can fire at once. */
    private static void paintEffectPulse(Graphics2D g2, EffectPulseDraw pulse) {
        float radius = pulse.radius() * pulse.progress();
        if (radius <= 0) {
            return;
        }
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(pulse.look()),
                Math.round((1f - pulse.progress()) * EFFECT_PULSE_ALPHA)));
        g2.setStroke(new BasicStroke(EFFECT_PULSE_STROKE_WIDTH));
        g2.draw(new Ellipse2D.Float(pulse.centerX() - radius, pulse.centerY() - radius, radius * 2, radius * 2));
        g2.setStroke(defaultStroke);
    }
}
