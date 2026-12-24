package td.tower.sniper;

import td.enemy.CastWatch;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.NodeWords;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerVisitor;
import td.tower.TurretAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Map;
import java.util.Optional;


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
    private final TowerStatPublisher published;
    private final TurretAim turretAim;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private final SteadyAim aim;
    private final SniperFlights flights;
    private final SniperRifle rifle;
    private final SniperSpells spells;
    private final SniperSpellCaster caster;
    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<SpellCaster> offered;
    private final SniperChase chase;
    private final SniperSheet sheet;
    private final SniperTells tells;
    private FireClock fireClock = new FireClock(COOLDOWN_MAX);

    SniperTower(TowerSite site, TowerStatPublisher published, OwnedMechanics<SniperMechanic> mechanics,
                SteadyAim aim, SniperFlights flights, SniperRifle rifle, SniperSpells spells,
                SniperSpellCaster caster, SniperChase chase, SniperSheet sheet, SniperTells tells) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, this.site.restHeading());
        this.aim = aim;
        this.flights = flights;
        this.rifle = rifle;
        this.spells = spells;
        this.caster = caster;
        this.offered = Optional.of(this.caster);
        this.chase = chase;
        this.sheet = sheet;
        this.tells = tells;
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics} and showing the barrel {@code barrels} names for the
     * node it bought: it shoots at {@code enemies}, breaks what {@code casts} watches, and rolls on {@code random}.
     */
    public static SniperTower of(TowerParts parts, OwnedMechanics<SniperMechanic> mechanics,
                                 Map<String, BarrelKind> barrels, EnemyRegistry enemies, CastWatch casts, RandomSource random) {
        SteadyAim aim = new SteadyAim(parts.published(), parts.tree());
        SniperFlights flights = new SniperFlights(parts.site(), parts.clock(), enemies, random, parts.arming(),
                parts.hits(), mechanics, parts.abilityBars());
        SniperRifle rifle = new SniperRifle(parts.published(), parts.arming(), aim, flights, mechanics);
        SniperSights sights = new SniperSights(parts.site(), parts.published(), enemies);
        SniperSpells spells = new SniperSpells(parts.site(), parts.abilityBars(), parts.clock(), casts, sights,
                rifle);
        SniperChase chase = new SniperChase(sights, mechanics);
        return new SniperTower(parts.site(), parts.published(), mechanics, aim, flights, rifle, spells,
                new SniperSpellCaster(mechanics, spells, sights, parts.site()), chase, new SniperSheet(aim, mechanics, sights::spec),
                new SniperTells(parts.arming(), parts.statuses(), mechanics, chase::target,
                        () -> BarrelKind.of(parts.published().upgrades().owned(), barrels)));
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
    public boolean aimsSingleShots() {
        return true;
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
    public void settle(int gameTime) {
        this.flights.landArrived();
    }

    @Override
    public void act(int gameTime) {
        this.aim.advance();
        this.spells.castReady(this.mechanics.all());
        this.spells.continueAim();
        Optional<EnemyMob> aimed = this.spells.aimedAt();
        if (aimed.isPresent()) {
            // The rifle falls silent while a spell takes aim; its reload goes on.
            this.site.turn(this.turretAim, aimed);
            this.fireClock.advance(this.published.stats().attackRate());
            return;
        }
        this.chase.loseOutOfSight();
        boolean ready = this.fireClock.isReady();
        Optional<EnemyMob> target = this.chase.aim(ready);
        this.site.turn(this.turretAim, target);
        if (ready) {
            target.filter(enemy -> this.site.faces(this.turretAim, enemy)).ifPresent(this::fire);
        }
        this.fireClock.advance(this.published.stats().attackRate());
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.caster.owned() ? this.offered : Optional.empty();
    }

    @Override
    public void standDown(int gameTime) {
        // A bullet is on its way, but an aim breaks and a pursuit ends.
        this.spells.breakAim();
        this.chase.letGo();
    }

    @Override
    public void endFight() {
        this.fireClock = new FireClock(COOLDOWN_MAX);
        this.chase.endFight();
        this.flights.endFight();
        this.aim.endFight();
        this.spells.breakAim();
    }

    @Override
    public void takeRestPose() {
        this.turretAim.rest();
    }

    /** One shot at {@code target}, and the wait that follows; the last shot of a pursuit ends it. */
    private void fire(EnemyMob target) {
        double waitRate = this.rifle.fire(target);
        this.chase.fired();
        // The wait after a shot is the period at the rate it was fired with, its own bonus added; the clock counts it
        // at the rate the stacks it built give, so it is paid as a share of the period at that rate.
        this.fireClock.spend(this.published.stats().attackRate() / waitRate);
    }

    public Optional<EnemyMob> getCurrentTarget() {
        return this.chase.target();
    }

    /** The enemy it pursues past its range, while it does. */
    public Optional<EnemyMob> pursued() {
        return this.chase.pursued();
    }

    /** The enemy a Long Shot aims at, while one does. */
    public Optional<EnemyMob> longShotAim() {
        return this.spells.aimedAt();
    }

    /** The shots and hops that arrived in the last moments, for drawing their traces, the newest last. */
    public List<ShotTrace> recentShots() {
        return this.flights.recentShots();
    }

    /** How near its line a Long Shot strikes, in cells; 0 while it owns none. */
    public float longShotReachCells() {
        return this.caster.reachCells();
    }

    /** The enemies executed in the last moments, for drawing, the newest last. */
    public List<Execution> recentExecutions() {
        return this.flights.recentExecutions();
    }

    /** What it shows of its next shot and of the enemy it aims at. */
    public SniperTells tells() {
        return this.tells;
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

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    public float getCoolDownFraction() {
        return this.fireClock.remaining();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitSniperTower(tower, this);
    }
}
