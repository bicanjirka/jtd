package td.tower;

import td.stat.StatBreakdown;
import td.stat.StatPart;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Which stat rows a tower's sheet shows at given stats, in order, and what each one reads. */
final class SheetRows {

    private final TowerBaseStats base;
    private final AttackRows attack;
    private final TowerSheetContent content;

    SheetRows(TowerBaseStats base, AttackRows attack, TowerSheetContent content) {
        this.base = base;
        this.attack = attack;
        this.content = content;
    }

    /**
     * The rows at {@code stats}: range, how it attacks, then every stat whose row shows at {@code built}, so what
     * passes over the tower changes what a row reads but never which rows there are.
     */
    List<TowerStatLine> at(TowerStats stats, TowerStats built, Function<TowerStat, List<StatPart>> parts) {
        List<TowerStatLine> rows = new ArrayList<>();
        rows.add(this.row(TowerStat.RANGE, stats, parts));
        rows.addAll(this.content.attackRows(this.attack, stats, parts));
        Set<TowerStat> unlisted = this.content.unlistedRows();
        for (TowerStat stat : TowerStat.values()) {
            if (!unlisted.contains(stat) && this.shows(stat, built)) {
                rows.add(this.row(stat, stats, parts));
            }
        }
        return rows;
    }

    /** The row of {@code stat} at {@code stats}, its changes from {@code parts}. */
    TowerStatLine row(TowerStat stat, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return new TowerStatLine(StatBreakdown.resolved(stat, this.base.stats().value(stat), parts.apply(stat),
                stats.value(stat)), stat);
    }

    private boolean shows(TowerStat stat, TowerStats stats) {
        // A stat whose range starts above its default resolves to that floor, which is still its default.
        float unset = stat.clamp(stat.defaultBase());
        boolean offDefault = stat.clamp(this.base.stats().value(stat)) != unset || stats.value(stat) != unset;
        return switch (stat.shows()) {
            case IN_CORE_ROW -> false;
            case OFF_DEFAULT -> offDefault;
            case WHILE_IT_CRITS -> offDefault || stats.critChance() > 0f;
        };
    }
}
