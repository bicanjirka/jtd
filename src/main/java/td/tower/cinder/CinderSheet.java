package td.tower.cinder;

import td.damage.DamageUnits;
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
import td.tower.TowerStatRow;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Scorcher's sheet says of it: its flame, what a whole stream gives an enemy, and the burn it pours. */
public final class CinderSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of(
            "Streams flame into everything in its cone, then reloads; what it pours goes on hurting.", "nearest");

    private final String name;

    /** The sheet of the Scorcher called {@code name}. */
    public CinderSheet(String name) {
        this.name = name;
    }

    /** Flame, then what one stream gives an enemy; how long it streams and reloads are rows of their own. */
    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        TowerStatLine flame = rows.derived(TowerStatRow.FLAME, TowerStat.DAMAGE, stats, parts,
                at -> DamageUnits.inPoints(at.damage()));
        return List.of(flame,
                AttackRows.dpsLine(TowerStatRow.STREAM_FUEL, streamFuel(rows.authored()), streamFuel(stats)));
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
        return List.of(new AppliedEffect(EffectKind.BURN, List.of(new AppliedEffect.Source(this.name,
                TermText.of("its stream pours ").plus(TowerTerm.FLAME).plus(" into ").plus(EffectKind.BURN)))));
    }

    /** What a whole stream at {@code stats} gives one enemy outside its bands, in points. */
    private static float streamFuel(TowerStats stats) {
        return DamageUnits.inPoints(stats.damage()) * stats.value(TowerStat.STREAM) / TickRate.TICKS_PER_SECOND;
    }
}
