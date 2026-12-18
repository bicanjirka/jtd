package td.tower;

import td.effect.StackingDebuff;
import td.enemy.EnemyMob;
import td.tower.proc.AttackOutcome;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitBonuses;
import td.tower.proc.HitContext;
import td.tower.proc.HitKind;
import td.tower.proc.Proc;
import td.tower.proc.ProcActions;
import td.tower.proc.ProcRunner;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * What the nodes a tower holds arm its attacks with: the procs that fire as a shot begins and as a hit lands, and the
 * hit bonuses folded into each hit. They are read off the nodes again only when the owned nodes or the tiers earned
 * change, so an attack with none of either allocates nothing.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ShotArming {

    private final TowerUpgrades upgrades;
    private final TowerStatPublisher published;
    private final TowerStatuses statuses;
    private final ProcActions actions;
    private List<Proc> bornWith = List.of();
    private Armed armed = Armed.NOTHING;
    private int shotsBegun;

    ShotArming(TowerUpgrades upgrades, TowerStatPublisher published, TowerStatuses statuses, TowerHits hits) {
        this.upgrades = upgrades;
        this.published = published;
        this.statuses = statuses;
        this.actions = new Actions(hits, statuses);
    }

    /**
     * Starts one attack: fires the procs that count shots, spends a shot of every shot status and returns the stats
     * the attack uses. Call it once per attack, before the attack, and use what it returns for that attack's damage
     * and attack profile: afterwards the published stats may already be the next shot's.
     */
    public TowerStats beginShot() {
        this.shotsBegun++;
        List<Proc> procs = this.procs();
        if (!procs.isEmpty()) {
            ProcRunner.onShot(procs, this.shotsBegun, this.actions);
        }
        TowerStats shot = this.published.stats();
        this.statuses.spendShot();
        return shot;
    }

    /** Whether the next attack is a counted one that a proc makes {@code term}. */
    public boolean primes(TowerTerm term) {
        for (Proc proc : this.procs()) {
            int every = proc.trigger().shotInterval();
            if (every > 0 && (this.shotsBegun + 1) % every == 0
                    && proc.payload().grantedStatus().filter(status -> status.term() == term).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * How many shots have been begun since a proc that counts shots last made one {@code term}: what a look counts down
     * to it by. Empty while no proc counts shots to {@code term}.
     */
    public OptionalInt shotsToward(TowerTerm term) {
        for (Proc proc : this.procs()) {
            int every = proc.trigger().shotInterval();
            if (every > 0 && proc.payload().grantedStatus().filter(status -> status.term() == term).isPresent()) {
                return OptionalInt.of(this.shotsBegun % every);
            }
        }
        return OptionalInt.empty();
    }

    /** What the hit bonuses add to a hit on {@code target}, with no focus. */
    public HitAdjustment adjustment(EnemyMob target, HitKind kind, TowerStats shot) {
        return this.adjustment(target, kind, shot, 0);
    }

    /**
     * What the hit bonuses add to a hit on {@code target} fired under {@code focus}. Nothing to fold returns
     * {@link HitAdjustment#none()} at once.
     */
    public HitAdjustment adjustment(EnemyMob target, HitKind kind, TowerStats shot, int focus) {
        List<HitBonus> bonuses = this.armedNow().bonuses();
        if (bonuses.isEmpty()) {
            return HitAdjustment.none();
        }
        return HitBonuses.fold(bonuses, HitContext.of(target, kind, shot).withFocus(focus));
    }

    /** Tells the procs how a landed attack went, after the tower's own mechanics settled it. */
    public void report(EnemyMob target, HitKind kind, boolean killed) {
        List<Proc> procs = this.procs();
        if (procs.isEmpty()) {
            return;
        }
        ProcRunner.onOutcome(procs, new AttackOutcome(target, kind, killed), this.actions);
    }

    /** The tower has {@code procs} of its own, before any node. Set them before it attacks. */
    public void bornWith(List<Proc> procs) {
        this.bornWith = List.copyOf(procs);
        this.armed = Armed.NOTHING;
    }

    /** A wave is over: the next one counts its shots from the first. */
    void endWave() {
        this.shotsBegun = 0;
    }

    /** How many attacks the tower has begun this wave, the one beginning now included. */
    int shotsBegun() {
        return this.shotsBegun;
    }

    /** Every proc it attacks with now, its own first, then its held nodes' in their order. */
    List<Proc> procs() {
        return this.armedNow().procs();
    }

    private Armed armedNow() {
        UpgradeState owned = this.published.upgrades();
        int tiers = this.upgrades.tiersHeld();
        Armed last = this.armed;
        if (owned == last.from() && tiers == last.tiers()) {
            return last;
        }
        List<HitBonus> bonuses = new ArrayList<>();
        List<Proc> procs = new ArrayList<>(this.bornWith);
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            procs.addAll(node.effects().procs());
            // A standing bonus is in the stats already.
            node.effects().hitBonuses().stream().filter(bonus -> !bonus.standing()).forEach(bonuses::add);
        }
        Armed fresh = new Armed(owned, tiers, List.copyOf(bonuses), List.copyOf(procs));
        this.armed = fresh;
        return fresh;
    }

    /** What the tower is armed with, and the owned nodes and held tiers it was read off. */
    private record Armed(UpgradeState from, int tiers, List<HitBonus> bonuses, List<Proc> procs) {

        // No tower holds a negative count of tiers, so the first attack always arms.
        private static final Armed NOTHING = new Armed(UpgradeState.none(), -1, List.of(), List.of());
    }

    /** What a proc may make the tower do. */
    private record Actions(TowerHits hits, TowerStatuses statuses) implements ProcActions {

        @Override
        public void applyStacks(EnemyMob target, StackingDebuff debuff, int stacks) {
            this.hits.applyStacks(target, debuff, stacks);
        }

        @Override
        public void grantStatus(TowerStatus status) {
            this.statuses.grant(status);
        }
    }
}
