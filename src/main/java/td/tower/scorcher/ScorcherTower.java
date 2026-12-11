package td.tower.scorcher;

import td.damage.DamageUnits;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.MomentMemory;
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
import td.tower.TowerStats;
import td.tower.TowerVisitor;
import td.tower.TurretAim;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.InWedgeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The Scorcher: a flamethrower that burns oil from a tank. It lights on a full tank with a visible enemy in its cone, streams
 * until the tank is empty or no visible enemy is left in range, and refills whenever it isn't streaming. While it
 * streams, every enemy in its cone takes Flame every tick as fuel for its own burn, hidden ones included; the burn knows
 * nothing of the tower and deals all its fuel. It turns slowly toward the nearest visible enemy and keeps it the whole
 * stream while it lives and stays in range, pouring on as it turns to the next. It never deals a hit: its burns credit it as periodic damage, and nothing it pours crits.
 * <p>
 * What each owned node does lives in its data or in a {@link ScorcherMechanic}: the tower reads one spec from them every
 * tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ScorcherTower implements TowerKind {

    public static final int PRICE = 20;
    /** Fuel a second, in points. */
    public static final float FLAME_POINTS = 14f;
    public static final float RANGE = 2.2f;

    private static final float CONE_DEGREES = 60f;
    private static final float OIL_TANK = 60f;
    private static final float OIL_USE_PER_SECOND = 40f;
    private static final float OIL_REFILL_PER_SECOND = 40f;
    private static final double MAX_TURN_RADIANS_PER_TICK = 2.0 / TickRate.TICKS_PER_SECOND;
    public static final TowerBaseStats BASE = new TowerBaseStats(FLAME_POINTS, RANGE, 0)
            .with(TowerStat.CONE_WIDTH, (float) Math.toRadians(CONE_DEGREES))
            .with(TowerStat.OIL_TANK, OIL_TANK).with(TowerStat.OIL_USE, OIL_USE_PER_SECOND)
            .with(TowerStat.OIL_REFILL, OIL_REFILL_PER_SECOND);

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final TurretAim turretAim;
    private final OwnedMechanics<ScorcherMechanic> mechanics;
    private final ScorcherSheet sheet = new ScorcherSheet(TowerFactory.Type.SCORCHER.displayName());
    private final TargetSelector nearest;
    /** The most its tank can hold with every upgrade. */
    private final float mostOil;
    private ScorcherFight fight = ScorcherFight.ready();
    // What the last stream was, kept past a wave's end: the look reads it until the next stream.
    private TowerStats streamStats;
    private OptionalInt streamEndedAt = OptionalInt.empty();

    ScorcherTower(TowerSite site, TowerStatPublisher published, ShotArming arming, TowerHits hits, EnemyRegistry enemies,
                  float mostOil, OwnedMechanics<ScorcherMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.touch = new FlameTouch(hits, published);
        this.enemies = enemies;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, site.restHeading());
        this.nearest = PreferringSelector.priority(new NearestSelector(site.centerX(), site.centerY()));
        this.streamStats = published.stats();
        this.mostOil = mostOil;
    }

    /** Its behaviour from {@code parts}, holding {@code mechanics}: it pours into {@code enemies}. */
    public static ScorcherTower of(TowerParts parts, OwnedMechanics<ScorcherMechanic> mechanics,
                                   EnemyRegistry enemies) {
        return new ScorcherTower(parts.site(), parts.published(), parts.arming(), parts.hits(), enemies,
                OIL_TANK + parts.mostUpgrades(TowerStat.OIL_TANK), mechanics);
    }

    @Override
    public OwnedMechanics<ScorcherMechanic> ownedMechanics() {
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
        return Optional.of(PrismMark.SINGE);
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.SCORCHER.displayName();
    }

    /** Whether a range upgrade carries it past its base range, which a longer nozzle shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /** Whether its cone is wider than its base cone, which a wide nozzle shows. */
    public boolean wideNozzle() {
        return this.published.stats().value(TowerStat.CONE_WIDTH) > BASE.value(TowerStat.CONE_WIDTH);
    }

    /** Which Burning pick it owns, or none. */
    public BurningPick burningPick() {
        return this.spec(this.mechanics.all()).burningPick();
    }

    /** Whom it aims at and what it pours, as the mechanics in {@code owned} make it. */
    private ScorcherSpec spec(List<ScorcherMechanic> owned) {
        ScorcherSpec spec = ScorcherSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (ScorcherMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    @Override
    public void settle(int gameTime) {
        // Its stream lands as it pours.
    }

    @Override
    public void standFrozen(int gameTime) {
        this.fight.caught.clear();
        if (this.fight.streaming) {
            this.endStream(gameTime);
        }
    }

    @Override
    public void act(int gameTime) {
        ScorcherSpec spec = this.spec(this.mechanics.all());
        List<EnemyMob> inRange = spec.reach().matching(this.enemies);
        this.fight.caught.clear();
        if (this.fight.streaming && inRange.isEmpty()) {
            this.endStream(gameTime);
        }
        if (this.fight.streaming && this.fight.target.filter(inRange::contains).isEmpty()) {
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        this.site.turn(this.turretAim, this.fight.streaming ? this.fight.target : this.nearest.selectFrom(inRange));
        if (!this.fight.streaming && this.fight.oil.isFull() && this.anyInCone(inRange)) {
            this.streamStats = this.arming.beginShot();
            this.fight.streaming = true;
            this.fight.streamTicks = 0;
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        TowerStats stats = this.published.stats();
        float capacity = stats.value(TowerStat.OIL_TANK);
        if (this.fight.streaming) {
            double wanted = this.streamStats.value(TowerStat.OIL_USE) / TickRate.TICKS_PER_SECOND;
            this.pour(spec, this.fight.oil.draw(wanted, capacity));
            this.fight.streamTicks++;
            if (this.fight.oil.isEmpty()) {
                this.endStream(gameTime);
            }
        } else {
            this.fight.oil.refill(this.refillPerSecond(stats) / TickRate.TICKS_PER_SECOND, capacity);
        }
    }

    private void endStream(int gameTime) {
        this.fight.streaming = false;
        this.fight.target = Optional.empty();
        this.streamEndedAt = OptionalInt.of(gameTime);
    }

    /**
     * One tick of the stream, {@code share} of it left in the tank: Flame into every enemy in the cone, this Scorcher's share of Singe with it once it has the
     * Singe, more Flame in each band that holds it, and on each whole second of the stream a hot burn's Heatstroke.
     */
    private void pour(ScorcherSpec spec, float share) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        float perTick = share * this.streamStats.damage() / TickRate.TICKS_PER_SECOND;
        boolean checksHeat = spec.heatstroke() && this.fight.streamTicks % Math.round(TickRate.TICKS_PER_SECOND) == 0;
        int x = this.site.centerX();
        int y = this.site.centerY();
        for (EnemyMob enemy : new InWedgeTargetQuery(x, y, heading, halfWidth)
                .and(InRangeTargetQuery.everyone(x, y, this.published.stats().rangeReal()))
                .matching(this.enemies)) {
            double off = this.offAxis(enemy, heading);
            boolean inCore = spec.core().moreAt(off, halfWidth) > 0f;
            float fed = this.touch.on(enemy, perTick * spec.flameAt(off, halfWidth), spec, checksHeat);
            this.fight.caught.add(new Caught(enemy, DamageUnits.inPoints(fed) * TickRate.TICKS_PER_SECOND, inCore));
        }
    }

    private boolean anyInCone(List<EnemyMob> enemies) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        return enemies.stream().anyMatch(enemy -> this.offAxis(enemy, heading) <= halfWidth);
    }

    /** How far {@code enemy}'s bearing is from {@code heading}, in radians. */
    private double offAxis(EnemyMob enemy, double heading) {
        double off = Math.abs(this.site.bearingTo(enemy) - heading) % (2 * Math.PI);
        return off > Math.PI ? 2 * Math.PI - off : off;
    }

    @Override
    public void endFight() {
        this.fight = ScorcherFight.ready();
    }

    @Override
    public void takeRestPose() {
        this.turretAim.rest();
    }

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    public double halfWidthRadians() {
        return this.published.stats().value(TowerStat.CONE_WIDTH) / 2;
    }

    /** Whether it is streaming now. */
    public boolean isStreaming() {
        return this.fight.streaming;
    }

    /** The fuel its stream pours a second, in points, outside its bands. */
    public float fuelPerSecond() {
        return DamageUnits.inPoints(this.streamStats.damage());
    }

    /** Each enemy the cone fed this tick, in the order it fed them. */
    public List<Caught> caught() {
        return List.copyOf(this.fight.caught);
    }

    /** The ticks since its last stream ended, while they are within {@code window}. */
    public OptionalInt ticksSinceStreamEnded(int gameTime, int window) {
        return MomentMemory.ticksSince(this.streamEndedAt, gameTime, window);
    }

    /** How full its tank is now. Game loop only. */
    public OilLevel oil() {
        TowerStats stats = this.published.stats();
        float capacity = stats.value(TowerStat.OIL_TANK);
        float perSecond = 0f;
        if (this.fight.streaming) {
            perSecond = -this.streamStats.value(TowerStat.OIL_USE);
        } else if (!this.fight.oil.isFull()) {
            perSecond = this.refillPerSecond(stats);
        }
        return new OilLevel(this.fight.oil.held(capacity), capacity, Math.max(capacity, this.mostOil), perSecond);
    }

    private float refillPerSecond(TowerStats stats) {
        return (float) (stats.value(TowerStat.OIL_REFILL) * stats.attackRate());
    }

    /** How full {@code tower}'s tank is now, when it is a Scorcher. Game loop only. */
    public static Optional<OilLevel> oilOf(Tower tower) {
        return TowerVisitor.scorcherOf(tower).map(ScorcherTower::oil);
    }

    /** Whether an enemy it may aim at stands in its range. Game loop only. */
    public boolean seesAnEnemy() {
        return InRangeTargetQuery.visible(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal())
                .anyIn(this.enemies);
    }

    /** What its stream looks like now, as its nodes shape it. */
    public StreamLook streamLook() {
        ScorcherSpec spec = this.spec(this.mechanics.all());
        return new StreamLook(spec.soulfire(), spec.dragonsBreath(), spec.core(), spec.middle());
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitScorcherTower(tower, this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class ScorcherFight {
        /** Each enemy the cone fed this tick and what it was fed, for the look. */
        private final List<Caught> caught = new ArrayList<>();
        private final OilTank oil = OilTank.full();
        private boolean streaming;
        /** How many ticks the stream has poured. */
        private int streamTicks;
        private Optional<EnemyMob> target = Optional.empty();

        static ScorcherFight ready() {
            return new ScorcherFight();
        }
    }
}
