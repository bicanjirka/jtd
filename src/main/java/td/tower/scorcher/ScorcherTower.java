package td.tower.scorcher;

import td.damage.DamageUnits;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.MomentMemory;
import td.tower.PrismMark;
import td.tower.ShatterMark;
import td.tower.ShotArming;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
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
 * The Scorcher: a flamethrower that burns the fuel in its tank. It lights on a full tank with a visible enemy in its cone, streams
 * until the tank is empty or no visible enemy is left in range, and refills whenever it isn't streaming. While it
 * streams, every enemy in its cone takes Flame every tick as fuel for its own burn, hidden ones included; the burn knows
 * nothing of the tower and deals all its fuel; a fuel that feeds no burn gives a cold pulse instead. It turns slowly toward the nearest visible enemy and keeps it the whole
 * stream while it lives and stays in range, pouring on as it turns to the next. It never deals a hit: its burns credit it as periodic damage, and nothing it pours crits.
 * <p>
 * What each owned node does lives in its data or in a {@link ScorcherMechanic}: the tower reads one spec from them every
 * tick. What its fire leaves once it is over (a pool that passes on, a burning line, ice that bursts) and the captives
 * Unchained breaks loose go on while it is frozen.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ScorcherTower implements TowerKind {

    public static final int PRICE = 20;
    /** Fuel a second, in points. */
    private static final float FLAME_POINTS = 14f;
    public static final float RANGE = 2.2f;

    private static final float CONE_DEGREES = 60f;
    /** The tank is the tower's; its flow and refill are the starting fuel's, which a captive's node changes. */
    private static final float TANK = 60f;
    private static final float FLOW_PER_SECOND = 40f;
    private static final float REFILL_PER_SECOND = 40f;
    private static final double MAX_TURN_RADIANS_PER_TICK = 2.0 / TickRate.TICKS_PER_SECOND;
    public static final TowerBaseStats BASE = new TowerBaseStats(FLAME_POINTS, RANGE, 0)
            .with(TowerStat.CONE_WIDTH, (float) Math.toRadians(CONE_DEGREES))
            .with(TowerStat.TANK, TANK).with(TowerStat.FLOW, FLOW_PER_SECOND)
            .with(TowerStat.REFILL, REFILL_PER_SECOND).with(TowerStat.SHATTER_DAMAGE, 0f);

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final LingeringFire lingering;
    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final TurretAim turretAim;
    private final OwnedMechanics<ScorcherMechanic> mechanics;
    private final ScorcherSheet sheet = new ScorcherSheet();
    private final TargetSelector nearest;
    /** The most its tank can hold with every upgrade. */
    private final float mostTank;
    private ScorcherFight fight = ScorcherFight.ready();
    /** The spec its nodes made last, with the mechanics and the range it was made from. */
    private ScorcherSpec built;
    private List<ScorcherMechanic> builtFrom = List.of();
    private float builtOn = Float.NaN;
    /** What its nodes make it this turn, read once as the turn starts. */
    private ScorcherSpec turn;
    /** Whether it owns a captive that breaks loose, read with {@link #turn}. */
    private boolean unchained;
    // What the last stream was, kept past a wave's end: the look reads it until the next stream.
    private TowerStats streamStats;
    private OptionalInt streamEndedAt = OptionalInt.empty();

    ScorcherTower(TowerSite site, TowerStatPublisher published, ShotArming arming, LingeringFire lingering,
                  EnemyRegistry enemies, float mostTank, OwnedMechanics<ScorcherMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.lingering = lingering;
        this.touch = lingering.touch();
        this.enemies = enemies;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, site.restHeading());
        this.nearest = PreferringSelector.priority(new NearestSelector(site.centerX(), site.centerY()));
        this.streamStats = published.stats();
        this.mostTank = mostTank;
        this.turn = this.spec(mechanics.all());
    }

    /** Its behaviour from {@code parts}, holding {@code mechanics}: it pours into {@code enemies}, its fire lingering. */
    public static ScorcherTower of(TowerParts parts, OwnedMechanics<ScorcherMechanic> mechanics,
                                   EnemyRegistry enemies, LingeringFire lingering) {
        return new ScorcherTower(parts.site(), parts.published(), parts.arming(), lingering, enemies,
                TANK + parts.mostUpgrades(TowerStat.TANK), mechanics);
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
    public boolean aimsSingleShots() {
        return false;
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

    /** How far its captive's Strain is toward breaking loose, 0 to 1; 0 with no captive or no Unchained. */
    public float strainShare() {
        return (float) this.mechanics.all().stream().map(ScorcherMechanic::ability).flatMap(Optional::stream)
                .mapToDouble(charge -> charge.state().bar().readyShare()).max().orElse(0);
    }

    /** What its captive's follow-up adds to its stream, or none. */
    public CaptiveFollowUp followUp() {
        return this.spec(this.mechanics.all()).followUp();
    }

    /**
     * Whom it aims at and what it pours, as the mechanics in {@code owned} make it: built again only once they or its
     * range change, since a spec is only its nodes' data on its range.
     */
    private ScorcherSpec spec(List<ScorcherMechanic> owned) {
        float range = this.published.stats().rangeReal();
        if (owned == this.builtFrom && range == this.builtOn) {
            return this.built;
        }
        ScorcherSpec spec = ScorcherSpec.from(this.site.viewpoint(range));
        for (ScorcherMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        this.builtFrom = owned;
        this.builtOn = range;
        this.built = spec;
        return spec;
    }

    /** Its stream lands as it pours; what its fire left and its loose captives go on, frozen or not. */
    @Override
    public void settle(int gameTime) {
        List<ScorcherMechanic> owned = this.mechanics.all();
        this.turn = this.spec(owned);
        boolean breaksLoose = false;
        for (ScorcherMechanic mechanic : owned) {
            mechanic.serve(this.turn.fuel());
            breaksLoose |= mechanic.breaksLoose();
        }
        this.unchained = breaksLoose;
        this.lingering.settle(this.turn, gameTime);
    }

    @Override
    public void standDown(int gameTime) {
        this.fight.caught.clear();
        if (this.fight.streaming) {
            this.endStream(gameTime, this.turn);
        }
    }

    @Override
    public void act(int gameTime) {
        ScorcherSpec spec = this.turn;
        List<EnemyMob> inRange = spec.reach().matching(this.enemies);
        this.fight.caught.clear();
        boolean holding = this.fight.streaming
                && this.fight.stretch.follow(spec.hold(), this.fight.target, spec.reach(), inRange,
                        this.enemies);
        if (this.fight.streaming && inRange.isEmpty() && !holding) {
            this.endStream(gameTime, spec);
        }
        if (this.fight.streaming && !holding && this.fight.target.filter(inRange::contains).isEmpty()) {
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        this.site.turn(this.turretAim, this.fight.streaming ? this.fight.target : this.nearest.selectFrom(inRange));
        if (!this.fight.streaming && this.fight.tank.isFull() && this.anyInCone(inRange)) {
            this.streamStats = this.arming.beginShot();
            this.fight.streaming = true;
            this.fight.streamTicks = 0;
            this.fight.pulseFuel = 0f;
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        TowerStats stats = this.published.stats();
        float capacity = stats.value(TowerStat.TANK);
        if (this.fight.streaming) {
            double wanted = this.streamStats.value(TowerStat.FLOW) / TickRate.TICKS_PER_SECOND;
            float share = this.fight.tank.draw(wanted, capacity);
            this.pour(spec, share);
            if (this.unchained) {
                this.burned((float) (share * wanted));
            }
            this.fight.streamTicks++;
            if (spec.fuel().pulsesCold() && FlameTouch.pulsesOn(this.fight.streamTicks, this.fight.tank.isEmpty())) {
                this.pulse(spec);
            }
            if (this.fight.tank.isEmpty()) {
                this.endStream(gameTime, spec);
            }
        } else {
            this.fight.tank.refill(this.refillPerSecond(stats) / TickRate.TICKS_PER_SECOND, capacity);
        }
        if (this.unchained) {
            this.lingering.castReady(this.mechanics.all(), spec, stats);
        }
    }

    /** The stream drew {@code fuel} from the tank: what each ability it owns earns by it. */
    private void burned(float fuel) {
        for (ScorcherMechanic mechanic : this.mechanics.all()) {
            mechanic.burned(fuel);
        }
    }

    /** Its stream ends: with a burning line, the line it lay on, out to its reach now, burns on. */
    private void endStream(int gameTime, ScorcherSpec spec) {
        this.lingering.breathEnded(spec, this.turretAim.currentRadians(), this.streamReach());
        this.fight.streaming = false;
        this.fight.target = Optional.empty();
        this.fight.stretch.snapBack();
        this.streamEndedAt = OptionalInt.of(gameTime);
    }

    /**
     * One tick of the stream, {@code share} of it left in the tank: this Scorcher's share of Singe on every enemy in the
     * cone once it has the Singe, and a fuel that feeds a pool pours Flame into each, more in each band that holds it,
     * with on each whole second of the stream a hot pool's Daze. A fuel that feeds none keeps what it poured for its
     * next cold pulse.
     */
    private void pour(ScorcherSpec spec, float share) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        float reach = this.streamReach();
        float perTick = share * this.streamStats.damage() / TickRate.TICKS_PER_SECOND;
        if (spec.fuel().pulsesCold()) {
            this.fight.pulseFuel += perTick;
            this.inCone(heading, halfWidth, reach).forEach(enemy -> this.touch.singe(enemy, spec));
            return;
        }
        boolean checksHeat = FlameTouch.checksHeatOn(this.fight.streamTicks);
        for (EnemyMob enemy : this.inCone(heading, halfWidth, reach)) {
            double off = this.offAxis(enemy, heading);
            float fed = this.touch.on(enemy, perTick * spec.flameAt(off, halfWidth), spec, checksHeat);
            this.fight.caught.add(new Caught(enemy, DamageUnits.inPoints(fed) * TickRate.TICKS_PER_SECOND));
        }
    }

    /** A cold pulse on every enemy in the cone: what the stream poured since the last, more in each band that holds it. */
    private void pulse(ScorcherSpec spec) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        float fuel = this.fight.pulseFuel;
        this.fight.pulseFuel = 0f;
        for (EnemyMob enemy : this.inCone(heading, halfWidth, this.streamReach())) {
            this.touch.pulse(enemy, fuel * spec.flameAt(this.offAxis(enemy, heading), halfWidth), spec,
                    this.streamStats);
        }
    }

    /** Every enemy in its cone now, out to {@code reach}, hidden ones too. */
    private List<EnemyMob> inCone(double heading, double halfWidth, float reach) {
        int x = this.site.centerX();
        int y = this.site.centerY();
        return new InWedgeTargetQuery(x, y, heading, halfWidth)
                .and(InRangeTargetQuery.everyone(x, y, reach))
                .matching(this.enemies);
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
        this.lingering.endFight();
    }

    @Override
    public void takeRestPose() {
        this.turretAim.rest();
    }

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    /** Half its cone's width now, narrower while its breath stretches after its prey. */
    private double halfWidthRadians() {
        return this.published.stats().value(TowerStat.CONE_WIDTH) / 2 * this.fight.stretch.widthTimes();
    }

    /** How far its stream reaches now, in pixels: its range, further while its breath stretches after its prey. */
    public float streamReach() {
        return this.published.stats().rangeReal() * this.fight.stretch.reachTimes();
    }

    /** Whether it is streaming now. */
    public boolean isStreaming() {
        return this.fight.streaming;
    }

    /** How far its stream shows, in pixels: its reach, or while it streams none the reach its last one ended with. */
    public float shownReach() {
        return this.published.stats().rangeReal() * this.fight.stretch.shownReachTimes(this.fight.streaming);
    }

    /** Half the width its stream shows, or its last one ended with. */
    public double shownHalfWidthRadians() {
        return this.published.stats().value(TowerStat.CONE_WIDTH) / 2 * this.fight.stretch.shownWidthTimes(this.fight.streaming);
    }

    /** How many ticks its stream has poured, or its last one while it streams none. */
    public int streamTicks() {
        return this.fight.streamTicks;
    }

    /** Each enemy the cone fed this tick and how hard it burns it, in the order it fed them. */
    public List<Caught> caught() {
        return List.copyOf(this.fight.caught);
    }

    /** The ticks since its last stream ended, while they are within {@code window}. */
    public OptionalInt ticksSinceStreamEnded(int gameTime, int window) {
        return MomentMemory.ticksSince(this.streamEndedAt, gameTime, window);
    }

    /** How full its tank is now, and with what. Game loop only. */
    public TankLevel tank() {
        TowerStats stats = this.published.stats();
        float capacity = stats.value(TowerStat.TANK);
        float perSecond = 0f;
        if (this.fight.streaming) {
            perSecond = -this.streamStats.value(TowerStat.FLOW);
        } else if (!this.fight.tank.isFull()) {
            perSecond = this.refillPerSecond(stats);
        }
        return TankLevel.of(this.fight.tank.held(capacity), capacity, Math.max(capacity, this.mostTank), perSecond)
                .withFuel(this.spec(this.mechanics.all()).fuel().term());
    }

    private float refillPerSecond(TowerStats stats) {
        return (float) (stats.value(TowerStat.REFILL) * stats.attackRate());
    }

    /** How full {@code tower}'s tank is now, when it is a Scorcher. Game loop only. */
    public static Optional<TankLevel> tankOf(Tower tower) {
        return TowerVisitor.scorcherOf(tower).map(ScorcherTower::tank);
    }

    /** Whether an enemy it may aim at stands in its range. Game loop only. */
    public boolean seesAnEnemy() {
        return InRangeTargetQuery.visible(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal())
                .anyIn(this.enemies);
    }

    /** The ice its frost made that burst lately, for the shards the board draws. */
    public List<ShatterMark> shatterMarks() {
        return this.lingering.shatterMarks();
    }

    /** The pools its Possession passed on lately, for the leaps the board draws. */
    public List<PossessionLeap> possessionLeaps() {
        return this.lingering.possessionLeaps();
    }

    /** Every captive it has broken loose that is loose now. */
    public List<LooseMark> looseCaptives() {
        return this.lingering.looseCaptives();
    }

    /** Every captive whose time loose was over lately, for the moment the board ends it with. */
    public List<SpentCaptive> spentCaptives() {
        return this.lingering.spentCaptives();
    }

    /** What its stream looks like now, as its nodes shape it. */
    public StreamLook streamLook() {
        ScorcherSpec spec = this.spec(this.mechanics.all());
        return new StreamLook(spec.fuel(), spec.core(), spec.middle());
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
        private final Tank tank = Tank.full();
        private boolean streaming;
        /** How many ticks the stream has poured. */
        private int streamTicks;
        /** What a cold stream has poured since its last pulse, in damage units. */
        private float pulseFuel;
        /** How far its breath has stretched after the enemy it holds. */
        private final PreyStretch stretch = new PreyStretch();
        private Optional<EnemyMob> target = Optional.empty();

        static ScorcherFight ready() {
            return new ScorcherFight();
        }
    }
}
