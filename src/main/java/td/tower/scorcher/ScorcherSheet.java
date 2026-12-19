package td.tower.scorcher;

import td.damage.DamageUnits;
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
import td.tower.TowerStatRow;
import td.tower.TowerStats;
import td.tower.TowerTerm;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Scorcher's sheet says of it: its flame, and what a whole stream gives an enemy. */
final class ScorcherSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of(
            "Sets everything in front of it on fire until its oil runs out. Build it at a bend, against plated enemies.", "nearest")
            .withToBuy(TermText.of(EffectKind.SOULFIRE), TermText.of(EffectKind.CHILL), TermText.of(EffectKind.DAZED),
                    TermText.of(EffectKind.FREEZE), TermText.of("Scorched Earth"), TermText.of(TowerTerm.UNCHAINED));

    /** Flame, then what one stream gives an enemy; its tank has rows of its own. */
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

    /** What a full tank's stream at {@code stats} gives one enemy outside its bands, in points. */
    private static float streamFuel(TowerStats stats) {
        return DamageUnits.inPoints(stats.damage()) * stats.value(TowerStat.TANK) / stats.value(TowerStat.FLOW);
    }
}
