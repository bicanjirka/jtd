package td.tower.obelisk;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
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

/** What an Obelisk's sheet says of it: its field's damage, and the drag it holds enemies under. */
final class ObeliskSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of("Hurts and slows every enemy in its field, hidden "
            + "ones included.", "all in range");

    private final String name;

    /** The sheet of the Obelisk called {@code name}. */
    public ObeliskSheet(String name) {
        this.name = name;
    }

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

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of(new AppliedEffect(EffectKind.DRAGGED, List.of(new AppliedEffect.Source(this.name,
                TermText.of("enemies inside gain ").plus(EffectKind.DRAGGED)
                        .plus(", deeper with every stack of ").plus(EffectKind.TOLL)))));
    }
}
