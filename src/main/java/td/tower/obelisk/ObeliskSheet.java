package td.tower.obelisk;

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

/** What an Obelisk's sheet says of it: its field's damage. */
final class ObeliskSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of("Slows and weakens every enemy close to it, hidden "
            + "ones too. Build it where your other towers aim.", "all in range")
            .withToBuy(TermText.of(TowerTerm.SHADOW), TermText.of(EffectKind.DAZED), TermText.of(EffectKind.AGES),
                    TermText.of("Knell"), TermText.of("Moon Shadow"), TermText.of("Yesterday"));

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byField(DamageType.MAGIC, stats, parts);
    }

    /** The pace of Toll, which a field that builds none would list: what builds Toll says it. */
    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of(TowerStat.TOLL_PACE);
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
