package td.tower;

import td.stat.DisruptionPenalty;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.proc.HitBonus;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The nodes a tower owns and the stats they make with everything else that reaches it, published as one value: a
 * reader never sees the nodes of one purchase beside the stats of another, whichever thread republishes.
 * <p>
 * The layers: base, held nodes, held statuses, standing hit bonuses at the focus held, what other towers give, then the
 * jam. What a tower receives is asked of every emitter on each republish, never stored.
 */
public final class TowerStatPublisher implements InspectedStats {

    private final Tower owner;
    private final TowerBaseStats base;
    private final TowerExperience experience;
    private final TowerRoster towers;
    private final int cellPixels;
    /** The authored stats resolved with nothing on them: what every row's base reads from. */
    private final TowerStats authored;
    // Replaced by compare-and-set: the EDT republishes after a purchase while the game loop republishes in its tick,
    // and a republish that read the nodes before a purchase must not put them back.
    private final AtomicReference<Published> published;
    // The three below are set on the game loop and read by whichever thread republishes.
    private volatile StatusLayer statuses = StatusLayer.NONE;
    private volatile int focus;
    private volatile DisruptionPenalty disruption = DisruptionPenalty.none();
    // The hit bonuses last read, kept until the owned nodes or the tiers held move: a frame asks them of every tower,
    // and a focus that moves republishes each tick.
    private volatile HeldBonuses heldBonuses = HeldBonuses.NONE;

    TowerStatPublisher(Tower owner, TowerBaseStats base, TowerExperience experience, TowerRoster towers,
                       int cellPixels) {
        this.owner = owner;
        this.base = base;
        this.experience = experience;
        this.towers = towers;
        this.cellPixels = cellPixels;
        this.authored = TowerStats.of(base, StatModifiers.none(), StatModifiers.none(), DisruptionPenalty.none(),
                cellPixels, Set.of());
        this.published = new AtomicReference<>(new Published(UpgradeState.none(), this.authored));
    }

    /** Current stats as one snapshot. */
    @Override
    public TowerStats stats() {
        return this.published.get().stats();
    }

    /** The nodes it owns, as one snapshot. */
    public UpgradeState upgrades() {
        return this.published.get().upgrades();
    }

    TowerStats authored() {
        return this.authored;
    }

    /** Whether a range upgrade carries the tower past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.stats().reachReal() > this.base.range() * this.cellPixels;
    }

    /**
     * Works the stats out again for the nodes owned now. Buffs are asked of every tower on each call instead of being
     * tracked, so there is no index that can drift out of sync.
     */
    void republish() {
        Published seen;
        do {
            seen = this.published.get();
        } while (!this.published.compareAndSet(seen, new Published(seen.upgrades(), this.statsWith(seen.upgrades()))));
    }

    /** It owns {@code next} from now on, with the stats they make. */
    void adopt(UpgradeState next) {
        this.published.set(new Published(next, this.statsWith(next)));
    }

    /** The statuses it holds now add {@code layer}. Game loop only. */
    void hold(StatusLayer layer) {
        this.statuses = layer;
        this.republish();
    }

    /**
     * Its focus now stands at {@code focus}: the hit bonuses that grow with it alone are part of its stats, which
     * follow it as it builds and fades. Game loop only.
     */
    public void holdFocus(int focus) {
        if (focus != this.focus) {
            this.focus = focus;
            this.republish();
        }
    }

    /**
     * The jam at its centre is {@code sampled} now. Republished only when it differs from the published stats' rather
     * than from the last sample, so a republish from the EDT racing this one is corrected on the next tick.
     *
     * @return whether the stats were republished
     */
    boolean jam(DisruptionPenalty sampled) {
        this.disruption = sampled;
        if (sampled.equals(this.stats().disruption())) {
            return false;
        }
        this.republish();
        return true;
    }

    /** No jam reaches it from now on; the next republish says so. */
    void forgetJam() {
        this.disruption = DisruptionPenalty.none();
    }

    /** The stats that last: its base, its upgrades with {@code extra} and what it receives; no jam, no status. */
    public TowerStats lasting(List<UpgradeNode> extra) {
        UpgradeState upgrades = this.upgrades();
        for (UpgradeNode node : extra) {
            upgrades = upgrades.owned().contains(node) ? upgrades : upgrades.with(node);
        }
        return this.lastingAt(upgrades);
    }

