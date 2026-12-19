package td.tower.aerie;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.ExitWatch;
import td.path.Vec2;
import td.projectile.MissileGuide;
import td.projectile.MissileProjectile;
import td.projectile.ProjectileRoster;
import td.tower.BuffEmitter;
import td.tower.MomentMemory;
import td.tower.PrismMark;
import td.tower.ShatterMark;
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
import td.tower.TurnClock;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;


/**
 * The control tower: its nest loads a homing missile whenever it has room, with or without a target, so it is full at
 * every wave start; with an enemy in range the stored missiles launch one after another, each at the visible enemy
 * that would leave soonest. Every enemy a missile hits is frozen, unless a Shield takes the whole hit. A missile whose
 * enemy is frozen before it lands turns to another close by, or stays on it when there is none.
 * <p>
 * What each owned node does lives in its data or in a {@link AerieMechanic}: the tower reads one spec from them
 * whenever it loads, launches or lands a missile.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class AerieTower implements TowerKind {

    public static final int PRICE = 20;
    public static final float DAMAGE_POINTS = 7f;
    public static final float RANGE = 4f;
    /** Cells a second at its top speed: slow enough to see a missile hunt. */
    public static final float MISSILE_SPEED = 3.75f;
    /** The ring the nest's missiles sit on turns this far a tick while the tower fights. */
    public static final double RING_RADIANS_PER_TICK = 0.08;

    /** A load every 2 s. */
    private static final int COOLDOWN_MAX = 39;
    private static final float FREEZE_TICKS = 20f;
    private static final float NEST_SIZE = 3f;
    /** How far around itself a missile that lost its enemy looks for another. */
    private static final float HUNT_CELLS = 1f;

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
    private final OwnedMechanics<AerieMechanic> mechanics;
    private final AerieBrood brood;
    private final AerieIce ice;
    private final AerieImpact impact;
    private final AerieSheet sheet;
    /** The tick its last missile left, and the kind it was, for the nest the board draws. */
    private OptionalInt launchedAt = OptionalInt.empty();
    private Optional<MissileKind> launchedKind = Optional.empty();
    // A frame asks the spec of every Aerie several times, and the tick asks it on every turn and landing; the sheet may
    // ask it from the EDT, so it is one value replaced whole.
    private volatile MadeSpec made;

    AerieTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
               EnemyRegistry enemies, ExitWatch exitWatch, ProjectileRoster projectiles,
               OwnedMechanics<AerieMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.enemies = enemies;
        this.projectiles = projectiles;
        this.brood = new AerieBrood(published, COOLDOWN_MAX, exitWatch);
        this.ice = new AerieIce(site, clock, enemies, hits);
        this.impact = new AerieImpact(arming, hits, this.ice, this.brood, this::spec);
        this.sheet = new AerieSheet(site, published, this.brood, this::spec,
                () -> mechanics.nodeBringing(ReleaseMechanic.class::isInstance));
        this.made = MadeSpec.of(site, mechanics.all(), published.stats().rangeReal());
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it hunts {@code enemies} with missiles it adds to
     * {@code projectiles}, and its Alarm asks {@code exitWatch}.
     */
    public static AerieTower of(TowerParts parts, OwnedMechanics<AerieMechanic> mechanics, EnemyRegistry enemies,
                                ExitWatch exitWatch, ProjectileRoster projectiles) {
        return new AerieTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), enemies,
                exitWatch, projectiles, mechanics);
    }

    @Override
    public OwnedMechanics<AerieMechanic> ownedMechanics() {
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
        return Optional.of(PrismMark.UNRAVEL);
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
        return TowerFactory.Type.AERIE.displayName();
    }

    /**
     * Whom it may hunt and what its freezes, nest and ice do, as its owned mechanics make them; kept while the
     * mechanics and the range it was made from stay as they were last read.
     */
    private AerieSpec spec() {
        List<AerieMechanic> now = this.mechanics.all();
        float range = this.published.stats().rangeReal();
        MadeSpec last = this.made;
        if (last.mechanics() == now && last.range() == range) {
            return last.spec();
        }
        MadeSpec fresh = MadeSpec.of(this.site, now, range);
        this.made = fresh;
        return fresh.spec();
    }

    @Override
    public void settle(int gameTime) {
        this.ice.forget(gameTime);
    }

    @Override
    public void standFrozen(int gameTime) {
        // It holds nothing: a missile is on its own way.
    }

    @Override
    public void act(int gameTime) {
        AerieSpec spec = this.spec();
        this.ice.settle(spec);
        this.brood.keepOnly(spec);
        List<EnemyMob> inReach = spec.reach().matching(this.enemies);
        if (!inReach.isEmpty() && this.brood.takeReleaseDue()) {
            this.release(spec, inReach);
        }
        this.brood.load(spec);
        if (!inReach.isEmpty()) {
            double ringRadians = this.brood.turnRing();
            if (this.brood.readyToLaunch()) {
                EnemyMob target = MissileAim.soonestOut(inReach).orElseThrow();
                this.launch(this.brood.launch(), target, ringRadians);
            }
        }
        this.brood.advance(spec, gameTime);
    }

    /** A nest that waited with nothing in reach is full, so every wave starts with it full and the count at none. */
    @Override
    public void endFight() {
        this.ice.endFight();
        this.brood.endFight(this.spec());
    }

    /**
     * As many missiles as the nest holds, at once and round the whole ring: one at each enemy in {@code inReach}, which
     * holds one at least, soonest out first, and round again while missiles are left.
     */
    private void release(AerieSpec spec, List<EnemyMob> inReach) {
        int missiles = this.brood.capacity();
        List<EnemyMob> left = new ArrayList<>();
        for (int i = 0; i < missiles; i++) {
            if (left.isEmpty()) {
                left.addAll(inReach);
            }
            EnemyMob target = MissileAim.soonestOut(left).orElseThrow();
            left.remove(target);
            this.launch(this.brood.next(spec), target, this.brood.ringRadians() + 2 * Math.PI * i / missiles);
        }
    }

    /** A spec, with the mechanics and the range in pixels it was made from. */
    private record MadeSpec(List<AerieMechanic> mechanics, float range, AerieSpec spec) {

        /** The spec of an Aerie at {@code site} holding {@code mechanics}, its range {@code range} pixels. */
        static MadeSpec of(TowerSite site, List<AerieMechanic> mechanics, float range) {
            AerieSpec spec = AerieSpec.from(site.viewpoint(range));
            for (AerieMechanic mechanic : mechanics) {
                spec = mechanic.refineSpec(spec);
            }
            return new MadeSpec(mechanics, range, spec);
        }
    }

    /** What was launched: the kind of missile, and the stats it lands with however the tower changes meanwhile. */
    private record Shot(MissileKind kind, TowerStats stats) {
    }

    /** A missile of {@code kind} at {@code target}, leaving the ring at {@code slotRadians} along its orbit. */
    private void launch(MissileKind kind, EnemyMob target, double slotRadians) {
        Shot shot = new Shot(kind, this.arming.beginShot());
        this.launchedAt = OptionalInt.of(this.clock.now());
        this.launchedKind = Optional.of(kind);
        this.projectiles.add(new MissileProjectile(this.site.centerX(), this.site.centerY(), slotRadians + Math.PI / 2,
                target, kind.flight(shot.stats(), this.site), new Guide(shot, target)));
    }

    /** The missiles it holds ready, the next to leave first, each of its kind. */
    public List<MissileKind> nestMissiles() {
        return this.brood.missiles();
    }

    /** Where every enemy it holds frozen stands while it has an Ice Wake; none without one. */
    public List<Vec2> iceWakes() {
        return this.ice.wakes(this.spec());
    }

    /** How far an Ice Wake reaches round the ice, in pixels. */
    public float iceWakeRadius() {
        return this.ice.wakeRadius();
    }

    /** The ice that burst lately, for the shards the board draws. */
    public List<ShatterMark> shatterMarks() {
        return this.ice.shatterMarks();
    }

    /** Whether a Release waits for an enemy in reach, or the next freeze it lands sets one off. */
    public boolean releaseReady() {
        return this.brood.releaseReady(this.spec());
    }

    /** How many missiles its nest holds when full. */
    public int nestPlaces() {
        return this.brood.capacity();
    }

    /** The ticks since its last missile left, while they are within {@code window}. */
    public OptionalInt ticksSinceLaunch(int gameTime, int window) {
        return MomentMemory.ticksSince(this.launchedAt, gameTime, window);
    }

    /** The kind of the last missile that left; empty before the first. */
    public Optional<MissileKind> lastLaunched() {
        return this.launchedKind;
    }

    /** The freezes it counted toward its next Release. */
    public int freezesTowardRelease() {
        return this.brood.freezes();
    }

    /** How many freezes set off a Release; none while it owns no Release. */
    public int releaseNeeds() {
        return this.spec().releases() ? ReleaseMechanic.EVERY : 0;
    }

    /** Whether its Alarm sounded on its last turn of this fight. */
    public boolean alarmSounds() {
        return this.brood.alarmSounds();
    }

    /** The look its stones give it: the last one it took. */
    public AerieLook look() {
        return this.spec().look();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitAerieTower(tower, this);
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
            float radius = this.shot.stats().value(TowerStat.HUNT_RADIUS) * AerieTower.this.site.cellPixels();
            List<EnemyMob> near = InRangeTargetQuery.visible(x, y, radius)
                    .matching(AerieTower.this.enemies).stream()
                    .filter(enemy -> !enemy.hasEffect(EffectKind.FREEZE))
                    .toList();
            Optional<EnemyMob> next = MissileAim.soonestOut(near)
                    .or(() -> Optional.of(this.pick).filter(EnemyMob::validTarget));
            next.ifPresent(enemy -> {
                this.pick = enemy;
                this.frozenAtPick = enemy.hasEffect(EffectKind.FREEZE);
            });
            return next;
        }

        @Override
        public void land(EnemyMob target, int gameTime) {
            AerieTower.this.impact.land(target, this.shot.kind(), this.shot.stats());
        }

        @Override
        public void arriveHome() {
            AerieTower.this.brood.arriveHome(this.shot.kind());
        }
    }
}
