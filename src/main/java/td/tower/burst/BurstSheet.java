package td.tower.burst;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;
import td.tower.TowerTerm;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Burst's sheet says of it: its stone's hit, and where the stone lands. */
final class BurstSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of(
            "Throws stones that burst among a crowd. Build it early, then teach it storms or curses.", "random")
            .withToBuy(TermText.of(TowerTerm.STATIC), TermText.of(TowerTerm.ARC), TermText.of(EffectKind.DOOM),
                    TermText.of(EffectKind.BLIGHT), TermText.of(TowerTerm.STORM_CLOUD), TermText.of(EffectKind.EFFIGY));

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
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }
}
