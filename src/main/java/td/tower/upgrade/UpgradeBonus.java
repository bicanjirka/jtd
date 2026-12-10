package td.tower.upgrade;

import td.stat.StatModifier;
import td.stat.StatPreview;
import td.stat.StatTerm;
import td.tower.TowerStat;

import java.util.Optional;

/**
 * One stat an upgrade node changes, and how.
 *
 * @param row     the sheet row the change moves and reads in: the stat's own, or one worked out from it
 * @param given   whether the node hands the change to the towers around it rather than its own tower
 * @param preview the row it moves on the tower that would buy it, before and after; empty once owned, except on a
 *                stat read as a multiple, which always says the total
 */
public record UpgradeBonus(TowerStat stat, StatTerm row, StatModifier change, boolean given,
                           Optional<StatPreview> preview) {

    public static UpgradeBonus of(TowerStat stat, StatModifier change, boolean given) {
        return new UpgradeBonus(stat, stat, change, given, Optional.empty());
    }

    public UpgradeBonus withRow(StatTerm row) {
        return new UpgradeBonus(this.stat, row, this.change, this.given, this.preview);
    }

    public UpgradeBonus withPreview(StatPreview preview) {
        return new UpgradeBonus(this.stat, this.row, this.change, this.given, Optional.of(preview));
    }
}
