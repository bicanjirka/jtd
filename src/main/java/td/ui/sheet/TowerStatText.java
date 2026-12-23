package td.ui.sheet;

import td.stat.StatBreakdown;
import td.stat.StatGroup;
import td.stat.StatModifiers;
import td.stat.StatWording;
import td.tower.TowerInspection;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatRow;
import td.tower.upgrade.UpgradeBonus;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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

    /**
     * The stats of a placed tower, the damage a second of this wave among them for every tower that deals any: before a
     * wave has one it reads 0, so no row comes or goes as waves start and end. What its gauges say has no row.
     */
    static List<StatBreakdown> placed(TowerInspection tower) {
        Set<TowerStat> said = TowerGaugeText.said(tower);
        List<StatBreakdown> stats = new ArrayList<>(breakdowns(tower).stream()
                .filter(stat -> said.stream().noneMatch(stat.stat()::equals)).toList());
        if (dealsDamage(tower) && stats.stream().noneMatch(stat -> stat.stat() == TowerStatRow.WAVE_DPS)) {
            stats.add(TowerStatLine.fixed(TowerStatRow.WAVE_DPS, TowerStat.DAMAGE, 0f).breakdown());
        }
        return stats;
    }

    /** Whether it has done harm or has a stat that says it can. */
    static boolean dealsDamage(TowerInspection tower) {
        return tower.feats().damageDealt() > 0 || tower.feats().kills() > 0
                || tower.stats().stream().anyMatch(line -> line.breakdown().stat().group() == StatGroup.DAMAGE);
    }

    /** The stats as authored, a row each. */
    static List<SheetLine> catalog(TowerInspection tower) {
        return StatRowText.catalog(breakdowns(tower), WORDING);
    }

    /** The stats as they are now, each against what it started from. */
    static List<SheetLine> live(List<StatBreakdown> stats) {
        boolean noWave = stats.stream().anyMatch(stat -> stat.stat() == TowerStatRow.WAVE_DPS && stat.current() == 0f);
        return List.copyOf(StatRowText.live(stats, stat -> noWave && stat == TowerStatRow.WAVE_DPS, WORDING));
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
