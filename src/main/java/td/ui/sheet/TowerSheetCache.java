package td.ui.sheet;

import td.stat.StatBreakdown;
import td.tower.AppliedEffect;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.util.ThreadConfined;

import java.util.List;

/**
 * The parts of a live tower sheet that frame after frame come out the same: the stat rows move only when its stats
 * do, the perks only with its nodes and their counts, what it applies only with its nodes. Each part is kept by what
 * it was built from, so one cache serves whichever tower is shown.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerSheetCache {

    private final LastBuiltMemo<List<StatBreakdown>, List<SheetLine>> statRows = new LastBuiltMemo<>();
    private final LastBuiltMemo<TowerSheetText.PerkBasis, List<SheetIcon>> perks = new LastBuiltMemo<>();
    private final LastBuiltMemo<List<AppliedEffect>, List<SheetIcon>> applies = new LastBuiltMemo<>();

    LastBuiltMemo<List<StatBreakdown>, List<SheetLine>> statRows() {
        return this.statRows;
    }

    LastBuiltMemo<TowerSheetText.PerkBasis, List<SheetIcon>> perks() {
        return this.perks;
    }

    LastBuiltMemo<List<AppliedEffect>, List<SheetIcon>> applies() {
        return this.applies;
    }
}
