package td.tower.aerie;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.HeldCount;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** What an Aerie's sheet says of it: its missiles' hit, and what its nest holds toward the next Release. */
final class AerieSheet implements TowerSheetContent {

    private static final SheetHeading HEADING = SheetHeading.of("Catches whoever would escape first. Build it as your "
            + "safety net, against fast enemies.", "soonest out")
            .withToBuy(TermText.of(TowerTerm.RELEASE), TermText.of(TowerTerm.RUBY), TermText.of(TowerTerm.SHADE),
                    TermText.of(TowerTerm.SHATTER), TermText.of(TowerTerm.EAGLES), TermText.of(TowerTerm.ICE_SHOCKWAVE));
    private static final Set<TowerStat> MISSILE_ROWS = Set.of(TowerStat.PROJECTILE_SPEED, TowerStat.PROJECTILE_SIZE,
            TowerStat.HUNT_RADIUS);

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final AerieBrood brood;
    private final Supplier<AerieSpec> spec;
    private final Supplier<Optional<UpgradeNode>> releaseNode;

    /**
     * The sheet of the Aerie at {@code site}, whose nest is {@code brood}, whose owned mechanics
     * make {@code spec} now and whose Release, if it has one, {@code releaseNode} brought.
     */
    AerieSheet(TowerSite site, TowerStatPublisher published, AerieBrood brood,
               Supplier<AerieSpec> spec, Supplier<Optional<UpgradeNode>> releaseNode) {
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
     * The missiles the nest holds in its places, how they fly and how far the next is toward its place; a Release the
     * next freeze sets off or that waits; an Alarm that sounds while the tower is not frozen; and how far the freezes
     * are toward the next Release.
     */
    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        List<Term> missiles = this.brood.missiles().stream().<Term>map(MissileKind::term).toList();
        HeldCount nest = HeldCount.of(TowerBuffState.of(TowerTerm.NEST, TowerTerm.NEST.describe())
                        .withStats(this.missileRows(live)), missiles, this.brood.capacity())
                .withComing(this.brood.loadShare());
        List<TowerBuffState> states = new ArrayList<>();
        if (this.brood.releaseReady(this.spec.get())) {
            TermText when = this.brood.freezes() < ReleaseMechanic.EVERY
                    ? TermText.of("the next ").plus(EffectKind.FREEZE).plus(" sets it off")
                    : TermText.of("it waits for an enemy in range");
            states.add(TowerBuffState.of(TowerTerm.RELEASE, when));
        }
        if (this.brood.alarmShows()) {
            states.add(TowerBuffState.of(TowerTerm.ALARM, TermText.of("the ").plus(TowerTerm.NEST)
                    .plus(" loads " + TermNumbers.percent(this.brood.alarmFaster()) + " faster")));
        }
        return FightReadout.of(states).withProgress(this.releaseNode.get()
                .map(node -> new NodeProgress(node.id(), this.brood.freezes(), ReleaseMechanic.EVERY)).stream()
                .toList()).withCounts(List.of(nest));
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }
}
