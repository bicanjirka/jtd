package td.tower.obelisk;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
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

/** What an Obelisk's sheet says of it: its field's damage, and the Toll and the drag it holds enemies under. */
final class ObeliskSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of("Holds every enemy in its field: the longer one "
            + "stays, the slower it goes and the harder every tower hits it.", "all in range");

    private final String name;
    private final float baseDrag;

    /** The sheet of the Obelisk called {@code name}, whose field drags by {@code baseDrag} before any Toll. */
    public ObeliskSheet(String name, float baseDrag) {
        this.name = name;
        this.baseDrag = baseDrag;
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byField(DamageType.MAGIC, stats, parts);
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

    @Override
    public List<AppliedEffect> baseApplies() {
        String drag = TermNumbers.percent(this.baseDrag) + ", deeper with every stack of ";
        return List.of(new AppliedEffect(EffectKind.TOLL, List.of(new AppliedEffect.Source(this.name,
                        TermText.of("enemies inside build a stack, up to " + ObeliskSpec.TOLL_CAP + ": ")
                                .plus(TowerTerm.FRAILTY)))),
                new AppliedEffect(EffectKind.DRAGGED, List.of(new AppliedEffect.Source(this.name,
                        TermText.of("enemies inside gain ").plus(EffectKind.DRAGGED).plus(" of " + drag)
                                .plus(EffectKind.TOLL)))));
    }
}
