package td.tower;

import td.damage.AttackOrigin;
import td.economy.Refund;
import td.enemy.WalkReach;
import td.stat.StatModifiers;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.ability.SpellCooldown;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeRemoval;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeSwitch;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The one tower: the parts every tower is made of and the behaviour of its kind. It runs its turn in the fixed order
 * and answers everything a tower is asked by asking a part or its kind; what a kind does differently is in {@code K}.
 */
public final class ComposedTower<K extends TowerKind> implements Tower {

    private final TowerBlueprint<K> blueprint;
    private final GameWorld context;
    /** Who this tower's hits come from, so an effect can tell them from another tower's. */
    private final AttackOrigin origin = AttackOrigin.fresh();
    private final TowerAssembly<K> made;
    // Every republish asks every tower on the board what it gives, a square of the roster in the tick's rare heavy
    // turns: held here, the question is one call into what gives it, not a call through the kind first, whose class
    // differs from tower to tower and so keeps the compiler from inlining the fold.
    private final BuffEmitter emitter;
    private volatile boolean frozen;
    private volatile OptionalInt heldAt = OptionalInt.empty();

    /** A tower of {@code blueprint} at cell {@code cellX}, {@code cellY}, bought for {@code paid}. */
    public ComposedTower(TowerBlueprint<K> blueprint, GameWorld context, int cellX, int cellY, int paid) {
        this.blueprint = blueprint;
        this.context = context;
        this.made = new TowerAssembly<>(this, blueprint, context, cellX, cellY, paid);
        this.emitter = this.made.kind().emitter();
    }

    /** Its kind's behaviour, for what reads that kind's own state. */
    public K kind() {
        return this.made.kind();
    }

    /** The parts its kind may be handed. */
    TowerParts parts() {
        return this.made.parts();
    }

    @Override
    public TowerFactory.Type getType() {
        return this.blueprint.type();
    }

    @Override
    public String displayName() {
        return this.made.kind().displayName();
    }

    @Override
    public AttackOrigin origin() {
        return this.origin;
    }

    @Override
    public Optional<PrismMark> prismMark() {
        return this.made.kind().prismMark();
    }

    @Override
    public boolean aimsSingleShots() {
        return this.made.kind().aimsSingleShots();
    }

    @Override
    public int getX() {
        return this.made.parts().site().centerX();
    }

    @Override
    public int getY() {
        return this.made.parts().site().centerY();
    }

    @Override
    public int getBoardX() {
        return this.made.parts().site().boardX();
    }

    @Override
    public int getBoardY() {
        return this.made.parts().site().boardY();
    }

    @Override
    public float baseRange() {
        return this.blueprint.base().range();
    }

    @Override
    public float getRangeReal() {
        return this.made.parts().published().stats().rangeReal();
    }

    @Override
    public float getMinimumRangeReal() {
        return this.made.parts().published().stats().value(TowerStat.MINIMUM_RANGE) * this.made.parts().site().cellPixels();
    }

    @Override
    public UpgradeTree upgradeTree() {
        return this.blueprint.tree();
    }

    @Override
    public UpgradeState upgrades() {
        return this.made.parts().published().upgrades();
    }

    @Override
    public TowerExperience experience() {
        return this.made.experience();
    }

    @Override
    public List<UpgradeNode> offeredUpgrades() {
        return this.made.upgrades().offered();
    }

    @Override
    public NodeWords wordsOf(UpgradeNode node) {
        return this.made.kind().wordsOf(node, this.made.sheets().wordsOf(node));
    }

    @Override
    public boolean addsAbility(UpgradeNode node) {
        return !node.effects().sentences().isEmpty() || this.made.kind().ownedMechanics().catalogue().brings(node);
    }

    @Override
    public boolean buyUpgrade(UpgradeNode node) {
        return this.made.upgrades().buy(node);
    }

    @Override
    public boolean buyPath(UpgradeNode target) {
        return this.made.upgrades().buyPath(target);
    }

