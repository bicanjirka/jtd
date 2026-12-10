package td.ui.sheet;

import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatWording;
import td.tower.TowerInspection;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.upgrade.UpgradeBonus;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Row;

import java.util.ArrayList;
import java.util.List;

/** A tower's stats as rows, in the words a tower's numbers take: what it has, what changes it, what it hands out. */
public final class TowerStatText {

    /** No tower row reads in pixels, so tower words never need the board's cell size. */
    public static final StatWording WORDING = new StatWording(Float.NaN);
    /** What follows a change a tower hands out rather than takes. */
    private static final String GIVEN = "nearby";

    private TowerStatText() {
    }

    static List<StatBreakdown> breakdowns(TowerInspection tower) {
        return tower.stats().stream().map(TowerStatLine::breakdown).toList();
    }

    /** The stats as authored, a row each. */
    static List<SheetLine> catalog(TowerInspection tower) {
        return StatRowText.catalog(breakdowns(tower), WORDING);
    }

    /** The stats as they are now, each against what it started from. */
    static List<SheetLine> live(List<StatBreakdown> stats) {
        return List.copyOf(StatRowText.live(stats, WORDING));
    }

    /** What {@code changes} does to each stat it touches, a row each. */
    static List<Row> changes(StatModifiers<TowerStat> changes) {
        List<Row> rows = new ArrayList<>();
        changes.stats().forEach(stat -> rows.add(StatRowText.change(stat, stat, changes.get(stat), WORDING)));
        return rows;
    }

    /** What a tower hands the towers around it, after a gap, each a change in its stat's own row. */
    static List<SheetLine> gives(TowerInspection tower) {
        if (tower.gives().isNone()) {
            return List.of();
        }
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Gap());
        changes(tower.gives()).forEach(row -> lines.add(row.withGloss("", GIVEN)));
        return lines;
    }

    /** An owned node's change: the change only, or what it hands the towers around it. */
    public static Row bonusRow(UpgradeBonus bonus) {
        Row row = bonus.preview().map(preview -> StatRowText.change(bonus.stat(), bonus.row(), bonus.change(), preview,
                        WORDING))
                .orElseGet(() -> StatRowText.change(bonus.stat(), bonus.row(), bonus.change(), WORDING));
        return bonus.given() ? row.withGloss("", GIVEN) : row;
    }
}
