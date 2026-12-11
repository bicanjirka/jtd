package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.CalderaBossDraw;
import td.ui.render.CitadelBossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.GrandmasterBossDraw;
import td.ui.render.HauntingBossDraw;
import td.ui.render.ImmaculateBossDraw;
import td.ui.render.KeeperBossDraw;
import td.ui.render.LandslideBossDraw;
import td.ui.render.LastLapBossDraw;
import td.ui.render.LongWinterBossDraw;
import td.ui.render.MinotaurBossDraw;
import td.ui.render.MonolithBossDraw;
import td.ui.render.PilgrimageBossDraw;
import td.ui.render.RegrowthBossDraw;
import td.ui.render.StormTwinsBossDraw;
import td.ui.render.TalosBossDraw;
import td.ui.render.UntouchableBossDraw;
import td.ui.render.VigilBossDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;

/** Paints what a boss's fight shows round it, each boss in a light of its own. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossArt {

    /** The wave's front: a soft band trailing a crisp line, widths as shares of a cell. */
    private static final float[] WAVE_WIDTHS = {0.6875f, 0.34375f, 0.125f, 0.05f};
    private static final float LEAST_WAVE = 0.03125f;
    private static final float[] WAVE_ALPHAS = {0.05f, 0.08f, 0.2f, 0.85f};

    static {
        BossLooks.requireRows(BossFrameBuilder.bosses());
    }

    private BossArt() {
    }

    static void paint(Graphics2D g2, BossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case BossLightDraw pool -> paintLight(g2, pool);
            case BossWaveDraw wave -> paintWave(g2, wave, scale);
            case BossDebrisDraw debris -> BossDebrisArt.paint(g2, debris);
            case MonolithBossDraw monolith -> MonolithArt.paintOf(g2, monolith, scale, light);
            case CalderaBossDraw caldera -> CalderaArt.paintOf(g2, caldera, scale, light);
            case CitadelBossDraw citadel -> CitadelArt.paintOf(g2, citadel, scale, light);
            case LongWinterBossDraw longWinter -> LongWinterArt.paintOf(g2, longWinter, scale, light);
            case UntouchableBossDraw untouchable -> UntouchableArt.paintOf(g2, untouchable, scale, light);
            case PilgrimageBossDraw pilgrimage -> PilgrimageArt.paintOf(g2, pilgrimage, scale, light);
            case VigilBossDraw vigil -> VigilArt.paintOf(g2, vigil, scale, light);
            case GrandmasterBossDraw grandmaster -> GrandmasterArt.paintOf(g2, grandmaster, scale, light);
            case RegrowthBossDraw regrowth -> RegrowthArt.paintOf(g2, regrowth, scale, light);
            case LastLapBossDraw lastLap -> LastLapArt.paintOf(g2, lastLap, scale, light);
            case HauntingBossDraw haunting -> HauntingArt.paintOf(g2, haunting, scale, light);
            case BlackoutBossDraw blackout -> BlackoutArt.paintOf(g2, blackout, scale, light);
            case ImmaculateBossDraw immaculate -> ImmaculateArt.paintOf(g2, immaculate, scale, light);
            case LandslideBossDraw landslide -> LandslideArt.paintOf(g2, landslide, scale, light);
            case KeeperBossDraw keeper -> KeeperArt.paintOf(g2, keeper, scale);
            case MinotaurBossDraw minotaur -> MinotaurArt.paintOf(g2, minotaur, scale, light);
            case TalosBossDraw talos -> TalosArt.paintOf(g2, talos, scale);
            case StormTwinsBossDraw twins -> StormTwinsArt.paintOf(g2, twins);
        }
    }

    /** The light of a boss of {@code look}, in its {@code last} phase or before. */
    static Color lightOf(EnemyLook look, boolean last) {
        return BossLooks.of(look).light(last);
    }

    /** A pool on the ground, brighter close under the boss. */
    private static void paintLight(Graphics2D g2, BossLightDraw light) {
        Color color = lightOf(light.look(), light.last());
        Glows.paint(g2, light.x(), light.y(), light.radius(), color, light.strength() * 0.6);
        Glows.paint(g2, light.x(), light.y(), light.radius() * 0.5, color, light.strength() * 0.6);
    }

    private static void paintWave(Graphics2D g2, BossWaveDraw wave, int scale) {
        Color color = lightOf(wave.look(), wave.last());
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < WAVE_WIDTHS.length; i++) {
            // The band trails inside the line.
            float wide = WAVE_WIDTHS[i] * scale;
            float r = Math.max(LEAST_WAVE * scale, wave.radius() - (wide - WAVE_WIDTHS[WAVE_WIDTHS.length - 1] * scale) / 2);
            g2.setStroke(new BasicStroke(wide));
            g2.setColor(EnemyEffects.faded(i == WAVE_WIDTHS.length - 1 ? BeingPainter.mix(color, Color.WHITE, 0.4) : color,
                    WAVE_ALPHAS[i] * wave.strength()));
            g2.draw(new Ellipse2D.Float(wave.x() - r, wave.y() - r, r * 2, r * 2));
        }
        g2.setStroke(stroke);
    }
}
