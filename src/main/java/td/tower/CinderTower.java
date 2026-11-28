package td.tower;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.cinder.BlueFlameMechanic;
import td.tower.cinder.Caught;
import td.tower.cinder.CinderMechanic;
import td.tower.cinder.CinderSpec;
import td.tower.cinder.CoreMechanic;
import td.tower.cinder.DragonsBreathMechanic;
import td.tower.cinder.HeatstrokeMechanic;
import td.tower.cinder.MeltdownMechanic;
import td.tower.cinder.SingeMechanic;
import td.tower.cinder.SoulfireMechanic;
import td.tower.cinder.StreamLook;
import td.tower.cinder.ThermalShockMechanic;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.InWedgeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;

import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * The Scorcher: a flamethrower that streams, then reloads. While it streams, every enemy in its cone takes Flame
 * every tick as fuel for its own burn, hidden ones included; the burn knows nothing of the tower and deals all its
 * fuel. It aims at the nearest visible enemy and keeps it the whole stream while it lives and stays in range. It never
 * deals a hit: its burns credit it as periodic damage, and nothing it pours crits.
 * <p>
 * What each owned node does lives in its data or in a {@link CinderMechanic}: the tower reads one spec from them every
 * tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class CinderTower extends AbstractTower {

    public static final int PRICE = 20;
    /** Fuel a second, in points. */
    public static final float FLAME_POINTS = 21f;
    public static final float RANGE = 2.2f;

    private static final SheetHeading HEADING = SheetHeading.of(
            "Streams flame into everything in its cone, then reloads; what it pours goes on hurting.", "nearest");
    private static final float CONE_DEGREES = 60f;
    private static final int STREAM_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final int RELOAD_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    /** The reload is paid on the fire clock in periods of this many ticks, so attack speed shortens it alone. */
    private static final int RELOAD_PERIOD_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.3;

    private static final UpgradeNode HOT_FLAME = UpgradeNode.of("cinder.hot_flame", "Hot Flame", 10)
            .withModifiers(TowerModifiers.damage(8f));
    private static final UpgradeNode LONG_STREAM = UpgradeNode.of("cinder.long_stream", "Long Stream", 5)
            .withModifiers(TowerModifiers.stream(Math.round(0.5f * TickRate.TICKS_PER_SECOND)));
    private static final UpgradeNode WIDE_NOZZLE = UpgradeNode.of("cinder.wide_nozzle", "Wide Nozzle", 5)
            .withModifiers(TowerModifiers.coneWidth(60f).plus(TowerModifiers.range(-0.25f)))
            .inTier(1);
    private static final UpgradeNode LONG_NOZZLE = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Nozzle", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.coneWidth(-20f)))
            .inTier(1);

    private static final UpgradeNode CORE = UpgradeNode.of("cinder.core", "Core", 10)
            .inTier(1);

    private static final UpgradeNode SOULFIRE = UpgradeNode.of("cinder.soulfire", "Soulfire", 15)
            .withModifiers(TowerModifiers.damage(12f))
            .inTier(2);
    private static final UpgradeNode DRAGONS_BREATH = UpgradeNode.of("cinder.dragons_breath", "Dragon's Breath", 15)
            .withModifiers(TowerModifiers.streamTimes(2f).plus(TowerModifiers.damageTimes(0.8f))
                    .plus(TowerModifiers.reload(-Math.round(1.25f * TickRate.TICKS_PER_SECOND))))
            .inTier(2);
    private static final UpgradeNode BLUE_FLAME = UpgradeNode.of("cinder.blue_flame", "Blue Flame", 20)
            .inTier(3);

    private static final UpgradeNode HEATSTROKE = UpgradeNode.of("cinder.heatstroke", "Heatstroke", 5)
            .inTier(3);
    private static final UpgradeNode MELTDOWN = UpgradeNode.of("cinder.meltdown", "Meltdown", 5)
            .inTier(3);
    private static final UpgradeNode THERMAL_SHOCK = UpgradeNode.of("cinder.thermal_shock", "Thermal Shock", 5)
            .inTier(3);
    private static final UpgradeNode HOT_FLAME_2 = UpgradeNode.of("cinder.hot_flame_2", "Hot Flame II", 15)
            .withModifiers(TowerModifiers.damage(15f))
            .inTier(2);

    private static final UpgradeTree TREE = UpgradeTree.of(List.of(HOT_FLAME, LONG_STREAM))
            .with(WIDE_NOZZLE, LONG_NOZZLE, CORE,
                    SOULFIRE, DRAGONS_BREATH, BLUE_FLAME,
                    HEATSTROKE, MELTDOWN, THERMAL_SHOCK, HOT_FLAME_2)
            .withCluster(UpgradeCluster.of("Nozzle", WIDE_NOZZLE, LONG_NOZZLE))
            .withCluster(UpgradeCluster.of("Flame", SOULFIRE, DRAGONS_BREATH))
            .withCluster(UpgradeCluster.of("Burning", HEATSTROKE, MELTDOWN, THERMAL_SHOCK))
            .withTiers(List.of(UpgradeTier.open(), UpgradeTier.gated(60, 0).withMechanics(), UpgradeTier.gated(120, 0).withBonus(TowerModifiers.reload(-Math.round(0.5f * TickRate.TICKS_PER_SECOND))),
                    UpgradeTier.gated(200, 0).withBonus(TowerModifiers.stream(Math.round(TickRate.TICKS_PER_SECOND)))));

    private static final MechanicCatalogue<CinderMechanic> MECHANICS = MechanicCatalogue.of(
            entry(CORE.id(), CoreMechanic::new),
            entry(UpgradeTree.tierNodeId(1), SingeMechanic::new),
            entry(SOULFIRE.id(), SoulfireMechanic::new),
            entry(DRAGONS_BREATH.id(), DragonsBreathMechanic::new),
            entry(BLUE_FLAME.id(), BlueFlameMechanic::new),
            entry(HEATSTROKE.id(), HeatstrokeMechanic::new),
            entry(MELTDOWN.id(), MeltdownMechanic::new),
            entry(THERMAL_SHOCK.id(), ThermalShockMechanic::new));

    private final TowerStatPublisher published = this.published();
    private final ShotArming arming = this.arming();
    private final TowerHits hits = this.hits();
    private final TurretAim turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, this.restHeading());
    private final OwnedMechanics<CinderMechanic> mechanics = new OwnedMechanics<>(MECHANICS);
    private final TargetSelector nearest = PreferringSelector.priority(new NearestSelector(this.centerX, this.centerY));
    private CinderFight fight = CinderFight.ready();
    // What the last stream was, kept past a wave's end: the reload bar and the look read it until the next stream.
    private TowerStats streamStats = this.published.stats();
    private OptionalInt streamEndedAt = OptionalInt.empty();

    public CinderTower(GameWorld context, int x, int y, int paid) {
        super(TowerFactory.Type.CINDER, new TowerBaseStats(FLAME_POINTS, RANGE, 0)
                .with(TowerStat.CONE_WIDTH, (float) Math.toRadians(CONE_DEGREES))
                .with(TowerStat.STREAM, STREAM_TICKS).with(TowerStat.RELOAD, RELOAD_TICKS), context, x, y, paid);
    }

    @Override
    protected OwnedMechanics<CinderMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public UpgradeTree upgradeTree() {
        return TREE;
    }

    /** Whom it aims at and what it pours, as the mechanics in {@code owned} make it. */
    private CinderSpec spec(List<CinderMechanic> owned) {
        CinderSpec spec = CinderSpec.from(this.viewpoint());
        for (CinderMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    @Override
    protected void act(int gameTime) {
        CinderSpec spec = this.spec(this.mechanics.all());
        List<EnemyMob> inRange = spec.reach().matching(this.context.enemies());
        this.fight.caught.clear();
        if (this.fight.streamLeft == 0 && this.fight.clock.isReady() && !inRange.isEmpty()) {
            this.streamStats = this.arming.beginShot();
            this.fight.streamLeft = Math.max(1, Math.round(this.streamStats.value(TowerStat.STREAM)));
            this.fight.target = Optional.empty();
        }
        if (this.fight.streamLeft > 0 && this.fight.target.filter(inRange::contains).isEmpty()) {
            this.fight.target = this.nearest.selectFrom(inRange);
        }
        this.turnTurret(this.turretAim, this.fight.streamLeft > 0 ? this.fight.target : this.nearest.selectFrom(inRange));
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
    private void pour(CinderSpec spec) {
        double heading = this.turretAim.currentRadians();
        double halfWidth = this.halfWidthRadians();
        float perTick = this.streamStats.damage() / TickRate.TICKS_PER_SECOND;
        float hot = DamageUnits.ofPoints(HeatstrokeMechanic.HOT_FUEL_POINTS);
        int elapsed = Math.round(this.streamStats.value(TowerStat.STREAM)) - this.fight.streamLeft;
        boolean checksHeat = spec.heatstroke() && elapsed % Math.round(TickRate.TICKS_PER_SECOND) == 0;
        for (EnemyMob enemy : new InWedgeTargetQuery(this.centerX, this.centerY, heading, halfWidth)
                .and(InRangeTargetQuery.everyone(this.centerX, this.centerY, this.published.stats().rangeReal()))
                .matching(this.context.enemies())) {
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
    private float feed(EnemyMob enemy, float fuel, CinderSpec spec) {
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
        double off = Math.abs(this.bearingTo(enemy) - heading) % (2 * Math.PI);
        return off > Math.PI ? 2 * Math.PI - off : off;
    }

    @Override
    protected void endFight() {
        this.fight = CinderFight.ready();
    }

    @Override
    protected void takeRestPose() {
        this.turretAim.rest();
    }

    /** Flame, then what one stream gives an enemy; how long it streams and reloads are rows of their own. */
    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        TowerStatLine flame = rows.derived(TowerStatRow.FLAME, TowerStat.DAMAGE, stats, parts,
                at -> DamageUnits.inPoints(at.damage()));
        return List.of(flame,
                AttackRows.dpsLine(TowerStatRow.STREAM_FUEL, streamFuel(rows.authored()), streamFuel(stats)));
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }

    /** What a whole stream at {@code stats} gives one enemy outside its bands, in points. */
    private static float streamFuel(TowerStats stats) {
        return DamageUnits.inPoints(stats.damage()) * stats.value(TowerStat.STREAM) / TickRate.TICKS_PER_SECOND;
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
        return within(this.streamEndedAt, gameTime, window);
    }

    /** How much of the reload is left, from 1 as a stream ends down to 0 once it may stream again. */
    public float reloadLeft() {
        return this.isStreaming() ? 0f
                : this.fight.clock.remaining(this.streamStats.value(TowerStat.RELOAD) / RELOAD_PERIOD_TICKS);
    }

    /** What its stream looks like now, as its nodes shape it. */
    public StreamLook streamLook() {
        CinderSpec spec = this.spec(this.mechanics.all());
        return new StreamLook(spec.soulfire(), spec.dragonsBreath(), spec.core(), spec.middle());
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of(new AppliedEffect(EffectKind.BURN, List.of(new AppliedEffect.Source(this.displayName(),
                TermText.of("its stream pours ").plus(TowerTerm.FLAME).plus(" into ").plus(EffectKind.BURN)))));
    }

    public <R> R accept(TowerVisitor<R> visitor) {
        return visitor.visitCinderTower(this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class CinderFight {
        /** Each enemy the cone fed this tick and what it was fed, for the look. */
        private final List<Caught> caught = new ArrayList<>();
        private final FireClock clock = new FireClock(RELOAD_PERIOD_TICKS - 1);
        private int streamLeft;
        private Optional<EnemyMob> target = Optional.empty();

        static CinderFight ready() {
            return new CinderFight();
        }
    }
}
