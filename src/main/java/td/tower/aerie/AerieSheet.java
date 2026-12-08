package td.tower.aerie;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.NodeProgress;
import td.tower.SheetHeading;
import td.tower.TowerBuffState;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatRow;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.upgrade.UpgradeNode;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** What an Aerie's sheet says of it: its missiles' hit and freeze, and what its nest holds toward the next Release. */
final class AerieSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of("Loads homing missiles into a nest that is full at "
            + "every wave start, and launches them at the enemy that would leave soonest.", "soonest out");
    private static final Set<TowerStat> MISSILE_ROWS = Set.of(TowerStat.PROJECTILE_SPEED, TowerStat.PROJECTILE_SIZE,
            TowerStat.HUNT_RADIUS);

    private final String name;
    private final TowerSite site;
    private final TowerStatPublisher published;
    private final AerieBrood brood;
    private final Supplier<AerieSpec> spec;
    private final Supplier<Optional<UpgradeNode>> releaseNode;

    /**
     * The sheet of the Aerie called {@code name} at {@code site}, whose nest is {@code brood}, whose owned mechanics
     * make {@code spec} now and whose Release, if it has one, {@code releaseNode} brought.
     */
    AerieSheet(String name, TowerSite site, TowerStatPublisher published, AerieBrood brood,
               Supplier<AerieSpec> spec, Supplier<Optional<UpgradeNode>> releaseNode) {
        this.name = name;
        this.site = site;
        this.published = published;
        this.brood = brood;
        this.spec = spec;
        this.releaseNode = releaseNode;
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byHit(DamageType.MAGIC, stats, parts);
    }

    /** How a missile flies is on its own popup in the nest, not on the tower's sheet. */
    @Override
    public Set<TowerStat> unlistedRows() {
        return MISSILE_ROWS;
    }

    /** How its missiles fly now, the hunt read through {@code live}: their speed, size and reach for a new enemy. */
    private List<StatBreakdown> missileRows(Function<TowerStat, StatBreakdown> live) {
        TowerStats stats = this.published.stats();
        return List.of(StatBreakdown.unchanged(TowerStatRow.PROJECTILE_SPEED, stats.value(TowerStat.PROJECTILE_SPEED)),
                StatBreakdown.unchanged(TowerStatRow.PROJECTILE_SIZE, MissileKind.FROST.flight(stats, this.site).size()),
                live.apply(TowerStat.HUNT_RADIUS));
    }

    /**
     * Each kind of missile the nest holds, with how many, and the Release the next freeze sets off; and how far the
     * freezes are toward the next Release.
     */
    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        Map<MissileKind, Integer> held = new EnumMap<>(MissileKind.class);
        this.brood.missiles().forEach(kind -> held.merge(kind, 1, Integer::sum));
        List<TowerBuffState> states = new ArrayList<>();
        held.forEach((kind, count) -> states.add(TowerBuffState.of(kind.term(), TermText.of(count + " ready in the ")
                .plus(TowerTerm.NEST)).withStacks(count).withStats(this.missileRows(live))));
        if (this.brood.releaseReady(this.spec.get())) {
            TowerTerm release = this.spec.get().release() == Release.VOLLEY ? TowerTerm.VOLLEY : TowerTerm.HATCHING;
            states.add(TowerBuffState.of(release, TermText.of("the next ").plus(EffectKind.FREEZE)
                    .plus(" sets it off")));
        }
        return FightReadout.of(states).withProgress(this.releaseNode.get()
                .map(node -> new NodeProgress(node.id(), this.brood.freezes(), ReleaseMechanic.EVERY)).stream()
                .toList());
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        float seconds = this.published.stats().value(TowerStat.FREEZE_DURATION) / TickRate.TICKS_PER_SECOND;
        return List.of(new AppliedEffect(EffectKind.FREEZE, List.of(new AppliedEffect.Source(this.name,
                TermText.of("every missile that hits applies ").plus(EffectKind.FREEZE)
                        .plus(" for " + TermNumbers.seconds(seconds) + ", unless a ").plus(EffectKind.SHIELD)
                        .plus(" takes the whole hit")))));
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }
}
