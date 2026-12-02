package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.GlyphShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.SoftLine;
import td.ui.render.AffixPipsDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyPulseDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** Paints the enemies: their bodies and fades, what lies on or over them, and where a hit sparked. */
public final class EnemyPainter {

    /** A preview's badges are sized by their own draws, so no board's cell size reaches them. */
    private static final int PREVIEW_SCALE = 1;

    private final EnemyMarkPainter marks = new EnemyMarkPainter();

    /** Draws enemy bodies and their rank badges and affix pips alone, for the wave preview. */
    public void paintEnemies(Graphics2D g2, List<EnemyDraw> enemies, List<EnemyOverlayDraw> badges) {
        for (EnemyDraw enemy : enemies) {
            this.paintEnemy(g2, enemy, SceneLight.none());
        }
        for (EnemyOverlayDraw badge : badges) {
            this.paintOverlay(g2, badge, PREVIEW_SCALE, SceneLight.none());
        }
    }

    public void paintEnemy(Graphics2D g2, EnemyDraw enemy, SceneLight light) {
        switch (enemy) {
            case EnemyBodyDraw body -> EnemySprites.paint(g2, body, light);
            case EnemyFadeDraw fade -> paintEnemyFade(g2, fade, light);
            case EnemyEmissionDraw emission -> EnemyRisingArt.paintEmission(g2, emission);
        }
    }

    public void paintOverlay(Graphics2D g2, EnemyOverlayDraw overlay, int scale, SceneLight light) {
        switch (overlay) {
            case EnemyRingDraw ring -> paintEnemyRing(g2, ring);
            case EnemyPulseDraw pulse -> EnemyPulsePainter.paint(g2, pulse, scale, light);
            case EnemyIceDraw ice -> EnemyStateArt.paintIce(g2, ice);
            case MissMarkDraw miss -> this.marks.paintMissMark(g2, miss);
            case EnemyBarsDraw bars -> this.marks.paintEnemyBars(g2, bars);
            case EnemyDotsDraw dots -> EnemySignArt.paintEnemyDots(g2, dots);
            case RankBadgeDraw badge -> this.marks.paintRankBadge(g2, badge);
            case AffixPipsDraw pips -> this.marks.paintAffixPips(g2, pips);
            case EnemyEggDraw egg -> EnemyStateArt.paintEgg(g2, egg);
            case EnemyBurstDraw burst -> EnemyStateArt.paintBurst(g2, burst);
            case EnemyEmissionDraw emission -> EnemyRisingArt.paintEmission(g2, emission);
            case EnemyTintDraw tint -> EnemyStateArt.paintTint(g2, tint);
            case TollMarkDraw toll -> EnemySignArt.paintTollMark(g2, toll);
            case SilenceMarkDraw silence -> EnemySignArt.paintSilenceMark(g2, silence);
            case EnemyBeltDraw belt -> EnemySignArt.paintBelt(g2, belt, scale, light);
            case EnemyRimDraw rim -> EnemyStateArt.paintRim(g2, rim, scale, light);
            case EnemyHoldDraw hold -> EnemyHoldArt.paint(g2, hold, scale, light);
            case EnemyHeatDraw heat -> EnemyHeatArt.paint(g2, heat, scale, light);
        }
    }

    /** A fading four-point sparkle where a critical hit landed, distinct from the five-point star, turned its own way. */
    public void paintCritSpark(Graphics2D g2, CritSparkDraw spark) {
        AffineTransform save = g2.getTransform();
        g2.translate(spark.x(), spark.y());
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(spark.look()),
                Math.round((1f - spark.fadeProgress()) * 255f)));
        float sparkScale = spark.scale() * (1f + spark.fadeProgress());
        g2.rotate(spark.rotation());
        g2.fill(GlyphShapes.starShape(4, sparkScale, sparkScale * 0.25f));
        g2.setTransform(save);
    }

    private static void paintEnemyFade(Graphics2D g2, EnemyFadeDraw fade, SceneLight light) {
        BeingSprites.paintDeath(g2, fade.body(), EnemyBeings.of(fade.body().look()), light, fade.fadeProgress());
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
}
