package td.ui.sheet;

import td.stat.StatBreakdown;
import td.stat.StatTerm;
import td.tower.upgrade.TierStanding;
import td.ui.render.SheetLine;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Map;

/**
 * The parts of a live tower sheet that frame after frame come out the same: the stat rows move only when its stats
 * do, its counters only with its nodes and their counts, its XP with what it earns, what it applies only with its nodes.
 * Each part is kept by what it was built from, so one cache serves whichever tower is shown.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerSheetCache {

    private final LastBuiltMemo<List<StatBreakdown>, List<SheetLine>> statRows = new LastBuiltMemo<>();
    private final LastBuiltMemo<List<StatBreakdown>, Map<StatTerm, List<SheetLine>>> gaugeStats = new LastBuiltMemo<>();
    private final LastBuiltMemo<CounterText.Basis, List<SheetLine>> counters = new LastBuiltMemo<>();
    private final LastBuiltMemo<TierStanding, SheetLine> tiers = new LastBuiltMemo<>();
    private final LastBuiltMemo<TowerTermText.Applied, List<SheetLine>> applies = new LastBuiltMemo<>();

    LastBuiltMemo<List<StatBreakdown>, List<SheetLine>> statRows() {
        return this.statRows;
    }

    /** The rows of the stats its gauges say, for their hovers. */
    LastBuiltMemo<List<StatBreakdown>, Map<StatTerm, List<SheetLine>>> gaugeStats() {
        return this.gaugeStats;
    }

    LastBuiltMemo<CounterText.Basis, List<SheetLine>> counters() {
        return this.counters;
    }

    LastBuiltMemo<TierStanding, SheetLine> tiers() {
        return this.tiers;
    }

    LastBuiltMemo<TowerTermText.Applied, List<SheetLine>> applies() {
        return this.applies;
    }
}
