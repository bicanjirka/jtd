package td.tower.scorcher;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.FireClock;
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
 * The Scorcher: a flamethrower that streams, then reloads. While it streams, every enemy in its cone takes Flame
 * every tick as fuel for its own burn, hidden ones included; the burn knows nothing of the tower and deals all its
 * fuel. It aims at the nearest visible enemy and keeps it the whole stream while it lives and stays in range. It never
 * deals a hit: its burns credit it as periodic damage, and nothing it pours crits.
 * <p>
 * What each owned node does lives in its data or in a {@link ScorcherMechanic}: the tower reads one spec from them every
 * tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ScorcherTower implements TowerKind {

    public static final int PRICE = 20;
    /** Fuel a second, in points. */
    public static final float FLAME_POINTS = 21f;
    public static final float RANGE = 2.2f;


    private static final float CONE_DEGREES = 60f;
    private static final int STREAM_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final int RELOAD_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    /** The reload is paid on the fire clock in periods of this many ticks, so attack speed shortens it alone. */
    private static final int RELOAD_PERIOD_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.3;
    public static final TowerBaseStats BASE = new TowerBaseStats(FLAME_POINTS, RANGE, 0)
            .with(TowerStat.CONE_WIDTH, (float) Math.toRadians(CONE_DEGREES))
            .with(TowerStat.STREAM, STREAM_TICKS).with(TowerStat.RELOAD, RELOAD_TICKS);

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final EnemyRegistry enemies;
    private final TurretAim turretAim;
    private final OwnedMechanics<ScorcherMechanic> mechanics;
    private final ScorcherSheet sheet = new ScorcherSheet(TowerFactory.Type.SCORCHER.displayName());
    private final TargetSelector nearest;
    private ScorcherFight fight = ScorcherFight.ready();
    // What the last stream was, kept past a wave's end: the reload bar and the look read it until the next stream.
    private TowerStats streamStats;
    private OptionalInt streamEndedAt = OptionalInt.empty();

    ScorcherTower(TowerSite site, TowerStatPublisher published, ShotArming arming, TowerHits hits, EnemyRegistry enemies,
                  OwnedMechanics<ScorcherMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.enemies = enemies;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, site.restHeading());
        this.nearest = PreferringSelector.priority(new NearestSelector(site.centerX(), site.centerY()));
        this.streamStats = published.stats();
    }

    /** Its behaviour from {@code parts}, holding {@code mechanics}: it pours into {@code enemies}. */
    public static ScorcherTower of(TowerParts parts, OwnedMechanics<ScorcherMechanic> mechanics,
                                   EnemyRegistry enemies) {
        return new ScorcherTower(parts.site(), parts.published(), parts.arming(), parts.hits(), enemies, mechanics);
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
    public void act(int gameTime) {
        ScorcherSpec spec = this.spec(this.mechanics.all());
        List<EnemyMob> inRange = spec.reach().matching(this.enemies);
        this.fight.caught.clear();
        if (this.fight.streamLeft == 0 && this.fight.clock.isReady() && !inRange.isEmpty()) {
            this.streamStats = this.arming.beginShot();
            this.fight.streamLeft = Math.max(1, Math.round(this.streamStats.value(TowerStat.STREAM)));
            this.fight.target = Optional.empty();
        }
        if (this.fight.streamLeft > 0 && this.fight.target.filter(inRange::contains).isEmpty()) {
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        this.site.turn(this.turretAim, this.fight.streamLeft > 0 ? this.fight.target : this.nearest.selectFrom(inRange));
        if (this.fight.streamLeft > 0) {
            this.pour(spec);
            this.fight.streamLeft--;
            if (this.fight.streamLeft == 0) {
                this.streamEndedAt = OptionalInt.of(gameTime);
                this.fight.clock.spend(this.streamStats.value(TowerStat.RELOAD) / RELOAD_PERIOD_TICKS);
                this.fight.target = Optional.empty();
            }
        } else {
            this.fight.clock.advance(this.published.stats().attackRate());
        }
    }

    /**
     * One tick of the stream: Flame into every enemy in the cone, this Scorcher's share of Singe with it once it has the
     * Singe, more Flame in each band that holds it, and on each whole second of the stream a hot burn's Heatstroke.
     */
    private void pour(ScorcherSpec spec) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        float perTick = this.streamStats.damage() / TickRate.TICKS_PER_SECOND;
        float hot = DamageUnits.ofPoints(HeatstrokeMechanic.HOT_FUEL_POINTS);
        int elapsed = Math.round(this.streamStats.value(TowerStat.STREAM)) - this.fight.streamLeft;
        boolean checksHeat = spec.heatstroke() && elapsed % Math.round(TickRate.TICKS_PER_SECOND) == 0;
        int x = this.site.centerX();
        int y = this.site.centerY();
        for (EnemyMob enemy : new InWedgeTargetQuery(x, y, heading, halfWidth)
                .and(InRangeTargetQuery.everyone(x, y, this.published.stats().rangeReal()))
                .matching(this.enemies)) {
            double off = this.offAxis(enemy, heading);
            boolean inCore = spec.core().moreAt(off, halfWidth) > 0f;
            float fed = this.feed(enemy, perTick * spec.flameAt(off, halfWidth), spec);
            this.fight.caught.add(new Caught(enemy, DamageUnits.inPoints(fed) * TickRate.TICKS_PER_SECOND, inCore));
            if (spec.singe()) {
                this.hits.apply(enemy, sink -> Effect.singed(SingeMechanic.LINGER_TICKS, sink));
            }
            if (checksHeat && fuelOf(enemy, spec.fire()) >= hot) {
                this.hits.apply(enemy, sink -> Effect.dazed(HeatstrokeMechanic.DAZE_TICKS, sink));
            }
        }
    }

    /** {@code fuel} damage units into {@code enemy}'s pool, as Thermal Shock and Meltdown make it; what it poured. */
    private float feed(EnemyMob enemy, float fuel, ScorcherSpec spec) {
        boolean held = enemy.hasEffect(EffectKind.CHILL) || enemy.hasEffect(EffectKind.FREEZE);
        float amount = fuel * (held ? spec.thermalShock() : 1f) * (1f + spec.meltdown() * enemy.armorAndPlating());
        Damage poured = Damage.magic(Math.round(amount));
        if (poured.amount() <= 0) {
            return 0f;
        }
        if (spec.soulfire()) {
            this.hits.apply(enemy, sink -> Effect.soulfire(poured, sink), this.published.stats().attack().asPeriodic().asShadow());
        } else {
            this.hits.apply(enemy, sink -> Effect.burn(poured, sink));
        }
        return poured.amount();
    }

    private static float fuelOf(EnemyMob enemy, EffectKind fire) {
        return enemy.activeEffect(fire).map(Effect::fuelLevel).orElse(0f);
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
        return this.fight.streamLeft > 0;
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

    /** How much of the reload is left, from 1 as a stream ends down to 0 once it may stream again. */
    public float reloadLeft() {
        return this.isStreaming() ? 0f
                : this.fight.clock.remaining(this.streamStats.value(TowerStat.RELOAD) / RELOAD_PERIOD_TICKS);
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
        private final FireClock clock = new FireClock(RELOAD_PERIOD_TICKS - 1);
        private int streamLeft;
        private Optional<EnemyMob> target = Optional.empty();

        static ScorcherFight ready() {
            return new ScorcherFight();
        }
    }
}
