package td.tower.splash;

import td.damage.DamageType;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.tower.AppliedEffect;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Burst's sheet says of it: its stone's hit, and where the stone lands. */
final class SplashSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of(
            "A stone lands where its target stood when it was thrown, and bursts there.", "random");

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byHit(DamageType.PHYSICAL, stats, parts);
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }
}
