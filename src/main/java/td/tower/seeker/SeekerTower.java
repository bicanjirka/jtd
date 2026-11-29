package td.tower.seeker;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.projectile.MissileGuide;
import td.projectile.MissileProjectile;
import td.projectile.ProjectileRoster;
import td.projectile.ProjectileStats;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.AttackRows;
import td.tower.BuffEmitter;
import td.tower.FightReadout;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.NodeProgress;
import td.tower.PrismMark;
import td.tower.SheetHeading;
import td.tower.ShotArming;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerBlueprint;
import td.tower.TowerBuffState;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatRow;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.SoonestOutSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;


/**
 * The control tower: its nest loads a homing missile whenever it has room, with or without a target, so it is full at
 * every wave start; with an enemy in range the stored missiles launch one after another, each at the visible enemy
 * that would leave soonest. Every enemy a missile hits is frozen, unless a Shield takes the whole hit. A missile whose
 * enemy is frozen before it lands turns to another close by, or stays on it when there is none.
 * <p>
 * What each owned node does lives in its data or in a {@link SeekerMechanic}: the tower reads one spec from them
 * whenever it loads, launches or lands a missile.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SeekerTower implements TowerKind, TowerSheetContent {

    public static final int PRICE = 20;
    public static final float DAMAGE_POINTS = 7f;
    public static final float RANGE = 4f;
    /** Cells a second at its top speed: slow enough to see a missile hunt; a faster one streaks. */
    public static final float MISSILE_SPEED = 3.75f;
    /** The ring the nest's missiles sit on turns this far a tick while the tower fights. */
    public static final double RING_RADIANS_PER_TICK = 0.08;

    /** A load every 2 s. */
    private static final int COOLDOWN_MAX = 39;
    private static final SheetHeading HEADING = SheetHeading.of("Loads homing missiles into a nest that is full at "
            + "every wave start, and launches them at the enemy that would leave soonest.", "soonest out");
    private static final Set<TowerStat> MISSILE_ROWS = Set.of(TowerStat.PROJECTILE_SPEED, TowerStat.PROJECTILE_SIZE,
            TowerStat.HUNT_RADIUS);
    private static final float FREEZE_TICKS = 20f;
    private static final float NEST_SIZE = 3f;
    private static final int LAUNCH_GAP_TICKS = 4;
    /** How far around itself a missile that lost its enemy looks for another. */
    private static final float HUNT_CELLS = 1f;
    private static final TargetSelector SOONEST_OUT = PreferringSelector.priority(new SoonestOutSelector());

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.FREEZE_DURATION, FREEZE_TICKS).with(TowerStat.NEST_CAPACITY, NEST_SIZE)
            .with(TowerStat.PROJECTILE_SPEED, MISSILE_SPEED).with(TowerStat.HUNT_RADIUS, HUNT_CELLS)
            .with(TowerStat.SECOND_MISSILE_DAMAGE, 0f).with(TowerStat.SHATTER_DAMAGE, 0f);

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final ProjectileRoster projectiles;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final OwnedMechanics<SeekerMechanic> mechanics = new OwnedMechanics<>(SeekerUpgrades.MECHANICS);
    private SeekerFight fight = SeekerFight.ready();
    // Its quiet and its fight are measured across a wave's end, so they stay outside the fight state.
    /** The tick its present quiet, or the quiet before its present fight, began; empty before its first tick. */
    private OptionalInt quietSince = OptionalInt.empty();
    /** The tick its present fight began; empty while it is quiet. */
    private OptionalInt fightingSince = OptionalInt.empty();

    SeekerTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
                EnemyRegistry enemies, ProjectileRoster projectiles) {
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.enemies = enemies;
        this.projectiles = projectiles;
    }

    /** What it is built from: it hunts {@code enemies} with missiles it adds to {@code projectiles}. */
    public static TowerBlueprint<SeekerTower> blueprint(EnemyRegistry enemies, ProjectileRoster projectiles) {
        return new TowerBlueprint<>(TowerFactory.Type.SEEKER, SeekerUpgrades.TREE, BASE,
                parts -> new SeekerTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), enemies, projectiles));
    }

    @Override
    public OwnedMechanics<SeekerMechanic> ownedMechanics() {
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
        return Optional.of(PrismMark.UNRAVEL);
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.SEEKER.displayName();
    }

    /** Whom it may hunt and what its freezes, nest and ice do, as its owned mechanics make them. */
    private SeekerSpec spec() {
        SeekerSpec spec = SeekerSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (SeekerMechanic mechanic : this.mechanics.all()) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    private int capacity() {
        return Math.round(this.published.stats().value(TowerStat.NEST_CAPACITY));
    }

    @Override
    public void act(int gameTime) {
        this.fight.shatterMarks.removeIf(mark -> MomentMemory.forgets(mark.startedAtTick(), gameTime));
        SeekerSpec spec = this.spec();
        this.settleIce(spec);
        this.fight.nest.keepOnly(spec.brood()::owns);
        List<EnemyMob> inReach = spec.reach().matching(this.enemies);
        this.noteFight(!inReach.isEmpty(), gameTime);
        if (this.fight.releaseDue) {
            this.fight.releaseDue = false;
            this.release(spec, inReach);
        }
        if (this.fight.nest.hatchesNow(ReleaseMechanic.HATCH_GAP_TICKS)) {
            this.fight.nest.loadHatched(this.nextMissile(spec));
        }
        if (this.fight.clock.isReady() && this.fight.nest.hasRoom(this.capacity())) {
            this.fight.nest.load(this.nextMissile(spec));
            this.fight.clock.spend();
        }
        this.fight.nest.tick();
        if (!inReach.isEmpty()) {
            this.fight.ringRadians += RING_RADIANS_PER_TICK;
            if (this.fight.nest.readyToLaunch()) {
                EnemyMob target = SOONEST_OUT.selectFrom(inReach).orElseThrow();
                this.launch(this.fight.nest.launch(LAUNCH_GAP_TICKS), target, this.fight.ringRadians);
            }
        }
        this.fight.clock.advance(this.published.stats().attackRate());
    }

    /** A fight begins when an enemy comes into its reach and ends when none is left there. */
    private void noteFight(boolean fighting, int gameTime) {
        if (this.quietSince.isEmpty()) {
            this.quietSince = OptionalInt.of(gameTime);
        }
        if (fighting && this.fightingSince.isEmpty()) {
            this.fightingSince = OptionalInt.of(gameTime);
        } else if (!fighting && this.fightingSince.isPresent()) {
            this.quietSince = OptionalInt.of(gameTime);
            this.fightingSince = OptionalInt.empty();
        }
    }

    /** A nest that waited with nothing in reach is full, so every wave starts with it full and the count at none. */
    @Override
    public void endFight() {
        this.fight = SeekerFight.ready();
        SeekerSpec spec = this.spec();
        while (this.fight.nest.hasRoom(this.capacity())) {
            this.fight.nest.load(this.nextMissile(spec));
        }
    }

    /** The kind of the next missile it makes, in the order its brood makes them. */
    private MissileKind nextMissile(SeekerSpec spec) {
        return spec.brood().kindOf(++this.fight.made);
    }

    /**
     * As many missiles as the nest holds: a Volley's at once, one at each enemy in reach, soonest out first, and round
     * again while missiles are left; a Hatching's on top of the nest.
     */
    private void release(SeekerSpec spec, List<EnemyMob> inReach) {
        int missiles = this.capacity();
        switch (spec.release()) {
            case NONE -> {
            }
            case VOLLEY -> {
                List<EnemyMob> left = new ArrayList<>();
                for (int i = 0; i < missiles && !inReach.isEmpty(); i++) {
                    if (left.isEmpty()) {
                        left.addAll(inReach);
                    }
                    EnemyMob target = SOONEST_OUT.selectFrom(left).orElseThrow();
                    left.remove(target);
                    this.launch(this.nextMissile(spec), target, this.fight.ringRadians + 2 * Math.PI * i / missiles);
                }
            }
            case HATCHING -> this.fight.nest.hatch(missiles);
        }
    }

    /** What was launched: the kind of missile, and the stats it lands with however the tower changes meanwhile. */
    private record Shot(MissileKind kind, TowerStats stats) {
    }

    /** A missile of {@code kind} at {@code target}, leaving the ring at {@code slotRadians} along its orbit. */
    private void launch(MissileKind kind, EnemyMob target, double slotRadians) {
        Shot shot = new Shot(kind, this.arming.beginShot());
        this.projectiles.add(new MissileProjectile(this.site.centerX(), this.site.centerY(), slotRadians + Math.PI / 2,
                target, this.missileStats(shot.stats(), kind), new Guide(shot, target)));
    }

    private ProjectileStats missileStats(TowerStats stats, MissileKind kind) {
        float speed = stats.value(TowerStat.PROJECTILE_SPEED);
        return ProjectileStats.of(this.site.pixelsPerTick(speed)).withLook(kind.look()).withStreak(speed > MISSILE_SPEED);
    }

    /**
     * A missile lands with the stats it was launched with: its kind's hit, and a freeze unless a Shield took the whole
     * of it. A dodged missile does nothing.
     */
    private void onImpact(EnemyMob target, Shot shot) {
        TowerStats stats = shot.stats();
        MissileKind kind = shot.kind();
        Optional<IceKind> iceBefore = iceOn(target);
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.MISSILE, 0f, stats);
        int amount = Math.round(kind.damageWith(stats) * adjustment.damageFactor());
        HitResult hit = this.hits.land(target, Damage.magic(amount), this.profileOf(shot, adjustment).asAimed());
        if (hit.dodged()) {
            return;
        }
        boolean shieldTookAll = hit.absorbed() > 0 && hit.landed().amount() == 0;
        if (!shieldTookAll && !target.isDead()) {
            int ticks = Math.round(stats.value(TowerStat.FREEZE_DURATION));
            this.hits.apply(target, sink -> Effect.freeze(ticks, kind.ice(), sink));
            if (kind.withers()) {
                this.hits.apply(target, sink -> Effect.withered(ticks, sink));
            }
            Optional<IceKind> iceAfter = iceOn(target);
            if (iceBefore.isEmpty() && iceAfter.isPresent()) {
                this.fight.frozen.record(target, kind, stats);
                this.countFreeze();
            } else if (iceBefore.filter(before -> before != kind.ice()).isPresent()
                    && iceAfter.filter(kind.ice()::equals).isPresent()) {
                this.fight.frozen.retake(target, kind, stats);
            }
        }
        this.arming.report(target, HitKind.MISSILE, hit.critical(), target.isDead());
    }

    /** The ice {@code enemy} is frozen in, if it is frozen. */
    private static Optional<IceKind> iceOn(EnemyMob enemy) {
        return enemy.activeEffect(EffectKind.FREEZE).map(Effect::ice);
    }

    private AttackProfile profileOf(Shot shot, HitAdjustment adjustment) {
        AttackProfile profile = adjustment.applyTo(shot.stats().attack());
        return shot.kind().shadow() ? profile.asShadow() : profile;
    }

    /** A freeze it landed: one more toward the next Release, and with Feeding a load that comes sooner. */
    private void countFreeze() {
        SeekerSpec spec = this.spec();
        if (spec.release() != Release.NONE && ++this.fight.freezes >= ReleaseMechanic.EVERY) {
            this.fight.freezes = 0;
            this.fight.releaseDue = true;
        }
        if (spec.feeds()) {
            this.fight.clock.hasten(FeedingMechanic.feedFor(this.published.stats().attackRate()));
        }
    }

    /** The freezes that ended: a Shatter bursts; an Ice Wake chills round the rest. */
    private void settleIce(SeekerSpec spec) {
        for (FrozenLedger.Freeze freeze : this.fight.frozen.settle()) {
            if (spec.ice() == IceRider.SHATTER) {
                this.shatter(freeze);
            }
        }
        if (spec.ice() == IceRider.ICE_WAKE) {
            float radius = IceWakeMechanic.RADIUS_CELLS * this.site.cellPixels();
            for (EnemyMob held : this.fight.frozen.holding()) {
                for (EnemyMob passing : InRangeTargetQuery.around(held, radius).matching(this.enemies)) {
                    this.hits.apply(passing, sink -> Effect.chill(IceWakeMechanic.CHILL, IceWakeMechanic.CHILL_TICKS,
                            sink));
                }
            }
        }
    }

    /** The ice bursts: every other enemy close by takes the Shatter's own damage, as the missile that froze it. */
    private void shatter(FrozenLedger.Freeze freeze) {
        Shot shot = new Shot(freeze.kind(), freeze.stats());
        Damage damage = Damage.magic(Math.round(freeze.stats().value(TowerStat.SHATTER_DAMAGE)));
        AttackProfile profile = this.profileOf(shot, HitAdjustment.none());
        float radius = ShatterMechanic.RADIUS_CELLS * this.site.cellPixels();
        InRangeTargetQuery.around(freeze.enemy(), radius).matching(this.enemies)
                .forEach(enemy -> this.hits.deal(enemy, damage, profile));
        this.fight.shatterMarks.add(new ShatterMark(freeze.enemy().position(), radius,
                this.clock.now(), freeze.kind()));
    }

    /** The missiles it holds ready, the next to leave first, each of its kind. */
    public List<MissileKind> nestMissiles() {
        return this.fight.nest.missiles();
    }

    /** Where every enemy it holds frozen stands while it has an Ice Wake; none without one. */
    public List<Vec2> iceWakes() {
        if (this.spec().ice() != IceRider.ICE_WAKE) {
            return List.of();
        }
        return this.fight.frozen.holding().stream().map(EnemyMob::position).toList();
    }

    /** How far an Ice Wake reaches round the ice, in pixels. */
    public float iceWakeRadius() {
        return IceWakeMechanic.RADIUS_CELLS * this.site.cellPixels();
    }

    /** The ice that burst lately, for the shards the board draws. */
    public List<ShatterMark> shatterMarks() {
        return List.copyOf(this.fight.shatterMarks);
    }

    /** Where the ring its nest sits on has turned to, in radians. */
    public double ringRadians() {
        return this.fight.ringRadians;
    }

    /**
     * How long it has been quiet, or, while it fights, how long the quiet before this fight lasted; empty before its
     * first tick.
     */
    public OptionalInt ticksQuiet(int gameTime) {
        return this.quietSince.stream().map(since -> this.fightingSince.orElse(gameTime) - since).findFirst();
    }

    /** How long its present fight has run, an enemy in its reach all along; empty while it is quiet. */
    public OptionalInt ticksFighting(int gameTime) {
        return this.fightingSince.stream().map(since -> gameTime - since).findFirst();
    }

    /** Whether the next freeze it lands sets off a Release. */
    public boolean releaseReady() {
        return this.spec().release() != Release.NONE && this.fight.freezes == ReleaseMechanic.EVERY - 1;
    }

    /** The second kind of missile its nest draws, its identity, once it took one. */
    public Optional<MissileKind> secondMissile() {
        return this.spec().brood().second();
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byHit(DamageType.MAGIC, stats, parts);
    }

    /** How a missile flies is on its own popup in the nest, not on the tower's sheet. */
    @Override
    public Set<TowerStat> unlistedRows() {
        return MISSILE_ROWS;
    }

    /** How its missiles fly now, the hunt read through {@code live}: their speed, size and reach for a new enemy. */
    private List<StatBreakdown> missileRows(Function<TowerStat, StatBreakdown> live) {
        TowerStats stats = this.published.stats();
        return List.of(StatBreakdown.unchanged(TowerStatRow.PROJECTILE_SPEED, stats.value(TowerStat.PROJECTILE_SPEED)),
                StatBreakdown.unchanged(TowerStatRow.PROJECTILE_SIZE, this.missileStats(stats, MissileKind.FROST).size()),
                live.apply(TowerStat.HUNT_RADIUS));
    }

    /**
     * Each kind of missile the nest holds, with how many, and the Release the next freeze sets off; and how far the
     * freezes are toward the next Release.
     */
    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        Map<MissileKind, Integer> held = new EnumMap<>(MissileKind.class);
        this.fight.nest.missiles().forEach(kind -> held.merge(kind, 1, Integer::sum));
        List<TowerBuffState> states = new ArrayList<>();
        held.forEach((kind, count) -> states.add(TowerBuffState.of(kind.term(), TermText.of(count + " ready in the ")
                .plus(TowerTerm.NEST)).withStacks(count).withStats(this.missileRows(live))));
        if (this.releaseReady()) {
            TowerTerm release = this.spec().release() == Release.VOLLEY ? TowerTerm.VOLLEY : TowerTerm.HATCHING;
            states.add(TowerBuffState.of(release, TermText.of("the next ").plus(EffectKind.FREEZE)
                    .plus(" sets it off")));
        }
        return FightReadout.of(states).withProgress(List.of(SeekerUpgrades.VOLLEY, SeekerUpgrades.HATCHING).stream()
                .flatMap(node -> NodeProgress.ifOwned(this.published.upgrades(), node.id(), this.fight.freezes,
                        ReleaseMechanic.EVERY).stream())
                .toList());
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        float seconds = this.published.stats().value(TowerStat.FREEZE_DURATION) / TickRate.TICKS_PER_SECOND;
        return List.of(new AppliedEffect(EffectKind.FREEZE, List.of(new AppliedEffect.Source(this.displayName(),
                TermText.of("every missile that hits applies ").plus(EffectKind.FREEZE)
                        .plus(" for " + TermNumbers.seconds(seconds) + ", unless a ").plus(EffectKind.SHIELD)
                        .plus(" takes the whole hit")))));
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitSeekerTower(tower, this);
    }

    /**
     * One missile's say in its own flight: it gives up an enemy frozen since it picked it for the soonest-out enemy
     * close by that isn't frozen, and stays on it when there is none. With no enemy left it flies home into the nest,
     * or fades when the nest is full.
     */
    private final class Guide implements MissileGuide {

        private final Shot shot;
        private EnemyMob pick;
        private boolean frozenAtPick;

        Guide(Shot shot, EnemyMob target) {
            this.shot = shot;
            this.pick = target;
            this.frozenAtPick = target.hasEffect(EffectKind.FREEZE);
        }

        @Override
        public boolean keeps(EnemyMob target) {
            return this.frozenAtPick || !target.hasEffect(EffectKind.FREEZE);
        }

        @Override
        public Optional<EnemyMob> retarget(double x, double y) {
            float radius = this.shot.stats().value(TowerStat.HUNT_RADIUS) * SeekerTower.this.site.cellPixels();
            List<EnemyMob> near = InRangeTargetQuery.visible(x, y, radius)
                    .matching(SeekerTower.this.enemies).stream()
                    .filter(enemy -> !enemy.hasEffect(EffectKind.FREEZE))
                    .toList();
            Optional<EnemyMob> next = SOONEST_OUT.selectFrom(near)
                    .or(() -> Optional.of(this.pick).filter(EnemyMob::validTarget));
            next.ifPresent(enemy -> {
                this.pick = enemy;
                this.frozenAtPick = enemy.hasEffect(EffectKind.FREEZE);
            });
            return next;
        }

        @Override
        public void land(EnemyMob target, int gameTime) {
            SeekerTower.this.onImpact(target, this.shot);
        }

        @Override
        public void arriveHome() {
            if (SeekerTower.this.fight.nest.hasRoom(SeekerTower.this.capacity())) {
                SeekerTower.this.fight.nest.load(this.shot.kind());
            }
        }
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class SeekerFight {
        private final SeekerNest nest = new SeekerNest();
        private final List<ShatterMark> shatterMarks = new ArrayList<>();
        private final FrozenLedger frozen = new FrozenLedger();
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        /** The missiles it made this wave, which sets the kind of the next. */
        private int made;
        /** Freezes toward the next Release. */
        private int freezes;
        private boolean releaseDue;
        private double ringRadians;

        static SeekerFight ready() {
            return new SeekerFight();
        }
    }
}
