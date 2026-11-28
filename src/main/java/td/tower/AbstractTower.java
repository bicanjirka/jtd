package td.tower;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.Delivery;
import td.economy.EconomyDelta;
import td.economy.Refund;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.StackingDebuff;
import td.enemy.EnemyMob;
import td.enemy.EnemyTarget;
import td.enemy.EnemyWalk;
import td.enemy.HitResult;
import td.path.Bearing;
import td.stat.DisruptionPenalty;
import td.stat.StatModifiers;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.proc.AttackOutcome;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitBonuses;
import td.tower.proc.HitContext;
import td.tower.proc.HitKind;
import td.tower.proc.Proc;
import td.tower.proc.ProcActions;
import td.tower.proc.ProcRunner;
import td.tower.targeting.Viewpoint;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeRemoval;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeSwitch;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What every tower shares: position, price, current stats, upgrades, and damage and kill
 * accounting. Subclasses supply targeting and {@code doTick}.
 * <p>
 * Everything derived from the board is computed in the constructor and {@code final}. Range checks
 * compare squared distances ({@link #rangeReal2()}) to avoid a square root per scan.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public abstract class AbstractTower implements Tower, TowerSheetContent {

    /** Ticks per second at normal speed, from the one place the tick rate is defined. */
    protected static final float TICKS_PER_SECOND = TickRate.TICKS_PER_SECOND;
    // Shared, since an empty catalogue never brings a mechanic to hold.
    private static final OwnedMechanics<Mechanic> NO_MECHANICS = new OwnedMechanics<>(MechanicCatalogue.empty());

    protected final GameWorld context;
    private final int boardX;
    private final int boardY;
    protected final int centerX;
    protected final int centerY;
    private final float rangeBase;
    protected final int coolDownMax;
    private final TowerBaseStats baseStats;
    private final TowerFactory.Type type;
    /** Where a turret faces while nothing is in reach, fixed by where the tower stands. */
    private final double restHeading;
    private final TowerExperience experience = new TowerExperience();
    /** Who this tower's hits come from, so an effect can tell them from another tower's. */
    private final AttackOrigin origin = AttackOrigin.fresh();
    private final TowerStatPublisher published;
    private final TowerPurchases purchases;
    private final TowerUpgrades upgrades;
    private final TowerInspector inspector;
    private final LiveSheet liveSheet;
    private final NodeWording nodeWords;
    /** How many mobs had gone live when this tower was built; only later ones count for its XP. */
    private final long entriesBeforeBuilt;
    // damageDealt is a long read on the EDT; a non-volatile long read may tear.
    private volatile boolean selected = false;
    private volatile long damageDealt = 0;
    private volatile WaveDamageTally waveDamage = WaveDamageTally.none();
    private volatile int killCount = 0;
    private volatile boolean removed = false;
    private final ActiveTowerStatuses statuses = new ActiveTowerStatuses();
    private final ProcActions procActions = new TowerProcActions();
    private volatile TierRise tierRise = TierRise.none();
    // The tick of this tower's first turn when it was placed in play; empty for one a save brought back.
    private volatile OptionalInt placedAtTick = OptionalInt.empty();
    private volatile boolean restored;
    private int currentTick;
    // The highest open tier at this tower's last turn; -1 before its first, so a tower built or loaded high has not risen.
    private int seenTier = -1;
    // The tiers earned when their own nodes' mechanics were last granted.
    private int grantedTiers;
    private int shotsBegun;
    // The bonuses and procs of the upgrades and tiers last seen, so a hit with none allocates nothing.
    private UpgradeState armedFrom;
    private int armedTiers = -1;
    private List<HitBonus> armedBonuses = List.of();
    private List<Proc> armedProcs = List.of();
    private float xpRemainder;
    private boolean inKillHook;

    /**
     * Converts the cell coordinates to the pixel centre and range. A tower that hits every tick
     * passes {@code 0}; one whose cadence is not a cooldown also builds its own cadence row in
     * {@link #attackRows}.
     */
    protected AbstractTower(TowerFactory.Type t, TowerBaseStats base, GameWorld context, int cellX, int cellY) {
        this.entriesBeforeBuilt = context.enemies().entries();
        this.type = t;
        this.rangeBase = base.range();
        this.coolDownMax = base.coolDownMax();
        this.baseStats = base;
        this.context = context;
        int scale = context.getBoard().scale();
        this.boardX = cellX * scale;
        this.boardY = cellY * scale;
        this.centerX = this.boardX + scale / 2;
        this.centerY = this.boardY + scale / 2;
        Supplier<OwnedMechanics<? extends Mechanic>> mechanics = this::ownedMechanics;
        this.published = new TowerStatPublisher(this, base, this.experience, context.towers(), scale);
        // Built after its price is charged and before it joins the roster, so this is what was paid.
        this.purchases = new TowerPurchases(context.towers().priceOf(t), context.economy(), context.waves());
        this.upgrades = new TowerUpgrades(this, context, this.published, this.purchases, this.experience, mechanics);
        SheetRows rows = new SheetRows(base, new AttackRows(base, this.published.authored(), this::cellPixels), this);
        TowerStatParts parts = new TowerStatParts(this.published, this.upgrades, context.towers());
        this.inspector = new TowerInspector(t, this.published, this.upgrades, this, rows, parts, this.experience,
                context.waves());
        this.liveSheet = new LiveSheet(this.published, this.upgrades, this, rows, parts);
        this.nodeWords = new NodeWording(this, context, this.published, rows, mechanics);
        this.restHeading = restHeadingOf(context, this.centerX, this.centerY);
    }

    /** Toward the nearest point of any path, so a turret at rest loses little time turning to its first target. */
    private static double restHeadingOf(GameWorld context, int x, int y) {
        return context.level().paths().stream()
                .flatMap(path -> path.path().points().stream())
                .min(Comparator.comparingDouble(point -> {
                    double dx = point.x() - x;
                    double dy = point.y() - y;
                    return dx * dx + dy * dy;
                }))
                .map(nearest -> Bearing.between(x, y, nearest.x(), nearest.y()))
                .orElse(0d);
    }

    /** The heading a turret or beam rests at between waves and starts each wave at. */
    protected final double restHeading() {
        return this.restHeading;
    }

    /**
     * The wave is over: drops everything it built up (statuses, shot counts, mechanic state and the tower's own fight
     * state), leaving the tower as waiting with nothing in reach leaves it. A turret keeps its pose and settles.
     */
    @Override
    public final void endWave() {
        this.shotsBegun = 0;
        this.statuses.clear();
        this.published.forgetJam();
        this.ownedMechanics().renew();
        this.endFight();
        this.refreshStatusLayer();
    }

    /** {@link #endWave()}, with the turret or beam at its rest pose: how every tower starts a wave. */
    @Override
    public final void readyForWave() {
        this.endWave();
        this.takeRestPose();
    }

    /** Hook dropping the tower's own fight state: its clock, targets, counters and stores; a no-op by default. */
    protected void endFight() {
    }

    /** Hook putting a turret or beam at {@link #restHeading()} at once; a no-op by default. */
    protected void takeRestPose() {
    }

    /** Whether no wave is out, so a turret with nothing to aim at turns to its rest pose. */
    protected final boolean betweenWaves() {
        return this.context.waves().betweenWaves();
    }

    /** One cell of the board, in pixels. */
    /** {@code cellsPerSecond} as the pixels a shot flies a tick on this board. */
    protected final float pixelsPerTick(float cellsPerSecond) {
        return cellsPerSecond * this.cellPixels() / TICKS_PER_SECOND;
    }

    protected final int cellPixels() {
        return this.context.getBoard().scale();
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public final boolean reachesPastItsBase() {
        return this.published.stats().reachReal() > this.rangeBase * this.cellPixels();
    }

    /** Where it stands and how far it reaches now: what its reach is measured from. */
    protected final Viewpoint viewpoint() {
        return new Viewpoint(this.centerX, this.centerY, this.published.stats().rangeReal(), this.cellPixels());
    }

    /** Where it stands, and how far an attack reaches whose hit bonuses add {@code extraCells} of range. */
    protected final Viewpoint viewpoint(float extraCells) {
        return new Viewpoint(this.centerX, this.centerY,
                this.published.stats().rangeReal() + extraCells * this.cellPixels(), this.cellPixels());
    }

    /** The bearing from its centre to {@code enemy}, in radians. */
    protected final double bearingTo(EnemyTarget enemy) {
        return Bearing.between(this.centerX, this.centerY, enemy.getX(), enemy.getY());
    }

    /** Turns {@code turret} toward {@code target}; with none, between waves, toward its rest. */
    protected final void turnTurret(TurretAim turret, Optional<? extends EnemyTarget> target) {
        target.ifPresentOrElse(enemy -> turret.tick(this.bearingTo(enemy)), () -> {
            if (this.betweenWaves()) {
                turret.settle();
            }
        });
    }

    /** The stats as authored, before any upgrade or buff. */
    TowerBaseStats baseStats() {
        return this.baseStats;
    }

    /** Its stats and the nodes they were worked out for, as published. */
    protected final TowerStatPublisher published() {
        return this.published;
    }

    /** Whether this tower never attacks and only buffs its neighbours. */
    protected boolean isPassive() {
        return false;
    }

    public float baseRange() {
        return this.rangeBase;
    }

    public float getRangeReal() {
        return this.published.stats().rangeReal();
    }

    @Override
    public float getMinimumRangeReal() {
        return this.published.stats().value(TowerStat.MINIMUM_RANGE) * this.cellPixels();
    }

    @Override
    public Refund sellRefund() {
        return this.upgrades.sellRefund();
    }

    @Override
    public TowerUse use() {
        return this.purchases.use();
    }

    @Override
    public void recalculateStats() {
        this.published.republish();
    }

    /**
     * Every hit goes through here, so accounting is right whichever subclass fires. The hit carries
     * this tower's current {@link AttackProfile}; the target rolls the crit.
     * <p>
     * Counts the damage that actually landed, and what a shield absorbed of it, not the damage fired. A kill adds the upgrades'
     * bounty bonus in credits, not score. A hit on a mob already killed this tick is not a second
     * kill. A no-op once the tower is sold, so a lingering burn stops crediting it.
     *
     * @return whether the hit landed as a critical hit
     */
    protected boolean dealDamage(EnemyMob enemy, Damage damage) {
        return this.dealDamage(enemy, damage, this.published.stats().attack());
    }

    /** {@link #dealDamage(EnemyMob, Damage)} with a one-off attack profile, for a special shot. */
    protected boolean dealDamage(EnemyMob enemy, Damage damage, AttackProfile attacker) {
        return this.landHit(enemy, damage, attacker).critical();
    }

    /**
     * {@link #dealDamage(EnemyMob, Damage, AttackProfile)} for a tower that needs the whole result: an aimed
     * hit can be dodged, and a dodge is no hit at all, so it withers nothing and credits nothing.
     */
    protected HitResult landHit(EnemyMob enemy, Damage damage, AttackProfile attacker) {
        if (this.removed) {
            return HitResult.none();
        }
        if (attacker.delivery() == Delivery.HIT && this.isBlinded()) {
            return HitResult.dodge();
        }
        boolean wasAlive = !enemy.isDead();
        HitResult result = enemy.takeHit(damage, attacker.withOrigin(this.origin));
        if (result.dodged()) {
            return result;
        }
        if (wasAlive) {
            this.damageDealt += result.credited();
            if (result.credited() > 0) {
                this.waveDamage = this.waveDamage.plus(result.credited(), this.context.waves().started(),
                        this.currentTick);
            }
            this.context.towers().reportHit(this, enemy, result);
            if (enemy.isDead()) {
                this.killCount++;
                float bountyBonus = this.published.stats().bountyBonus();
                if (bountyBonus != 0f) {
                    this.context.economy().apply(EconomyDelta.credits(
                            Math.round(enemy.getBounty() * bountyBonus)));
                }
                this.runKillHook(enemy);
            }
        }
        return result;
    }

    /** Whether blinding fields over the tower make this hit miss; the random source is only drawn from when they do. */
    private boolean isBlinded() {
        float chance = this.published.stats().missChance();
        return chance > 0f && this.context.random().nextDouble() < chance;
    }

    /**
     * Runs {@link #onKill} for a kill this tower made. A kill made from inside the hook (an
     * explosion's) triggers nothing, so hooks never chain.
     */
    private void runKillHook(EnemyMob killed) {
        if (this.inKillHook) {
            return;
        }
        this.inKillHook = true;
        try {
            this.onKill(killed);
        } finally {
            this.inKillHook = false;
        }
    }

    /**
     * Damage that ticks (a burn or poison pulse, a field's tick), credited like a hit but never a
     * crit: the hit that starts it is the one that can crit.
     *
     * @return {@code false} always; periodic damage is never critical
     */
    protected boolean dealPeriodicDamage(EnemyMob enemy, Damage damage) {
        return this.dealDamage(enemy, damage, this.published.stats().attack().asPeriodic());
    }

    /**
     * How much stronger the damage over time a hit starts should be: this tower's crit factor
     * against {@code target} if the hit was critical, otherwise {@code 1}.
     */
    protected float potencyOfHit(EnemyMob target, boolean critical) {
        return critical ? target.critFactorFor(this.published.stats().attack()) : 1f;
    }

    /**
     * Puts an effect on {@code target}. Whatever damage it deals is credited to this tower as
     * periodic damage, so it never crits and never spends a mark.
     */
    protected void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect) {
        this.applyEffect(target, effect, this.published.stats().attack().asPeriodic());
    }

    /** As {@link #applyEffect(EnemyMob, Function)}, with the effect's damage dealt as {@code attack}. */
    protected void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect, AttackProfile attack) {
        target.applyEffect(effect.apply(d -> this.dealDamage(target, d, attack)), this.origin);
    }

    /**
     * Adds {@code stacks} to a shared count on {@code target}, held and faded by the count's own rule; the
     * stacks belong to the enemy, not this tower.
     */
    protected void applyStacks(EnemyMob target, StackingDebuff debuff, int stacks) {
        this.applyEffect(target, _ -> debuff.effect(stacks));
    }

    /** Makes {@code target} targetable by every tower for {@code durationTicks}, even if invisible. */
    protected void reveal(EnemyMob target, int durationTicks) {
        this.applyEffect(target, sink -> Effect.revealed(durationTicks, sink));
    }

    /**
     * Hook for a kill this tower just made, with the mob still carrying the effects it died under.
     * A no-op by default.
     */
    protected void onKill(EnemyMob killed) {
    }

    /** Grants {@code status} to this tower as it would grant it to itself. */
    @Override
    public void receiveStatus(TowerStatus status) {
        this.grantStatus(status);
    }

    /**
     * Grants {@code status} now: the same id restarts, or a primed shot queues one more, and different ids
     * stack. A timed status, and a shot status that says so, lasts longer with the buff duration.
     */
    protected final void grantStatus(TowerStatus status) {
        this.statuses.grant(status, this.currentTick, this.published.stats().timedBuffLength());
        this.refreshStatusLayer();
    }

    /**
     * Starts one attack: spends a shot of every shot status and returns the stats the attack uses. Call it
     * once per attack, before the attack, and use what it returns for that attack's damage and attack
     * profile: afterwards {@code stats()} may already be the next shot's.
     */
    protected final TowerStats beginShot() {
        this.shotsBegun++;
        List<Proc> procs = this.procs();
        if (!procs.isEmpty()) {
            ProcRunner.onShot(procs, this.shotsBegun, this.procActions);
        }
        TowerStats shot = this.published.stats();
        if (this.statuses.spendShot()) {
            this.refreshStatusLayer();
        }
        return shot;
    }

    private void refreshStatusLayer() {
        this.published.hold(new StatusLayer(this.statuses.modifiers(), this.statuses.capabilities(),
                this.statuses.held()));
    }

    /** Whether it holds a status of {@code term} now. */
    protected final boolean holdsStatus(TowerTerm term) {
        return this.statuses.holds(term);
    }

    /** Whether the next attack is a counted one that a proc makes {@code term}. */
    protected final boolean primes(TowerTerm term) {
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
     * Puts {@code earned} into every owned ability's bar at once: the abilities charge together from one currency, not
     * from a pool they share.
     */
    protected final void earnAbilities(AbilityUnits earned) {
        for (Mechanic mechanic : this.ownedMechanics().all()) {
            mechanic.ability().ifPresent(charge -> charge.earn(earned));
        }
    }

    /**
     * Casts every owned ability whose cost is in, in the order they were bought: {@code cast} tries one and says
     * whether it found a target and cast. Only a cast pays its cost; one with no target waits, full, for the next try.
     *
     * @param owned the tower's mechanics, read once for this action
     */
    protected final <M extends Mechanic> void castReadyAbilities(List<M> owned, Predicate<M> cast) {
        for (M mechanic : owned) {
            mechanic.ability().filter(AbilityCharge::isReady).filter(ready -> cast.test(mechanic))
                    .ifPresent(AbilityCharge::spend);
        }
    }

    /** Every owned ability, in the order bought, with its bar now. Game loop only. */
    @Override
    public final List<AbilityState> abilities() {
        return this.ownedMechanics().all().stream()
                .flatMap(mechanic -> mechanic.ability().stream())
                .map(AbilityCharge::state)
                .toList();
    }

    /** How many attacks this tower has begun, the one beginning now included. */
    protected final int shotNumber() {
        return this.shotsBegun;
    }

    /** Procs the tower has without any node; none by default. */
    protected List<Proc> baseProcs() {
        return List.of();
    }

    /** What the hit bonuses add to a hit on {@code target} at {@code rangeShare} of range, with no focus. */
    protected final HitAdjustment hitAdjustment(EnemyMob target, HitKind kind, float rangeShare, TowerStats shot) {
        return this.hitAdjustment(target, kind, rangeShare, shot, 0, false);
    }

    /**
     * What the hit bonuses add to a hit on {@code target}: {@code focus} attacks in a row on it, and
     * whether this is the first at it. Nothing to fold returns {@link HitAdjustment#none()} at once.
     */
    protected final HitAdjustment hitAdjustment(EnemyMob target, HitKind kind, float rangeShare, TowerStats shot,
                                                int focus, boolean freshTarget) {
        List<HitBonus> bonuses = this.hitBonuses();
        if (bonuses.isEmpty()) {
            return HitAdjustment.none();
        }
        return HitBonuses.fold(bonuses, HitContext.of(target, kind, rangeShare, shot).withFocus(focus, freshTarget));
    }

    /** Tells the procs how a landed attack went, after the tower's own mechanics settled it. */
    protected final void report(EnemyMob target, HitKind kind, boolean critical, boolean killed) {
        List<Proc> procs = this.procs();
        if (procs.isEmpty()) {
            return;
        }
        ProcRunner.onOutcome(procs, new AttackOutcome(target, kind, critical, killed), this.procActions);
    }

    private List<HitBonus> hitBonuses() {
        this.arm();
        return this.armedBonuses;
    }

    private List<Proc> procs() {
        this.arm();
        return this.armedProcs;
    }

    private void arm() {
        UpgradeState upgrades = this.published.upgrades();
        int tiers = this.upgradeTree().tiersEarned(this.experience.xp(), upgrades);
        if (upgrades == this.armedFrom && tiers == this.armedTiers) {
            return;
        }
        // A standing bonus is in the stats already.
        this.armedBonuses = upgrades.hitBonuses().stream().filter(bonus -> !bonus.standing()).toList();
        this.armedProcs = concatenated(this.baseProcs(), procsOf(this.upgrades.heldNodes()));
        this.armedFrom = upgrades;
        this.armedTiers = tiers;
    }

    private static List<Proc> procsOf(List<UpgradeNode> nodes) {
        List<Proc> all = new ArrayList<>();
        for (UpgradeNode node : nodes) {
            all.addAll(node.effects().procs());
        }
        return all;
    }

    private static <T> List<T> concatenated(List<T> first, List<T> second) {
        if (second.isEmpty()) {
            return List.copyOf(first);
        }
        if (first.isEmpty()) {
            return List.copyOf(second);
        }
        List<T> all = new ArrayList<>(first);
        all.addAll(second);
        return List.copyOf(all);
    }

    /** This tower's turn: it notes the tick, then acts. */
    @Override
    public final void doTick(int gameTime) {
        this.currentTick = gameTime;
        this.act(gameTime);
    }

    /** What this tower does in its turn. */
    protected abstract void act(int gameTime);

    /**
     * The tick of this tower's latest turn. A projectile lands before the towers act, so what it calls back is passed
     * its own tick and never reads this one.
     */
    protected final int tickNow() {
        return this.currentTick;
    }

    /**
     * Start of this tower's turn: ends the timed statuses that have run out, and re-reads the disruption at
     * its centre. Stats are republished only when one of them changed.
     */
    @Override
    public boolean beginTick(int gameTime) {
        this.currentTick = gameTime;
        this.noteTier(gameTime);
        this.grantEarnedTiers();
        boolean republished = false;
        if (this.statuses.expire(gameTime)) {
            this.refreshStatusLayer();
            republished = true;
        }
        List<UpgradeNode> removed = this.upgrades.takeRemoved();
        if (!removed.isEmpty() && this.statuses.revoke(grantedBy(removed))) {
            this.refreshStatusLayer();
            republished = true;
        }
        DisruptionPenalty sampled = this.context.disruptions().penaltyAt(this.centerX, this.centerY)
                .plus(this.context.zones().disruptionAt(this.centerX, this.centerY));
        return this.published.jam(sampled) || republished;
    }

    /**
     * Holds what the own nodes of the tiers it has earned bring, whenever their count moved. XP opens a tier on the game
     * loop and a paid unlock on the EDT; watching the count catches either.
     */
    private void grantEarnedTiers() {
        UpgradeState owned = this.published.upgrades();
        int xp = this.experience.xp();
        int earned = this.upgradeTree().tiersEarned(xp, owned);
        if (earned != this.grantedTiers) {
            this.grantedTiers = earned;
            this.ownedMechanics().grant(this.upgradeTree().earnedTierNodes(xp, owned));
        }
    }

    // XP and a paid unlock both open a tier, on different threads; watching the result catches either.
    private void noteTier(int gameTime) {
        int open = this.upgradeTree().highestOpenTier(this, this.context);
        if (this.seenTier >= 0 && open > this.seenTier) {
            this.tierRise = new TierRise(this.seenTier, open, gameTime);
        }
        if (this.seenTier < 0 && !this.restored) {
            this.placedAtTick = OptionalInt.of(gameTime);
        }
        this.seenTier = open;
    }

    @Override
    public OptionalInt ticksSincePlaced(int gameTime, int window) {
        return within(this.placedAtTick, gameTime, window);
    }

    /** The ticks from {@code at} to {@code gameTime}, while they are within {@code window}; empty if it never was. */
    protected static OptionalInt within(OptionalInt at, int gameTime, int window) {
        if (at.isEmpty()) {
            return OptionalInt.empty();
        }
        int ticks = gameTime - at.getAsInt();
        return ticks >= 0 && ticks <= window ? OptionalInt.of(ticks) : OptionalInt.empty();
    }

    @Override
    public TierRise tierRise() {
        return this.tierRise;
    }

    public boolean isDisrupted() {
        return !this.published.stats().disruption().isNone();
    }

    public long getDamageDealt() {
        return this.damageDealt;
    }

    public TowerExperience experience() {
        return this.experience;
    }

    /** Runs on the game-loop thread, the only one that earns. */
    public void earnXp(int bounty) {
        this.earnXp(bounty, 0f);
    }

    @Override
    public void earnXp(int bounty, float bonus) {
        float exact = bounty * (1f + bonus) + this.xpRemainder;
        int whole = (int) Math.floor(exact + 1e-4f);
        this.xpRemainder = Math.max(0f, exact - whole);
        int earnedBefore = this.upgrades.tiersEarned();
        this.experience.earn(whole);
        if (this.upgrades.tiersEarned() != earnedBefore) {
            this.grantEarnedTiers();
            this.context.towers().recalculateAllStats();
        }
    }

    public boolean reached(EnemyWalk walk) {
        return walk.entryOrdinal() > this.entriesBeforeBuilt
                && walk.walkedWithin(this.centerX, this.centerY, this.published.stats().reachReal());
    }

    public int getKillCount() {
        return this.killCount;
    }

    @Override
    public TowerRecord record() {
        TowerTally tally = TowerTally.of(this.experience.xp(), this.damageDealt,
                this.killCount).withXpCarried(this.xpRemainder);
        return new TowerRecord(tally, this.purchases.paid(), this.use());
    }

    @Override
    public void restore(TowerRecord record) {
        TowerTally tally = record.tally();
        this.purchases.restore(record.paid(), record.use(), this.upgrades().owned());
        this.experience.restore(tally.xp());
        this.damageDealt = tally.damageDealt();
        this.killCount = tally.kills();
        this.xpRemainder = tally.xpCarried();
        this.restored = true;
        this.grantEarnedTiers();
        this.context.towers().recalculateAllStats();
    }

    /** No upgrades by default. */
    public UpgradeTree upgradeTree() {
        return UpgradeTree.none();
    }

    public UpgradeState upgrades() {
        return this.published.upgrades();
    }

    @Override
    public List<UpgradeNode> offeredUpgrades(GameWorld context) {
        return this.upgrades.offered();
    }

    /**
     * The mechanics this tower's earned tiers and owned nodes brought, which earning, buying and downgrading keep up to
     * date; none by default. Return the same instance every call.
     */
    protected OwnedMechanics<? extends Mechanic> ownedMechanics() {
        return NO_MECHANICS;
    }

    /** Which mechanics each node brings. */
    protected final MechanicCatalogue<? extends Mechanic> mechanicCatalogue() {
        return this.ownedMechanics().catalogue();
    }

    @Override
    public NodeWords wordsOf(UpgradeNode node) {
        return this.nodeWords.of(node);
    }

    public boolean buyUpgrade(UpgradeNode node) {
        return this.upgrades.buy(node);
    }

    @Override
    public boolean buyPath(UpgradeNode target) {
        return this.upgrades.buyPath(target);
    }

    @Override
    public Refund refundFor(UpgradeRemoval removal) {
        return this.upgrades.refundFor(removal);
    }

    @Override
    public boolean downgrade(UpgradeNode node) {
        return this.upgrades.downgrade(node);
    }

    @Override
    public Refund refundFor(UpgradeSwitch change) {
        return this.upgrades.refundFor(change);
    }

    @Override
    public boolean switchTo(UpgradeNode member) {
        return this.upgrades.switchTo(member);
    }

    /** The statuses {@code nodes}' procs grant, which go with them. */
    private static Set<TowerTerm> grantedBy(List<UpgradeNode> nodes) {
        Set<TowerTerm> terms = new HashSet<>();
        for (UpgradeNode node : nodes) {
            for (Proc proc : node.effects().procs()) {
                proc.payload().grantedStatus().ifPresent(status -> terms.add(status.term()));
            }
        }
        return terms;
    }

    public boolean isSelected() {
        return this.selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public int getX() {
        return this.centerX;
    }

    public int getY() {
        return this.centerY;
    }

    public int getBoardX() {
        return this.boardX;
    }

    @Override
    public AttackOrigin origin() {
        return this.origin;
    }

    public int getBoardY() {
        return this.boardY;
    }

    public TowerFactory.Type getType() {
        return this.type;
    }

    /** Game loop only: reads statuses and mechanic state. */
    @Override
    public final FightReadout liveReadout() {
        return this.liveSheet.readout(this.statuses.states(this.currentTick), this.procs(), this.shotsBegun);
    }

    /**
     * Every effect this tower puts on enemies or gives towers, first its own, then each owned node's procs and
     * mechanics in purchase order. Game loop only.
     */
    @Override
    public final List<AppliedEffect> applies() {
        return this.inspector.applies();
    }

    public TowerInspection inspect() {
        return this.inspector.inspect(this.displayName(), this.purchases.paid(), this.killCount, this.damageDealt,
                this.waveDamage);
    }

    /** Contributes nothing by default. */
    @Override
    public StatModifiers<TowerStat> buffFor(Tower other) {
        return StatModifiers.none();
    }

    /** What a proc may make this tower do. */
    private final class TowerProcActions implements ProcActions {

        @Override
        public void applyStacks(EnemyMob target, StackingDebuff debuff, int stacks) {
            AbstractTower.this.applyStacks(target, debuff, stacks);
        }

        @Override
        public void grantStatus(TowerStatus status) {
            AbstractTower.this.grantStatus(status);
        }
    }

    /** Marks this tower gone, so effects it applied stop crediting it after the refund. */
    public void doCleanup() {
        this.removed = true;
    }
}
