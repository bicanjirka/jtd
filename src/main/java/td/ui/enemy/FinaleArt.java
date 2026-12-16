package td.ui.enemy;

import td.ui.render.ColossusBossDraw;
import td.ui.render.FinaleBossDraw;
import td.ui.render.KeeperBossDraw;
import td.ui.render.MinotaurBossDraw;
import td.ui.render.MonolithBossDraw;
import td.ui.render.StormTwinsBossDraw;
import td.ui.render.TalosBossDraw;
import td.ui.render.WardenBossDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Paints what the fight of a level's own boss shows round it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class FinaleArt {

    private FinaleArt() {
    }

    static void paint(Graphics2D g2, FinaleBossDraw draw, int scale) {
        switch (draw) {
            case KeeperBossDraw keeper -> KeeperArt.paintOf(g2, keeper, scale);
            case MinotaurBossDraw minotaur -> MinotaurArt.paintOf(g2, minotaur, scale);
            case MonolithBossDraw monolith -> MonolithArt.paintOf(g2, monolith, scale);
            case TalosBossDraw talos -> TalosArt.paintOf(g2, talos, scale);
            case StormTwinsBossDraw twins -> StormTwinsArt.paintOf(g2, twins);
            case WardenBossDraw warden -> WardenArt.paintOf(g2, warden, scale);
            case ColossusBossDraw colossus -> ColossusArt.paintOf(g2, colossus, scale);
        }
    }
}
