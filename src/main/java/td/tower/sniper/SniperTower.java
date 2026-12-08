package td.tower.sniper;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.NodeWords;
import td.tower.PrismMark;
import td.tower.ShotArming;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.TurretAim;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;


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
public final class SniperTower implements TowerKind {

    public static final int PRICE = 25;
    public static final float DAMAGE_POINTS = 20f;
    public static final float RANGE = 3.5f;
    public static final float CRIT_CHANCE = 0f;
    public static final float CRIT_MULTIPLIER = 2f;
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.4;
    /** A shot every 2.5 s. */
    private static final int COOLDOWN_MAX = 49;


    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .withCritChance(CRIT_CHANCE).withCritMultiplier(CRIT_MULTIPLIER)
            .with(TowerStat.AIM_STACKS, 0f).with(TowerStat.AIM_STACKS_PER_SHOT, 0f);

    private final TowerSite site;
    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerStatuses statuses;
    private final TurretAim turretAim;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private final SteadyAim aim;
    private final SniperFlights flights;
    private final SniperRifle rifle;
    private final SniperSights sights;
    private final SniperSheet sheet;
    private SniperFight fight = SniperFight.ready();
    // When the last shot was fired, kept past a wave's end for the look.
    private OptionalInt firedAt = OptionalInt.empty();

    SniperTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
                TowerStatuses statuses, EnemyRegistry enemies, RandomSource random, SteadyAim aim,
                OwnedMechanics<SniperMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.statuses = statuses;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, this.site.restHeading());
        this.aim = aim;
        this.flights = new SniperFlights(site, clock, enemies, random, arming, hits, this.mechanics);
        this.rifle = new SniperRifle(published, arming, this.aim, this.flights, this.mechanics);
        this.sights = new SniperSights(site, published, enemies);
        this.sheet = new SniperSheet(this.aim, this.mechanics, this.sights::spec);
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it shoots at {@code enemies} and rolls on
     * {@code random}.
     */
    public static SniperTower of(TowerParts parts, OwnedMechanics<SniperMechanic> mechanics, EnemyRegistry enemies,
                                 RandomSource random) {
        return new SniperTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(),
                parts.statuses(), enemies, random, new SteadyAim(parts.published(), parts.tree()), mechanics);
    }

    @Override
    public OwnedMechanics<SniperMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this.sheet;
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

    @Override
    public void act(int gameTime) {
        this.aim.advance();
        this.flights.landArrived();
        if (this.fight.clock.isReady()) {
            this.fight.target = this.sights.findEnemy();
            this.fight.target.ifPresent(this::fire);
        }
        this.fight.clock.advance(this.published.stats().attackRate());
        this.site.turn(this.turretAim, this.fight.target);
    }

    @Override
    public void endFight() {
        this.fight = SniperFight.ready();
        this.flights.endFight();
        this.aim.endFight();
    }

    @Override
    public void takeRestPose() {
        this.turretAim.rest();
    }

    /** One shot at {@code target}, and the wait that follows. */
    private void fire(EnemyMob target) {
        double waitRate = this.rifle.fire(target);
        this.firedAt = OptionalInt.of(this.clock.now());
        // The wait after a shot is the period at the rate it was fired with, its own bonus added; the clock counts it
        // at the rate the stacks it built give, so it is paid as a share of the period at that rate.
        this.fight.clock.spend(this.published.stats().attackRate() / waitRate);
    }

    public Optional<EnemyMob> getCurrentTarget() {
        return this.fight.target;
    }

    /** The last shot that arrived, for drawing its trace; empty before the first. */
    public Optional<ShotTrace> lastShot() {
        return this.flights.lastShot();
    }

    /** The ticks since its last shot left, while they are within {@code window}. */
    public OptionalInt ticksSinceFired(int gameTime, int window) {
        return MomentMemory.ticksSince(this.firedAt, gameTime, window);
    }

    /** The last enemy an execution killed, for drawing its moment; empty before the first. */
    public Optional<Execution> lastExecution() {
        return this.flights.lastExecution();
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

    /** How many enemies its execute has killed, while it owns one; empty while it owns none. */
    public OptionalInt executions() {
        return this.executionTally().map(tally -> OptionalInt.of(tally.count())).orElse(OptionalInt.empty());
    }

    /** Whether a crit on the enemy it aims at now would execute it. */
    public boolean targetIsExecutable() {
        return this.executionTally().flatMap(tally -> this.fight.target.filter(tally::canExecute)).isPresent();
    }

    /** The tally of the mechanic it executes by, if it owns one; asked every frame, so walked without a stream. */
    private Optional<ExecutionTally> executionTally() {
        for (SniperMechanic mechanic : this.mechanics.all()) {
            Optional<ExecutionTally> tally = mechanic.executions();
            if (tally.isPresent()) {
                return tally;
            }
        }
        return Optional.empty();
    }

    /** Whether a node it owns makes every so many shots a Fourth Shot. */
    public boolean ownsFourthShot() {
        return this.arming.shotsToward(TowerTerm.FOURTH_SHOT).isPresent();
    }

    /** How many shots it has fired toward its next Fourth Shot; 0 while it owns none. */
    public int fourthShotCount() {
        return this.arming.shotsToward(TowerTerm.FOURTH_SHOT).orElse(0);
    }

    /** The bullets on their way, oldest first. */
    public List<Bullet> bulletsInFlight() {
        return this.flights.bullets();
    }

    /** The ricochets on their way, oldest first. */
    public List<Hop> hopsInFlight() {
        return this.flights.hops();
    }

    /** How many Steady Aim stacks the next shot has, whichever enemy it hits. */
    public int steadyAimStacks() {
        return this.aim.stacks();
    }

    /** How far the Steady Aim stack that fades next is through its wait, from 0 right after a shot to 1 as it fades. */
    public float steadyAimFadeShare() {
        return this.aim.fadeShare();
    }

    /**
     * A node that deepens Steady Aim also says what a stack of it then gives in all and how many it holds, the line's
     * whole rhythm rather than the node's own share of it.
     */
    @Override
    public NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        return this.aim.wordsOf(node, words);
    }

    /** Whether its focus is full and a hit bonus beyond Steady Aim's own grows with every stack of it. */
    public boolean keenAtFullFocus() {
        return this.aim.keenAtFullFocus();
    }

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    public float getCoolDownFraction() {
        return this.fight.clock.remaining();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitSniperTower(tower, this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class SniperFight {
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        private Optional<EnemyMob> target = Optional.empty();

        static SniperFight ready() {
            return new SniperFight();
        }
    }
}
