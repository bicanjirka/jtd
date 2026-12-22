package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.SoftLine;
import td.ui.render.AffixPipsDraw;
import td.ui.render.BossDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.EnemyHiddenDraw;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyPulseDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.EnemyShieldBreakDraw;
import td.ui.render.EnemyShieldMouthDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.RuneSignDraw;
import td.ui.render.SilenceMarkDraw;

import java.awt.Graphics2D;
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
            case RankBadgeDraw badge -> this.marks.paintRankBadge(g2, badge);
            case AffixPipsDraw pips -> this.marks.paintAffixPips(g2, pips);
            case EnemyEggDraw egg -> EnemyShieldArt.paint(g2, egg);
            case EnemyShieldMouthDraw mouth -> EnemyShieldArt.paintMouth(g2, mouth.egg());
            case EnemyShieldBreakDraw broken -> EnemyShieldArt.paintBreak(g2, broken);
            case EnemyBurstDraw burst -> EnemyStateArt.paintBurst(g2, burst);
            case EnemyEmissionDraw emission -> EnemyRisingArt.paintEmission(g2, emission);
            case EnemyTintDraw tint -> EnemyStateArt.paintTint(g2, tint);
            case SilenceMarkDraw silence -> EnemySignArt.paintSilenceMark(g2, silence);
            case RuneSignDraw rune -> EnemySignArt.paintRuneSign(g2, rune);
            case EnemyHiddenDraw hidden -> EnemyHiddenArt.paint(g2, hidden);
            case EnemyBeltDraw belt -> EnemySignArt.paintBelt(g2, belt, scale);
            case EnemyRimDraw rim -> EnemyStateArt.paintRim(g2, rim, scale, light);
            case EnemyHoldDraw hold -> EnemyHoldArt.paint(g2, hold, scale, light);
            case BossDraw boss -> BossArt.paint(g2, boss, scale, light);
            case EnemyHeatDraw heat -> EnemyHeatArt.paint(g2, heat, scale, light);
        }
    }

    /** Three spikes leaping off the body where a critical hit landed. */
    public void paintCritSpark(Graphics2D g2, CritSparkDraw spark) {
        HitMomentArt.crit(g2, spark);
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