    /** The stats that last with {@code upgrades} owned: its base, those upgrades and what it receives. */
    TowerStats lastingAt(UpgradeState upgrades) {
        return TowerStats.of(this.base, this.lastingModifiers(upgrades), this.stats().received(),
                DisruptionPenalty.none(), this.cellPixels, upgrades.capabilities());
    }

    @Override
    public TowerStats built() {
        UpgradeState upgrades = this.upgrades();
        return TowerStats.of(this.base, this.lastingModifiers(upgrades), StatModifiers.none(), DisruptionPenalty.none(),
                this.cellPixels, upgrades.capabilities());
    }

    @Override
    public List<TowerStatus> heldStatuses() {
        return this.statuses.held();
    }

    /** What its focus adds to {@code stat} now, under the name of what it counts, once for every step of it. */
    @Override
    public Optional<StatPart> focusPart(TowerStat stat) {
        int now = this.focus;
        UpgradeState upgrades = this.upgrades();
        StatModifier modifier = this.focusModifiers(upgrades, now).get(stat);
        if (modifier.equals(StatModifier.none())) {
            return Optional.empty();
        }
        return this.heldBonuses(upgrades).stream().filter(HitBonus::standing)
                .flatMap(bonus -> bonus.scaling().focusCounter().stream()).findFirst()
                .map(counter -> new StatPart(TermText.of(counter), now, stat, modifier));
    }

    @Override
    public StatModifiers<TowerStat> givenBy(BuffEmitter other) {
        return other.buffFor(this.owner);
    }

    private TowerStats statsWith(UpgradeState upgrades) {
        // A loop over the emitters, the only towers that give: every tower folds this whenever any tower opens a
        // tier, which makes a square of the roster.
        StatModifiers<TowerStat> received = StatModifiers.none();
        for (Tower t : this.towers.all()) {
            if (t.emitsBuffs()) {
                received = received.plus(t.buffFor(this.owner));
            }
        }
        StatusLayer layer = this.statuses;
        StatModifiers<TowerStat> own = this.lastingModifiers(upgrades).plus(layer.modifiers())
                .plus(this.focusModifiers(upgrades, this.focus));
        Set<TowerCapability> capabilities = EnumSet.noneOf(TowerCapability.class);
        capabilities.addAll(upgrades.capabilities());
        capabilities.addAll(layer.capabilities());
        return TowerStats.of(this.base, own, received, this.disruption, this.cellPixels, capabilities);
    }

    /** What {@code upgrades} add, with the own node of every tier it holds. */
    private StatModifiers<TowerStat> lastingModifiers(UpgradeState upgrades) {
        return this.owner.upgradeTree().heldModifiers(this.experience.tierXp(), upgrades);
    }

    /** The hit bonuses it holds: those of the tiers its XP opened, then those of the nodes it owns. */
    public List<HitBonus> hitBonuses() {
        return this.heldBonuses(this.upgrades());
    }

    /** {@link #hitBonusesAt}, kept while {@code upgrades} and the tiers held stay as they were last read. */
    private List<HitBonus> heldBonuses(UpgradeState upgrades) {
        int tiers = this.owner.upgradeTree().tiersHeld(this.experience.tierXp());
        HeldBonuses last = this.heldBonuses;
        if (last.from() == upgrades && last.tiers() == tiers) {
            return last.bonuses();
        }
        HeldBonuses fresh = new HeldBonuses(upgrades, tiers, List.copyOf(this.hitBonusesAt(upgrades)));
        this.heldBonuses = fresh;
        return fresh.bonuses();
    }

    /** The hit bonuses it would hold owning {@code upgrades}, with those of the tiers its XP opened. */
    public List<HitBonus> hitBonusesAt(UpgradeState upgrades) {
        return this.owner.upgradeTree().heldHitBonuses(this.experience.tierXp(), upgrades);
    }

    /** What the standing hit bonuses it would hold owning {@code upgrades} add at {@code focus}. */
    private StatModifiers<TowerStat> focusModifiers(UpgradeState upgrades, int focus) {
        if (focus == 0) {
            return StatModifiers.none();
        }
        return this.heldBonuses(upgrades).stream().filter(HitBonus::standing)
                .map(bonus -> bonus.standingAt(focus)).reduce(StatModifiers.none(), StatModifiers::plus);
    }

    private record Published(UpgradeState upgrades, TowerStats stats) {
    }

    /** The hit bonuses held, with the owned nodes and the count of tiers held they were read off. */
    private record HeldBonuses(UpgradeState from, int tiers, List<HitBonus> bonuses) {

        private static final HeldBonuses NONE = new HeldBonuses(UpgradeState.none(), -1, List.of());
    }
}