    @Override
    public boolean downgrade(UpgradeNode node) {
        return this.made.upgrades().downgrade(node);
    }

    @Override
    public boolean switchTo(UpgradeNode member) {
        return this.made.upgrades().switchTo(member);
    }

    @Override
    public int cost() {
        return this.made.upgrades().cost();
    }

    @Override
    public Refund sellRefund() {
        return this.made.upgrades().sellRefund();
    }

    @Override
    public TowerUse use() {
        return this.made.purchases().use();
    }

    @Override
    public Refund refundFor(UpgradeRemoval removal) {
        return this.made.upgrades().refundFor(removal);
    }

    @Override
    public Refund refundFor(UpgradeSwitch change) {
        return this.made.upgrades().refundFor(change);
    }

    @Override
    public TowerInspection inspect() {
        return this.made.sheets().inspect(this.displayName());
    }

    @Override
    public FightReadout liveReadout() {
        return this.made.sheets().liveReadout();
    }

    @Override
    public List<AppliedEffect> applies() {
        return this.made.sheets().applies();
    }

    @Override
    public List<AbilityState> abilities() {
        return this.made.kind().ownedMechanics().all().stream().<AbilityState>mapMulti((mechanic, states) -> {
            mechanic.ability().map(AbilityCharge::state).ifPresent(states);
            mechanic.cooldown().map(SpellCooldown::state).ifPresent(states);
        }).toList();
    }

    @Override
    public <R> R accept(TowerVisitor<R> visitor) {
        return this.made.kind().accept(this, visitor);
    }

    @Override
    public boolean isDisrupted() {
        return !this.made.parts().published().stats().disruption().isNone();
    }

    @Override
    public float disruptionStrength() {
        return this.made.parts().published().stats().disruptionStrength();
    }

    @Override
    public boolean isJammed() {
        return this.made.parts().published().stats().isJammed();
    }

    @Override
    public boolean isBlinded() {
        return this.made.parts().published().stats().missChance() > 0f;
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        Optional<SpellCaster> held = this.made.kind().spellCaster();
        return this.frozen ? held.map(IcedSpellCaster::new) : held;
    }

    @Override
    public boolean spellReady() {
        return !this.frozen && this.made.kind().spellCaster().filter(SpellCaster::ready).isPresent();
    }

    @Override
    public Optional<CastMark> lastPlayerCast(int gameTime) {
        return this.made.parts().cooldowns().lastPlayerCast(gameTime);
    }

    @Override
    public boolean isFrozen() {
        return this.frozen;
    }

    @Override
    public OptionalInt ticksSinceHeld(int gameTime, int window) {
        return MomentMemory.ticksSince(this.heldAt, gameTime, window);
    }

    @Override
    public Optional<NodeBought> nodeBought() {
        return this.made.growth().nodeBought();
    }

    @Override
    public TierRise tierRise() {
        return this.made.growth().tierRise();
    }

    @Override
    public OptionalInt ticksSincePlaced(int gameTime, int window) {
        return this.made.growth().ticksSincePlaced(gameTime, window);
    }

    /**
     * Start of this tower's turn: ends the timed statuses that have run out, and re-reads the disruption at
     * its centre and whether it is frozen. Stats are republished only when a status or the disruption changed; what it
     * gives other towers stops while it is frozen.
     */
    @Override
    public boolean beginTick(int gameTime) {
        TowerParts parts = this.made.parts();
        parts.clock().start(gameTime);
        this.made.growth().beginTurn(gameTime);
        boolean republished = parts.statuses().expire(gameTime);
        republished |= parts.statuses().revokeGrantedBy(this.made.upgrades().takeRemoved());
        int x = parts.site().centerX();
        int y = parts.site().centerY();
        republished |= parts.published().jam(this.context.disruptions().penaltyAt(x, y).plus(this.context.zones().disruptionAt(x, y)));
        boolean wasFrozen = this.frozen;
        boolean dark = this.emitsBuffs() && this.context.towerFreezes().blackouts().isDark(this.origin, x, y, gameTime);
        this.frozen = dark || this.context.towerFreezes().isFrozen(this.origin, x, y, gameTime);
        if (this.frozen || this.isJammed() || this.isBlinded()) {
            this.heldAt = OptionalInt.of(gameTime);
        }
        return republished || this.frozen != wasFrozen;
    }

