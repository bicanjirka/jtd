package td.tower.sniper;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.stat.StatBreakdown;
import td.stat.StatModifier;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.Arrivals;
import td.tower.AttackRows;
import td.tower.BuffEmitter;
import td.tower.FightReadout;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.NodeWords;
import td.tower.PrismMark;
import td.tower.SheetHeading;
import td.tower.ShotArming;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerBlueprint;
import td.tower.TowerBuffState;
import td.tower.TowerCapability;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.TurretAim;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.PickContext;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.tower.targeting.Viewpoint;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;


/**
 * The rhythmic single-target tower: once it owns Steady Aim, each shot builds on the last, whichever enemy it hits, until
 * it stops firing for a while. It fires at the visible enemy in range furthest along the path, and its crits are what
 * its upgrades pay out.
 * The turret turns at a capped rate and holds its heading when idle.
 * <p>
 * What each owned node does lives in its data or in a {@link SniperMechanic}: the tower shapes every shot through them
 * and lets them react to how it landed.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SniperTower implements TowerKind, TowerSheetContent {

    public static final int PRICE = 25;
    public static final float DAMAGE_POINTS = 20f;
    public static final float RANGE = 3.5f;
    public static final float CRIT_CHANCE = 0f;
    public static final float CRIT_MULTIPLIER = 2f;
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.4;
    /** A shot every 2.5 s. */
    private static final int COOLDOWN_MAX = 49;

    /** More damage than any enemy has health, so that no reduction leaves an executed enemy alive. */
    private static final int EXECUTION_DAMAGE = 1_000_000_000;
    /** How far a bullet flies in a tick, in cells: fast, yet its travel is seen. */
    private static final float BULLET_CELLS_PER_TICK = 2f;
    private static final int MIN_FLIGHT_TICKS = 2;
    /** What a counted shot can be, as its bullet and the rifle show it. */
    private static final List<TowerTerm> ROUNDS = List.of(TowerTerm.FOURTH_SHOT, TowerTerm.SILVER_ROUND,
            TowerTerm.HOLLOW_POINT);

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .withCritChance(CRIT_CHANCE).withCritMultiplier(CRIT_MULTIPLIER)
            .with(TowerStat.AIM_STACKS, 0f).with(TowerStat.AIM_STACKS_PER_SHOT, 0f);

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final RandomSource random;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final TowerStatuses statuses;
    private final TurretAim turretAim;
    private final OwnedMechanics<SniperMechanic> mechanics = new OwnedMechanics<>(SniperUpgrades.MECHANICS);
    private SniperFight fight = SniperFight.ready();
    // The last shot as it landed and was fired, kept past a wave's end for the look.
    private Optional<ShotTrace> lastShot = Optional.empty();
    private OptionalInt firedAt = OptionalInt.empty();

    SniperTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
                TowerStatuses statuses, EnemyRegistry enemies, RandomSource random) {
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.statuses = statuses;
        this.enemies = enemies;
        this.random = random;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, this.site.restHeading());
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    private static boolean growsWithSteadyAim(HitBonus bonus) {
        return bonus.scaling().focusCounter().equals(Optional.of(TowerTerm.STEADY_AIM));
    }

    /** What it is built from: it shoots at {@code enemies} and rolls on {@code random}. */
    public static TowerBlueprint<SniperTower> blueprint(EnemyRegistry enemies, RandomSource random) {
        return new TowerBlueprint<>(TowerFactory.Type.SNIPER, SniperUpgrades.TREE, BASE,
                parts -> new SniperTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), parts.statuses(), enemies, random));
    }

    @Override
    public OwnedMechanics<SniperMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this;
    }

    @Override
    public BuffEmitter emitter() {
        return BuffEmitter.none();
    }

    @Override
    public Optional<PrismMark> prismMark() {
        return Optional.of(PrismMark.SUNDER);
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.SNIPER.displayName();
    }

    /** Whom it may shoot and how it picks. */
    private SniperSpec spec() {
        Viewpoint view = this.site.viewpoint(this.published.stats().rangeReal());
        SniperSpec spec = SniperSpec.from(view);
        return this.published.upgrades().targeting()
                .map(priority -> spec.aimingAt(new SniperAim(priority.selector(this.pickContext(view)), priority.label())))
                .orElse(spec);
    }

    /** The board's scale and what its next shot deals on a crit, before armor and hit bonuses. */
    private PickContext pickContext(Viewpoint view) {
        return new PickContext(view.cellSize(), this.published.stats().critDamage());
    }

    private Optional<EnemyMob> findEnemy(SniperSpec spec) {
        TargetSelector selector = PreferringSelector.priority(spec.aim().selector());
        return selector.selectFrom(spec.reach().matching(this.enemies));
    }

    @Override
    public void act(int gameTime) {
        this.fight.focus.advance();
        this.published.holdFocus(this.steadyAimStacks());
        this.landArrived();
        if (this.fight.clock.isReady()) {
            this.fight.target = this.findEnemy(this.spec());
            this.fight.target.ifPresent(enemy -> this.fire(enemy, this.mechanics.all()));
        }
        this.fight.clock.advance(this.published.stats().attackRate());
        this.site.turn(this.turretAim, this.fight.target);
    }

    @Override
    public void endFight() {
        this.fight = SniperFight.ready();
        this.published.holdFocus(0);
    }

    @Override
    public void takeRestPose() {
        this.turretAim.rest();
    }

    /**
     * One shot: shaped by the owned mechanics and sent on its way, and the wait that follows. Its stats hold the
     * Steady Aim stacks it is fired under; the stacks it builds are in the stats from then on.
     */
    private void fire(EnemyMob target, List<SniperMechanic> owned) {
        List<TowerTerm> rounds = ROUNDS.stream().filter(this.arming::primes).toList();
        TowerStats stats = this.arming.beginShot();
        // After the charge the shot spent, under the stacks it is fired with.
        double firedRate = this.published.stats().attackRate();
        AimLock lock = this.fight.focus.lock(target, this.aimStackCap(), this.aimStacksPerShot());
        this.published.holdFocus(this.steadyAimStacks());
        float rangeShare = (float) (Math.hypot(target.getX() - this.site.centerX(), target.getY() - this.site.centerY())
                / stats.rangeReal());
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.DIRECT, rangeShare, stats, lock.stacks(),
                lock.fresh());
        SniperShot unshaped = SniperShot.of(adjustment.applyTo(stats.attack())).scaledBy(adjustment.damageFactor())
                .withAttackSpeedBonus(adjustment.attackSpeed()).asRounds(rounds);
        if (stats.has(TowerCapability.MAGIC_DAMAGE)) {
            unshaped = unshaped.withType(DamageType.MAGIC);
        }
        ShotChain chain = ShotChain.of(unshaped);
        SniperShot shot = chain.shapedFor(target, owned);
        this.fight.bullets.add(new Fired(new Bullet(shot, stats, target, this.flightFrom(this.site.centerX(), this.site.centerY(), target)),
                chain));
        this.firedAt = OptionalInt.of(this.clock.now());
        // The wait after a shot is the period at the rate it was fired with, its own bonus added; the clock counts it
        // at the rate the stacks it built give, so it is paid as a share of the period at that rate.
        this.fight.clock.spend(this.published.stats().attackRate() / (firedRate + shot.attackSpeedBonus()));
    }

    /** A flight from {@code x, y} to {@code target}, starting now. */
    private ShotFlight flightFrom(double x, double y, EnemyMob target) {
        return ShotFlight.across(this.clock.now(), Math.hypot(target.getX() - x, target.getY() - y),
                BULLET_CELLS_PER_TICK * this.site.cellPixels(), MIN_FLIGHT_TICKS);
    }

    /** Lands every hop and every bullet whose flight ends now. */
    private void landArrived() {
        Arrivals.takeDue(this.fight.hops, hopping -> hopping.hop().bullet().landsAt(), this.clock.now())
                .forEach(hopping -> this.land(hopping.hop().bullet(), hopping.chain()));
        Arrivals.takeDue(this.fight.bullets, fired -> fired.bullet().landsAt(), this.clock.now())
                .forEach(fired -> this.lastShot = Optional.of(this.land(fired.bullet(), fired.chain())));
    }

    /**
     * A bullet or a hop arrives with the stats it was fired with: it hits its target, or is lost when the target is
     * gone; then what landed is settled and reacted to. Tells how it went, for drawing its trace.
     */
    private ShotTrace land(Bullet bullet, ShotChain chain) {
        EnemyMob target = bullet.target();
        if (target.isDead()) {
            return this.traceOf(bullet, false);
        }
        HitResult hit = this.strike(bullet);
        if (hit.dodged()) {
            return this.traceOf(bullet, false);
        }
        boolean critical = this.settle(new ShotResult(target, hit.critical(), target.isDead()),
                new Actions(bullet, hit, chain.landedOn(target)), this.mechanics.all());
        return this.traceOf(bullet, critical);
    }

    /**
     * A shot that landed: the mechanics decide what it counts as, the procs hear of it, then the mechanics react.
     * Tells whether it counted as a crit.
     */
    private boolean settle(ShotResult landed, ShotActions actions, List<SniperMechanic> owned) {
        ShotResult result = landed;
        for (SniperMechanic mechanic : owned) {
            result = mechanic.settle(result, actions);
        }
        this.arming.report(result.target(), HitKind.DIRECT, result.critical(), result.killed());
        for (SniperMechanic mechanic : owned) {
            mechanic.react(result, actions);
        }
        return result.critical();
    }

    private ShotTrace traceOf(Bullet bullet, boolean critical) {
        return new ShotTrace(bullet.target().position(), critical, bullet.shot(), this.clock.now());
    }

    /** The bullet's hit on its target, with the stats it was fired with. */
    private HitResult strike(Bullet bullet) {
        SniperShot shot = bullet.shot().aimed();
        return this.hits.land(bullet.target(), Damage.of(shot.type(), shot.amountOn(bullet.stats().damage())),
                shot.attack());
    }

    public Optional<EnemyMob> getCurrentTarget() {
        return this.fight.target;
    }

    /** The last shot that arrived, for drawing its trace; empty before the first. */
    public Optional<ShotTrace> lastShot() {
        return this.lastShot;
    }

    /** The ticks since its last shot left, while they are within {@code window}. */
    public OptionalInt ticksSinceFired(int gameTime, int window) {
        return MomentMemory.ticksSince(this.firedAt, gameTime, window);
    }

    /** The last enemy an execution killed, for drawing its moment; empty before the first. */
    public Optional<Execution> lastExecution() {
        return this.fight.lastExecution;
    }

    /** Whether the next shot is {@code round}, one of the counted shots its nodes prime. */
    public boolean nextShotIs(TowerTerm round) {
        return this.arming.primes(round);
    }

    /** Whether Frenzy runs now. */
    public boolean frenzied() {
        return this.statuses.holds(TowerTerm.FRENZY);
    }

    /** Whether a mechanic it owns singles out the enemy it aims at now. */
    public boolean huntsItsTarget() {
        return this.fight.target.filter(enemy -> !enemy.isDead())
                .filter(enemy -> this.mechanics.all().stream().anyMatch(mechanic -> mechanic.hunts(enemy)))
                .isPresent();
    }

    /** The bullets on their way, oldest first. */
    public List<Bullet> bulletsInFlight() {
        return this.fight.bullets.stream().map(Fired::bullet).toList();
    }

    /** The ricochets on their way, oldest first. */
    public List<Hop> hopsInFlight() {
        return this.fight.hops.stream().map(Hopping::hop).toList();
    }

    /** How many Steady Aim stacks the next shot has, whichever enemy it hits. */
    public int steadyAimStacks() {
        return Math.min(this.aimStackCap(), this.fight.focus.stacks());
    }

    /**
     * A node that deepens Steady Aim also says what a stack of it then gives in all and how many it holds, the line's
     * whole rhythm rather than the node's own share of it.
     */
    @Override
    public NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        boolean deepens = node.effects().hitBonuses().stream().anyMatch(SniperTower::growsWithSteadyAim)
                || !node.effects().modifiers().get(TowerStat.AIM_STACKS).equals(StatModifier.none());
        if (node.equals(SniperUpgrades.STEADY_AIM) || !deepens) {
            return words;
        }
        List<UpgradeNode> with = SniperUpgrades.TREE.pathTo(node);
        UpgradeState owned = this.published.upgrades();
        for (UpgradeNode added : with) {
            owned = owned.owned().contains(added) ? owned : owned.with(added);
        }
        HitAdjustment perStack = owned.hitBonuses().stream()
                .filter(SniperTower::growsWithSteadyAim).map(HitBonus::adjustment)
                .reduce(HitAdjustment.none(), HitAdjustment::plus);
        int cap = Math.round(this.published.lasting(with).value(TowerStat.AIM_STACKS));
        return words.withTotals(List.of(TermText.of(TowerTerm.STEADY_AIM).plus(" with it: ")
                .plus(perStack.describe()).plus(" per stack, up to " + cap + " stacks")));
    }

    /** Whether its focus is full and a hit bonus beyond Steady Aim's own grows with every stack of it. */
    public boolean keenAtFullFocus() {
        return this.fight.focus.stacks() >= this.aimStackCap()
                && this.published.upgrades().hitBonuses().stream()
                        .anyMatch(bonus -> growsWithSteadyAim(bonus) && !bonus.equals(SniperUpgrades.STEADY_AIM_BONUS));
    }

    private int aimStackCap() {
        return Math.round(this.published.stats().value(TowerStat.AIM_STACKS));
    }

    private int aimStacksPerShot() {
        return Math.round(this.published.stats().value(TowerStat.AIM_STACKS_PER_SHOT));
    }

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    public float getCoolDownFraction() {
        return this.fight.clock.remaining();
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
        return SheetHeading.of("Fires one tracer at a time; it lands a moment after it leaves, and a shot at an enemy "
                + "that dies in flight is lost.", this.spec().aim().label());
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        List<TowerBuffState> states = new ArrayList<>();
        int stacks = this.steadyAimStacks();
        if (stacks > 0) {
            List<TermText> parts = new ArrayList<>(this.published.upgrades().hitBonuses().stream()
                    .filter(SniperTower::growsWithSteadyAim)
                    .map(bonus -> bonus.adjustment().describe())
                    .toList());
            parts.add(TermText.of("up to " + this.aimStackCap() + " stacks"));
            states.add(TowerBuffState.of(TowerTerm.STEADY_AIM, TermText.join("; ", parts)).withStacks(stacks)
                    .withClock(this.fight.focus.ticksUntilFade(), AimFocus.STACK_TICKS));
        }
        this.mechanics.all().forEach(mechanic -> mechanic.condition().ifPresent(states::add));
        return FightReadout.of(states);
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitSniperTower(tower, this);
    }

    /** A bullet on its way, with the shot it starts. */
    private record Fired(Bullet bullet, ShotChain chain) {
    }

    /** A hop on its way, with the shot it belongs to. */
    private record Hopping(Hop hop, ShotChain chain) {
    }

    /** What the mechanics may make this tower do about the bullet or hop that just landed. */
    private final class Actions implements ShotActions {

        private final Bullet landed;
        private final HitResult hit;
        private final ShotChain chain;

        private Actions(Bullet landed, HitResult hit, ShotChain chain) {
            this.landed = landed;
            this.hit = hit;
            this.chain = chain;
        }

        @Override
        public boolean execute(EnemyMob target) {
            AttackProfile finisher = AttackProfile.none().pastArmorAndPlating().asPeriodic();
            SniperTower.this.hits.deal(target, Damage.physical(EXECUTION_DAMAGE), finisher);
            if (target.isDead()) {
                SniperTower.this.fight.lastExecution = Optional.of(new Execution(target.position(),
                        SniperTower.this.clock.now(), target));
            }
            return target.isDead();
        }

        @Override
        public void bleed(EnemyMob target, float sharePerCell, int ticks) {
            int perCell = Math.round(this.hit.credited() * sharePerCell);
            AttackProfile bleed = this.landed.stats().attack().pastArmorAndPlating().asPeriodic();
            SniperTower.this.hits.apply(target, _ -> Effect.bleeding(perCell, ticks,
                    bled -> SniperTower.this.hits.deal(target, bled, bleed)));
        }

        @Override
        public void expose(EnemyMob target, int ticks) {
            SniperTower.this.hits.apply(target, sink -> Effect.exposed(ticks, sink));
        }

        @Override
        public void ricochet(EnemyMob from, float reachCells, int maxHops) {
            float reach = reachCells * SniperTower.this.site.cellPixels();
            List<EnemyMob> others = this.chain.hopTargets(InRangeTargetQuery.visible(from.position(), reach)
                    .matching(SniperTower.this.enemies), maxHops);
            if (others.isEmpty()) {
                return;
            }
            EnemyMob next = others.get(SniperTower.this.random.nextIndex(others.size()));
            SniperShot hop = this.chain.shapedFor(next, SniperTower.this.mechanics.all()).asRounds(List.of());
            SniperTower.this.fight.hops.add(new Hopping(new Hop(from.position(), new Bullet(hop, this.landed.stats(), next,
                    SniperTower.this.flightFrom(from.getX(), from.getY(), next)), this.chain.unshaped().rounds()),
                    this.chain));
        }
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class SniperFight {
        private final AimFocus focus = new AimFocus();
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        private final List<Fired> bullets = new ArrayList<>();
        private final List<Hopping> hops = new ArrayList<>();
        private Optional<EnemyMob> target = Optional.empty();
        private Optional<Execution> lastExecution = Optional.empty();

        static SniperFight ready() {
            return new SniperFight();
        }
    }
}
