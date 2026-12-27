package td.ui.enemy;

import td.ui.paint.BossLooks;
import td.ui.paint.SceneLight;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.CalderaBossDraw;
import td.ui.render.CitadelBossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.FinaleBossDraw;
import td.ui.render.GrandmasterBossDraw;
import td.ui.render.HauntingBossDraw;
import td.ui.render.ImmaculateBossDraw;
import td.ui.render.LandslideBossDraw;
import td.ui.render.LastLapBossDraw;
import td.ui.render.LongWinterBossDraw;
import td.ui.render.PilgrimageBossDraw;
import td.ui.render.RegrowthBossDraw;
import td.ui.render.UntouchableBossDraw;
import td.ui.render.VigilBossDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;

/** Paints what a boss's fight shows round it, each boss in a light of its own. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossArt {

    static {
        BossLooks.requireRows(EnemyBodyLooks.bosses());
        if (!BossAura.OF.keySet().containsAll(EnemyBodyLooks.bosses())) {
            throw new IllegalStateException("Bosses without an aura: " + EnemyBodyLooks.bosses().stream().filter(look -> !BossAura.OF.containsKey(look)).toList());
        }
    }

    private BossArt() {
    }

    static void paint(Graphics2D g2, BossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case BossLightDraw pool -> BossAura.paintLight(g2, pool, scale);
            case BossWaveDraw wave -> BossAura.paintWave(g2, wave, scale);
            case BossDebrisDraw debris -> BossDebrisArt.paint(g2, debris);
            case CalderaBossDraw caldera -> CalderaArt.paintOf(g2, caldera);
            case CitadelBossDraw citadel -> CitadelArt.paintOf(g2, citadel, scale);
            case LongWinterBossDraw longWinter -> LongWinterArt.paintOf(g2, longWinter, scale);
            case UntouchableBossDraw untouchable -> UntouchableArt.paintOf(g2, untouchable, scale, light);
            case PilgrimageBossDraw pilgrimage -> PilgrimageArt.paintOf(g2, pilgrimage, scale);
            case VigilBossDraw vigil -> VigilArt.paintOf(g2, vigil, scale);
            case GrandmasterBossDraw grandmaster -> GrandmasterArt.paintOf(g2, grandmaster, scale);
            case RegrowthBossDraw regrowth -> RegrowthArt.paintOf(g2, regrowth, scale);
            case LastLapBossDraw lastLap -> LastLapArt.paintOf(g2, lastLap, scale, light);
            case HauntingBossDraw haunting -> HauntingArt.paintOf(g2, haunting, scale, light);
            case BlackoutBossDraw blackout -> BlackoutArt.paintOf(g2, blackout, scale);
            case ImmaculateBossDraw immaculate -> ImmaculateArt.paintOf(g2, immaculate, scale);
            case LandslideBossDraw landslide -> LandslideArt.paintOf(g2, landslide, scale);
            case FinaleBossDraw finale -> FinaleArt.paint(g2, finale, scale);
        }
    }

    /** The light of a boss of {@code look}, in its {@code last} phase or before. */
    static Color lightOf(EnemyLook look, boolean last) {
        return BossLooks.of(look).light(last);
    }
}
