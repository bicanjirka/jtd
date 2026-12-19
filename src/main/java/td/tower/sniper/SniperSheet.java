package td.tower.sniper;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerBuffState;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.upgrade.OwnedMechanics;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** What a Sniper's sheet says of it: its hit, whom it aims at, and the Steady Aim and conditions it holds now. */
final class SniperSheet implements TowerSheetContent {

    private final SteadyAim aim;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private final Supplier<SniperSpec> spec;

    /** The sheet of a Sniper whose focus is {@code aim}, whose {@code mechanics} make {@code spec} now. */
    SniperSheet(SteadyAim aim, OwnedMechanics<SniperMechanic> mechanics, Supplier<SniperSpec> spec) {
        this.aim = aim;
        this.mechanics = mechanics;
        this.spec = spec;
    }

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
        return SheetHeading.of("Hits one enemy at a time, faster the longer it keeps firing. Build it with a long view "
                + "of the path, against strong enemies.", this.spec.get().aim().label())
                .withToBuy(TermText.of("Ricochet"), TermText.of(EffectKind.BLEEDING), TermText.of(TowerTerm.SNAP_SHOT),
                        TermText.of(TowerTerm.GRUDGE), TermText.of("Executioner"), TermText.of(TowerTerm.LONG_SHOT));
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        List<TowerBuffState> states = new ArrayList<>();
        this.mechanics.all().forEach(mechanic -> mechanic.condition().ifPresent(states::add));
        return FightReadout.of(states).withCounts(this.aim.count().stream().toList());
    }
}
