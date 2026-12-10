package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Glows;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.CalderaCrustDraw;
import td.ui.render.CalderaDraw;
import td.ui.render.CalderaTrailDraw;
import td.ui.render.CitadelFallDraw;
import td.ui.render.CitadelPlanDraw;
import td.ui.render.CitadelTracksDraw;
import td.ui.render.CitadelWallDraw;
import td.ui.render.EnemyLook;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithStonesDraw;
import td.ui.render.VigilCandlesDraw;
import td.ui.render.VigilDraw;
import td.ui.render.VigilNightDraw;
import td.ui.render.VigilPanesDraw;
import td.ui.render.VigilWindowDraw;
import td.ui.render.WinterBoardDraw;
import td.ui.render.WinterDraw;
import td.ui.render.WinterSpikesDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.util.Map;

/** Paints what a boss's fight shows round it, each boss in a light of its own. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossArt {

    /** A boss's light, and the light of its last phase. */
    private record Light(Color light, Color last) {

        Color of(boolean isLast) {
            return isLast ? this.last : this.light;
        }
    }

    private static final Light HOST_LIGHT = new Light(new Color(0xFFDC78), new Color(0xFFB347));
    private static final Map<EnemyLook, Light> LIGHTS = Map.of(
            EnemyLook.MONOLITH, new Light(new Color(0xAF78FF), new Color(0xFFD468)),
            EnemyLook.LONG_WINTER, new Light(new Color(0xA8DCFF), new Color(0xE4F6FF)),
            EnemyLook.CALDERA, new Light(new Color(0xFF7A2E), new Color(0xFFB048)),
            EnemyLook.CITADEL, new Light(new Color(0xD6E0EE), new Color(0xFFC46A)),
            EnemyLook.LANDSLIDE, new Light(new Color(0xC8E6B0), new Color(0xE2F6D2)),
            EnemyLook.UNTOUCHABLE, new Light(new Color(0xFF7EA8), new Color(0xF03A5C)),
            EnemyLook.VIGIL, new Light(new Color(0xF2EBDA), new Color(0xFFFFFF)));

    /** The wave's front: a soft band trailing a crisp line, widths in board pixels. */
    private static final float[] WAVE_WIDTHS = {22f, 11f, 4f, 1.6f};
    private static final float[] WAVE_ALPHAS = {0.05f, 0.08f, 0.2f, 0.85f};

    private BossArt() {
    }

    static void paint(Graphics2D g2, BossDraw draw) {
        switch (draw) {
            case BossLightDraw light -> paintLight(g2, light);
            case BossWaveDraw wave -> paintWave(g2, wave);
            case BossDebrisDraw debris -> BossDebrisArt.paint(g2, debris);
            case MonolithStonesDraw stones -> MonolithArt.paintStones(g2, stones);
            case MonolithDraw monolith -> MonolithArt.paint(g2, monolith);
            case CalderaDraw caldera -> CalderaArt.paint(g2, caldera);
            case CalderaCrustDraw crust -> CalderaCrustArt.paint(g2, crust);
            case CalderaTrailDraw trail -> CalderaTrailArt.paint(g2, trail);
            case CitadelTracksDraw tracks -> CitadelSiegeArt.paintTracks(g2, tracks);
            case CitadelFallDraw fall -> CitadelSiegeArt.paintFall(g2, fall);
            case WinterDraw winter -> LongWinterArt.paint(g2, winter);
            case WinterBoardDraw winter -> LongWinterArt.paint(g2, winter);
            case WinterSpikesDraw spikes -> LongWinterArt.paintSpikes(g2, spikes);
            case CitadelWallDraw wall -> CitadelArt.paintWall(g2, wall);
            case CitadelPlanDraw plan -> CitadelArt.paintPlan(g2, plan);
            case VigilWindowDraw window -> VigilWindowArt.paint(g2, window);
            case VigilCandlesDraw candles -> VigilCandlesArt.paint(g2, candles);
            case VigilPanesDraw panes -> VigilPanesArt.paint(g2, panes);
            case VigilDraw vigil -> VigilArt.paint(g2, vigil);
            case VigilNightDraw night -> VigilArt.paintNight(g2, night);
        }
    }

    /** The light of a boss of {@code look}, in its {@code last} phase or before. */
    static Color lightOf(EnemyLook look, boolean last) {
        return LIGHTS.getOrDefault(look, HOST_LIGHT).of(last);
    }

    /** A pool on the ground, brighter close under the boss. */
    private static void paintLight(Graphics2D g2, BossLightDraw light) {
        Color color = lightOf(light.look(), light.last());
        Glows.paint(g2, light.x(), light.y(), light.radius(), color, light.strength() * 0.6);
        Glows.paint(g2, light.x(), light.y(), light.radius() * 0.5, color, light.strength() * 0.6);
    }

    private static void paintWave(Graphics2D g2, BossWaveDraw wave) {
        Color color = lightOf(wave.look(), wave.last());
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < WAVE_WIDTHS.length; i++) {
            // The band trails inside the line.
            float r = Math.max(1f, wave.radius() - (WAVE_WIDTHS[i] - WAVE_WIDTHS[WAVE_WIDTHS.length - 1]) / 2);
            g2.setStroke(new BasicStroke(WAVE_WIDTHS[i]));
            g2.setColor(EnemyEffects.faded(i == WAVE_WIDTHS.length - 1 ? BeingPainter.mix(color, Color.WHITE, 0.4) : color,
                    WAVE_ALPHAS[i] * wave.strength()));
            g2.draw(new Ellipse2D.Float(wave.x() - r, wave.y() - r, r * 2, r * 2));
        }
        g2.setStroke(stroke);
    }
}
