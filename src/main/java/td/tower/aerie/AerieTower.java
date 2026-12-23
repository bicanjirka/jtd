package td.tower.aerie;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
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
import td.tower.TowerKind;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerVisitor;
import td.tower.spell.SpellCaster;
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
    static final int COOLDOWN_MAX = 39;
    private static final float FREEZE_TICKS = 20f;
    private static final float NEST_SIZE = 3f;
    /** How far around itself a missile that lost its enemy looks for another. */
    private static final float HUNT_CELLS = 1f;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.FREEZE_DURATION, FREEZE_TICKS).with(TowerStat.NEST_CAPACITY, NEST_SIZE)
            .with(TowerStat.PROJECTILE_SPEED, MISSILE_SPEED).with(TowerStat.HUNT_RADIUS, HUNT_CELLS)
            .with(TowerStat.SECOND_MISSILE_DAMAGE, 0f).with(TowerStat.SHATTER_DAMAGE, 0f);

    private final TowerSite site;
    private final EnemyRegistry enemies;
    private final ProjectileRoster projectiles;
    private final ShotArming arming;
    private final OwnedMechanics<AerieMechanic> mechanics;
    private final AerieSpecCache specs;
    private final AerieBrood brood;
    private final AerieIce ice;
    private final AerieImpact impact;
    private final AerieSpells spells;
    private final AerieSpellCaster caster;
    private final AerieSheet sheet;
    /** The first and the last tick of its latest stir: a Release, a spell, its Alarm's ticks one after another. */
    private OptionalInt stirBegan = OptionalInt.empty();
    private OptionalInt stirredAt = OptionalInt.empty();
    /** The tick a missile last left the nest. */
    private OptionalInt launchedAt = OptionalInt.empty();
    /** The tick its nest last let everything go at once. */
    private OptionalInt releasedAt = OptionalInt.empty();

    AerieTower(TowerSite site, EnemyRegistry enemies, ProjectileRoster projectiles, ShotArming arming,
               OwnedMechanics<AerieMechanic> mechanics, AerieSpecCache specs, AerieBrood brood, AerieIce ice,
               AerieImpact impact, AerieSpells spells, AerieSpellCaster caster, AerieSheet sheet) {
        this.site = site;
        this.enemies = enemies;
        this.projectiles = projectiles;
        this.arming = arming;
        this.mechanics = mechanics;
        this.specs = specs;
        this.brood = brood;
        this.ice = ice;
        this.impact = impact;
        this.spells = spells;
        this.caster = caster;
        this.sheet = sheet;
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

    private AerieSpec spec() {
        return this.specs.now();
    }

    /** Its spell, once cast, goes on whether or not the tower is frozen. */
    @Override
    public void settle(int gameTime) {
        this.ice.forget(gameTime);
        this.impact.forgetOld(gameTime);
        this.spells.settle();
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.caster.now();
    }

    @Override
    public void standDown(int gameTime) {
        this.brood.standDown();
    }

    @Override
    public void act(int gameTime) {
        AerieSpec spec = this.spec();
        this.ice.settle(spec);
        this.brood.keepOnly(spec);
        List<EnemyMob> inReach = spec.reach().matching(this.enemies);
        if (!inReach.isEmpty() && this.brood.takeReleaseDue()) {
            this.release(spec, inReach);
            this.launchedAt = OptionalInt.of(gameTime);
            this.releasedAt = OptionalInt.of(gameTime);
            this.stir(gameTime);
        }
        this.brood.load(spec);
        if (!inReach.isEmpty()) {
            double ringRadians = this.brood.turnRing();
            if (this.brood.readyToLaunch()) {
                EnemyMob target = MissileAim.soonestOut(inReach).orElseThrow();
                this.launch(this.brood.launch(), target, ringRadians);
                this.launchedAt = OptionalInt.of(gameTime);
            }
        }
        this.brood.advance(spec, gameTime);
        if (this.brood.alarmSounds()) {
            this.spells.earnAlarmTick(spec);
            this.stir(gameTime);
        }
        if (this.spells.castOn(gameTime)) {
            this.stir(gameTime);
        }
    }

    /** A nest that waited with nothing in reach is full, so every wave starts with it full and the count at none. */
    @Override
    public void endFight() {
        this.ice.endFight();
        this.spells.endFight();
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

    /** What was launched: the kind of missile, and the stats it lands with however the tower changes meanwhile. */
    private record Shot(MissileKind kind, TowerStats stats) {
    }

    /** A missile of {@code kind} at {@code target}, leaving the ring at {@code slotRadians} on its orbit. */
    private void launch(MissileKind kind, EnemyMob target, double slotRadians) {
        Shot shot = new Shot(kind, this.arming.beginShot());
        this.projectiles.add(new MissileProjectile(this.site.centerX(), this.site.centerY(), slotRadians + Math.PI / 2,
                target, kind.flight(shot.stats(), this.site), new Guide(shot, target)));
    }

    /** Whether an enemy it may aim at stands in its range. Game loop only. */
    public boolean seesAnEnemy() {
        return this.spells.seesAnEnemy();
    }

    /** The missiles it holds ready, the next to leave first, each of its kind. */
    public List<MissileKind> nestMissiles() {
        return this.brood.missiles();
    }

    /** Where every enemy it holds frozen stands, in the ice it wears, while it has an Ice Wake; none without one. */
    public List<IceWakeMark> iceWakes() {
        return this.ice.wakes(this.spec());
    }

    /** How far an Ice Wake reaches round the ice, in pixels. */
    public float iceWakeRadius() {
        return this.ice.wakeRadius();
    }

    /** Where its eagles fly or carry and its rings of ice grow, for the board. */
    public SpellMarks spellMarks() {
        return this.spells;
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

    /** Something loud on {@code gameTime}: a stir begins, or one that ran on the tick before goes on. */
    private void stir(int gameTime) {
        if (this.stirredAt.isEmpty() || gameTime - this.stirredAt.getAsInt() > 1) {
            this.stirBegan = OptionalInt.of(gameTime);
        }
        this.stirredAt = OptionalInt.of(gameTime);
    }

    /** The ticks since its latest stir began, while within {@code window}. */
    public OptionalInt ticksSinceStirBegan(int gameTime, int window) {
        return MomentMemory.ticksSince(this.stirBegan, gameTime, window);
    }

    /**
     * The ticks since it last did something loud (a Release, a spell, a tick of its Alarm), while within
     * {@code window}.
     */
    public OptionalInt ticksSinceStirred(int gameTime, int window) {
        return MomentMemory.ticksSince(this.stirredAt, gameTime, window);
    }

    /** The ticks since a missile last left it, one of a Release included, while within {@code window}. */
    public OptionalInt ticksSinceLaunched(int gameTime, int window) {
        return MomentMemory.ticksSince(this.launchedAt, gameTime, window);
    }

    /** The ticks since its last Release, while within {@code window}. */
    public OptionalInt ticksSinceReleased(int gameTime, int window) {
        return MomentMemory.ticksSince(this.releasedAt, gameTime, window);
    }

    /** The ticks since its spell last sent eagles, while within {@code window}. */
    public OptionalInt ticksSinceEaglesSent(int gameTime, int window) {
        return this.spells.ticksSinceEaglesSent(gameTime, window);
    }

    /** The missiles that hit in the last moments, the newest last. */
    public List<MissileHit> recentHits() {
        return this.impact.recentHits();
    }

    /** How far the next missile it loads is toward its place, 0 to 1; 0 while the nest is full. */
    public float loadShare() {
        return this.brood.loadShare();
    }

    /** The kind of the next missile it loads. */
    public MissileKind comingMissile() {
        return this.brood.coming(this.spec());
    }

    /** The freezes it counted toward its next Release. */
    public int freezesTowardRelease() {
        return this.brood.freezes();
    }

    /** How many freezes set off a Release; none while it owns no Release. */
    public int releaseNeeds() {
        return this.spec().releases() ? ReleaseMechanic.EVERY : 0;
    }

    /**
     * Whether its Alarm sounds now: it sounded on its last turn of this fight, and the tower has not stood frozen
     * since, as a frozen nest loads nothing.
     */
    public boolean alarmSounds() {
        return this.brood.alarmShows();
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
            AerieTower.this.impact.land(target, this.shot.kind(), this.shot.stats(), gameTime);
        }

        @Override
        public void arriveHome() {
            AerieTower.this.brood.arriveHome(this.shot.kind());
        }
    }
}