    /** This tower's turn: it notes the tick, then its kind settles and acts, unless it is frozen. */
    @Override
    public void doTick(int gameTime) {
        if (this.frozen) {
            this.standDown(gameTime);
            return;
        }
        this.settle(gameTime);
        this.made.kind().act(gameTime);
    }

    @Override
    public void standDown(int gameTime) {
        this.settle(gameTime);
        this.made.kind().standDown(gameTime);
    }

    private void settle(int gameTime) {
        this.made.parts().clock().start(gameTime);
        // Its kind first: a mechanic just renewed may take its cooldown up only there, and must have it as the round opens.
        this.made.kind().settle(gameTime);
        this.made.parts().cooldowns().run(this.made.kind().cooldownCutSeconds());
    }

    /**
     * The wave is over: drops everything it built up (statuses, shot counts, mechanic state and its kind's own fight
     * state), leaving the tower as waiting with nothing in reach leaves it. A turret keeps its pose and settles.
     */
    @Override
    public void endWave() {
        TowerParts parts = this.made.parts();
        parts.arming().endWave();
        parts.published().forgetJam();
        this.made.kind().ownedMechanics().renew();
        parts.cooldowns().endWave();
        this.made.kind().endFight();
        parts.statuses().clear();
    }

    /** {@link #endWave()}, with the turret or beam at its rest pose: how every tower starts a wave. */
    @Override
    public void readyForWave() {
        this.endWave();
        this.made.kind().takeRestPose();
    }

    /** Marks this tower gone, so effects it applied stop crediting it after the refund. */
    @Override
    public void doCleanup() {
        this.made.parts().hits().retire();
    }

    @Override
    public StatModifiers<TowerStat> buffFor(Tower other) {
        return this.frozen ? StatModifiers.none() : this.emitter.buffFor(other);
    }

    @Override
    public boolean emitsBuffs() {
        return this.emitter.emitsBuffs();
    }

    @Override
    public float xpBonusFor(Tower earner) {
        return this.frozen ? 0f : this.emitter.xpBonusFor(earner);
    }

    @Override
    public void recalculateStats() {
        this.made.parts().published().republish();
    }

    @Override
    public boolean attacks() {
        return !this.made.kind().isPassive();
    }

    @Override
    public void receiveStatus(TowerStatus status) {
        this.made.parts().statuses().grant(status);
    }

    @Override
    public OptionalInt timedStatusEnd(TowerTerm term) {
        return this.made.parts().statuses().endsAt(term);
    }

    @Override
    public void readyAbilities() {
        this.made.parts().abilityBars().earn(AbilityUnits.whole(AbilityBar.CAPACITY));
        this.made.parts().cooldowns().endAll();
    }

    @Override
    public boolean reached(WalkReach walk) {
        TowerParts parts = this.made.parts();
        return !this.made.kind().isPassive() && this.made.growth().sawEnter(walk)
                && walk.walkedWithin(parts.site().centerX(), parts.site().centerY(), parts.published().stats().reachReal());
    }

    /** Runs on the game-loop thread, the only one that earns. */
    @Override
    public void earnXp(int bounty) {
        this.made.growth().earn(bounty, 0f);
    }

    @Override
    public void earnXp(int bounty, float bonus) {
        this.made.growth().earn(bounty, bonus);
    }

    @Override
    public TowerRecord record() {
        return this.made.records().record();
    }

    @Override
    public void restore(TowerTally tally, TowerUse use) {
        this.made.records().restore(tally, use);
    }

    @Override
    public long getDamageDealt() {
        return this.made.accounting().now().damageDealt();
    }

    @Override
    public int getKillCount() {
        return this.made.accounting().now().kills();
    }
}
