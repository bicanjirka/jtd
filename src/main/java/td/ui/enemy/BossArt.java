package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Glows;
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
import td.ui.render.LandslideBossDraw;
import td.ui.render.LastLapBossDraw;
import td.ui.render.LongWinterBossDraw;
import td.ui.render.MonolithBossDraw;
import td.ui.render.PilgrimageBossDraw;
import td.ui.render.RegrowthBossDraw;
import td.ui.render.UntouchableBossDraw;
import td.ui.render.VigilBossDraw;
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
    private static final Map<EnemyLook, Light> LIGHTS = Map.ofEntries(
            Map.entry(EnemyLook.MONOLITH, new Light(new Color(0xAF78FF), new Color(0xFFD468))),
            Map.entry(EnemyLook.LONG_WINTER, new Light(new Color(0xA8DCFF), new Color(0xE4F6FF))),
            Map.entry(EnemyLook.CALDERA, new Light(new Color(0xFF7A2E), new Color(0xFFB048))),
            Map.entry(EnemyLook.CITADEL, new Light(new Color(0xD6E0EE), new Color(0xFFC46A))),
            Map.entry(EnemyLook.LANDSLIDE, new Light(new Color(0xC8E6B0), new Color(0xE2F6D2))),
            Map.entry(EnemyLook.UNTOUCHABLE, new Light(new Color(0xFF7EA8), new Color(0xF03A5C))),
            Map.entry(EnemyLook.VIGIL, new Light(new Color(0xF2EBDA), new Color(0xFFFFFF))),
            Map.entry(EnemyLook.PILGRIMAGE, HOST_LIGHT),
            Map.entry(EnemyLook.GRANDMASTER, new Light(new Color(0xE070E0), new Color(0xF49CF4))),
            Map.entry(EnemyLook.REGROWTH, new Light(new Color(0xFFB43C), new Color(0xD8F53C))),
            Map.entry(EnemyLook.LAST_LAP, new Light(new Color(0x6FF0E4), new Color(0xB8FFF6))),
            Map.entry(EnemyLook.HAUNTING, new Light(new Color(0x9FBFAE), new Color(0xCFE6D8))),
            Map.entry(EnemyLook.BLACKOUT, new Light(new Color(0xA98CFF), new Color(0xFFB84A))),
            Map.entry(EnemyLook.IMMACULATE, new Light(new Color(0xEAF4FF), new Color(0xFFFFFF))));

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
            case MonolithBossDraw monolith -> MonolithArt.paintOf(g2, monolith);
            case CalderaBossDraw caldera -> CalderaArt.paintOf(g2, caldera);
            case CitadelBossDraw citadel -> CitadelArt.paintOf(g2, citadel);
            case LongWinterBossDraw longWinter -> LongWinterArt.paintOf(g2, longWinter);
            case UntouchableBossDraw untouchable -> UntouchableArt.paintOf(g2, untouchable);
            case PilgrimageBossDraw pilgrimage -> PilgrimageArt.paintOf(g2, pilgrimage);
            case VigilBossDraw vigil -> VigilArt.paintOf(g2, vigil);
            case GrandmasterBossDraw grandmaster -> GrandmasterArt.paintOf(g2, grandmaster);
            case RegrowthBossDraw regrowth -> RegrowthArt.paintOf(g2, regrowth);
            case LastLapBossDraw lastLap -> LastLapArt.paintOf(g2, lastLap);
            case HauntingBossDraw haunting -> HauntingArt.paintOf(g2, haunting);
            case BlackoutBossDraw blackout -> BlackoutArt.paintOf(g2, blackout);
            case ImmaculateBossDraw immaculate -> ImmaculateArt.paintOf(g2, immaculate);
            case LandslideBossDraw landslide -> LandslideArt.paintOf(g2, landslide);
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
