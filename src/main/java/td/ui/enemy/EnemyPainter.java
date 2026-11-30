package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.GlyphShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.SoftLine;
import td.ui.render.AffixPipsDraw;
import td.ui.render.CastReleaseDraw;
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
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.List;
import java.util.Optional;

/** Paints the enemies: their bodies and fades, what lies on or over them, and where a hit sparked. */
public final class EnemyPainter {

    private final EnemyMarkPainter marks = new EnemyMarkPainter();
    private final HexRunePainter hexRunes;

    public EnemyPainter(HexRunePainter hexRunes) {
        this.hexRunes = hexRunes;
    }

    /** Draws enemy bodies and their rank badges and affix pips alone, for the wave preview. */
    public void paintEnemies(Graphics2D g2, List<EnemyDraw> enemies, List<EnemyOverlayDraw> badges) {
        for (EnemyDraw enemy : enemies) {
            this.paintEnemy(g2, enemy, SceneLight.none());
        }
        for (EnemyOverlayDraw badge : badges) {
            this.paintOverlay(g2, badge);
        }
    }

    public void paintEnemy(Graphics2D g2, EnemyDraw enemy, SceneLight light) {
        switch (enemy) {
            case EnemyBodyDraw body -> EnemySprites.paint(g2, body, light);
            case EnemyFadeDraw fade -> paintEnemyFade(g2, fade, light);
            case EnemyEmissionDraw emission -> EnemyEffects.paintEmission(g2, emission);
        }
    }

    public void paintOverlay(Graphics2D g2, EnemyOverlayDraw overlay) {
        switch (overlay) {
            case EnemyRingDraw ring -> paintEnemyRing(g2, ring);
            case EffectPulseDraw pulse -> EnemyPulsePainter.paint(g2, pulse);
            case EnemyIceDraw ice -> EnemyEffects.paintIce(g2, ice);
            case HexRuneDraw rune -> this.hexRunes.paint(g2, rune);
            case MissMarkDraw miss -> this.marks.paintMissMark(g2, miss);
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
            case CastReleaseDraw release -> EnemyPulsePainter.paint(g2, release);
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

    /** A being dies as its design says; a body of one outline bursts into outlines that grow as they fade. */
    private static void paintEnemyFade(Graphics2D g2, EnemyFadeDraw fade, SceneLight light) {
        EnemyBodyDraw body = fade.body();
        Optional<BeingDesign> being = EnemyBeings.of(body.look());
        if (being.isPresent()) {
            BeingSprites.paintDeath(g2, body, being.get(), light, fade.fadeProgress());
            return;
        }
        EnemyLooks.Row row = EnemyLooks.of(body.look());
        AffineTransform save = g2.getTransform();
        g2.translate(body.x(), body.y());
        g2.rotate(body.facingRadians());
        g2.setColor(ColorAlpha.withAlpha(row.color(), Math.round((1f - fade.fadeProgress()) * 255f)));
        for (Shape outline : row.fade().at(body.scale(), body.scale() + fade.growth())) {
            g2.draw(outline);
        }
        g2.setTransform(save);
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
