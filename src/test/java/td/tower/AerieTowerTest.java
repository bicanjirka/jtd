package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.effect.StackingDebuff;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.OnceTrigger;
import td.enemy.Rank;
import td.enemy.SpawnEnemiesAction;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.FinishLine;
import td.path.Vec2;
import td.spell.AutoCaster;
import td.stat.DisruptionPenalty;
import td.stat.TowerFreeze;
import td.term.Term;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityUnits;
import td.tower.aerie.AerieLook;
import td.tower.aerie.AerieMechanic;
import td.tower.aerie.AerieTower;
import td.tower.aerie.AlarmMechanic;
import td.tower.aerie.BloodstoneMechanic;
import td.tower.aerie.FeedingMechanic;
import td.tower.aerie.IceWakeMark;
import td.tower.aerie.IceWakeMechanic;
import td.tower.aerie.MissileKind;
import td.tower.aerie.MoonstoneMechanic;
import td.tower.aerie.ReleaseMechanic;
import td.tower.aerie.RichBroodMechanic;
import td.tower.aerie.RingMark;
import td.tower.aerie.SecondMissileMechanic;
import td.tower.aerie.ShatterMechanic;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

class AerieTowerTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Well inside its range. */
    private static final int OUT = 2 * SCALE;

    private GameWorld context = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    private static final UpgradeNode WIDER_NEST = UpgradeNode.of("test.wider_nest", "Wider Nest", 1)
            .withModifiers(TowerModifiers.nestCapacity(2));
    private static final UpgradeNode RELEASE = UpgradeNode.of("test.release", "Release", 1);
    private static final UpgradeNode FEEDING = UpgradeNode.of("test.feeding", "Feeding", 1);
    private static final UpgradeNode RUBY = UpgradeNode.of("test.ruby", "Ruby", 1)
            .withModifiers(TowerModifiers.secondMissileDamage(20f));
    private static final UpgradeNode SHADE = UpgradeNode.of("test.shade", "Shade", 1)
            .withModifiers(TowerModifiers.secondMissileDamage(20f));
    private static final UpgradeNode ICE_WAKE = UpgradeNode.of("test.ice_wake", "Ice Wake", 1);
    private static final UpgradeNode SHATTER = UpgradeNode.of("test.shatter", "Shatter", 1)
            .withModifiers(TowerModifiers.shatterDamage(8f));
    private static final UpgradeNode RICH = UpgradeNode.of("test.rich", "Rich", 1);
    private static final UpgradeNode MOONSTONE = UpgradeNode.of("test.moonstone", "Moonstone", 1);
    private static final UpgradeNode BLOODSTONE = UpgradeNode.of("test.bloodstone", "Bloodstone", 1);
    private static final float ALARM_FASTER = 0.75f;
    private static final UpgradeNode ALARM = UpgradeNode.of("test.alarm", "Alarm", 1);
    private static final MechanicCatalogue<AerieMechanic> MECHANICS = MechanicCatalogue.of(
            entry(RELEASE.id(), ReleaseMechanic::new),
            entry(FEEDING.id(), FeedingMechanic::new),
            entry(RUBY.id(), () -> new SecondMissileMechanic(MissileKind.RUBY, AerieLook.RUBY)),
            entry(SHADE.id(), () -> new SecondMissileMechanic(MissileKind.SHADE, AerieLook.SHADE)),
            entry(ICE_WAKE.id(), IceWakeMechanic::new),
            entry(SHATTER.id(), ShatterMechanic::new),
            entry(RICH.id(), RichBroodMechanic::new),
            entry(MOONSTONE.id(), MoonstoneMechanic::new),
            entry(BLOODSTONE.id(), BloodstoneMechanic::new),
            entry(ALARM.id(), () -> new AlarmMechanic(ALARM_FASTER)));

    private ComposedTower<AerieTower> towerWith(UpgradeNode... nodes) {
        return TowerFixtures.aerieOwning(this.context, 3, 3, UpgradeTree.of(nodes), MECHANICS);
    }

    /** A walking enemy {@code dx}, {@code dy} from the tower. */
    private FakeEnemyMob enemyAt(ComposedTower<AerieTower> tower, double dx, double dy) {
        return FakeEnemyMob.at(tower.getX() + dx, tower.getY() + dy).movingAt(1f);
    }

    private void enemies(EnemyMob... enemies) {
        this.context.enemies().setEnemies(enemies);
    }

    /** Ticks the tower until a missile is in the air. */
    private void launch(ComposedTower<AerieTower> tower) {
        for (int i = 0; i < 200 && this.context.projectiles().getProjectiles().isEmpty(); i++) {
            tower.doTick(this.tick++);
        }
    }

    /** Launches a missile and flies it until it lands. */
    private void landOne(ComposedTower<AerieTower> tower) {
        this.launch(tower);
        TowerFixtures.flyProjectilesToCompletion(this.context);
    }

    /** Lands {@code count} missiles, each on a fresh enemy it freezes. */
    private void landFreezes(ComposedTower<AerieTower> tower, int count) {
        for (int i = 0; i < count; i++) {
            this.enemies(this.enemyAt(tower, OUT, 0));
            this.landOne(tower);
        }
    }

    /** Lands the Frost missiles ahead of the nest's first second-kind missile, each on a fresh enemy. */
    private void spendTheFrostAhead(ComposedTower<AerieTower> tower) {
        while (tower.kind().nestMissiles().getFirst() == MissileKind.FROST) {
            this.landFreezes(tower, 1);
        }
    }

    /** What the next {@code kind} missile deals a fresh enemy, after landing the others ahead of it. */
    private int hitOf(ComposedTower<AerieTower> tower, MissileKind kind) {
        tower.readyForWave();
        while (tower.kind().nestMissiles().getFirst() != kind) {
            this.landFreezes(tower, 1);
        }
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.enemies(target);
        this.landOne(tower);
        return target.onlyHitAmount();
    }

    /** The ticks until the nest takes in a missile, with no enemy about. */
    private int ticksToTheNextLoad(ComposedTower<AerieTower> tower) {
        this.enemies();
        int before = tower.kind().nestMissiles().size();
        int ticks = 0;
        while (tower.kind().nestMissiles().size() == before && ticks < 200) {
            tower.doTick(this.tick++);
            ticks++;
        }
        return ticks;
    }

    @Test
    void theNestLoadsWithNoEnemyInRangeUpToItsSize() {
        ComposedTower<AerieTower> tower = this.towerWith();

        for (int i = 0; i < 500; i++) {
            tower.doTick(this.tick++);
        }

        assertThat(tower.kind().nestMissiles()).hasSize(3);
        assertThat(this.context.projectiles().getProjectiles()).isEmpty();
    }

    @Test
    void theNestCountsItsMissilesFrontFirstInItsPlacesAndTheNextLoadComingWhileItHasRoom() {
        ComposedTower<AerieTower> tower = this.slowTower(2);
        HeldCount full = tower.liveReadout().counts().getFirst();
        List<Term> held = tower.kind().nestMissiles().stream().<Term>map(MissileKind::term).toList();
        this.landFreezes(tower, 1);
        this.ticksToTheNextLoad(tower);
        this.landFreezes(tower, 1);
        tower.doTick(this.tick++);

        HeldCount loading = tower.liveReadout().counts().getFirst();

        assertThat(full.units()).isEqualTo(held).hasSize(full.places());
        assertThat(full.coming()).isZero();
        assertThat(loading.units()).hasSize(tower.kind().nestMissiles().size()).hasSizeLessThan(loading.places());
        assertThat(loading.places()).isEqualTo(full.places());
        assertThat(loading.coming()).isBetween(0f, 1f).isPositive().isLessThan(1f);
    }

    @Test
    void everyWaveStartsWithTheNestFull() {
        ComposedTower<AerieTower> tower = this.towerWith(WIDER_NEST);

        tower.readyForWave();

        assertThat(tower.kind().nestMissiles()).hasSize(5);
    }

    @Test
    void storedMissilesLaunchAGapApart() {
        ComposedTower<AerieTower> tower = this.towerWith();
        tower.readyForWave();
        this.enemies(this.enemyAt(tower, OUT, 0));

        tower.doTick(1);
        int afterFirst = this.context.projectiles().getProjectiles().size();
        for (int t = 2; t <= 4; t++) {
            tower.doTick(t);
        }
        int beforeGap = this.context.projectiles().getProjectiles().size();
        tower.doTick(5);

        assertThat(afterFirst).isEqualTo(1);
        assertThat(beforeGap).isEqualTo(1);
        assertThat(this.context.projectiles().getProjectiles()).hasSize(2);
    }

    @Test
    void aMissileGoesForTheEnemyThatWouldLeaveSoonest() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob slowNearTheExit = this.enemyAt(tower, OUT, 0).withDistanceToExit(100).movingAt(0.5f);
        FakeEnemyMob fastFarBack = this.enemyAt(tower, -OUT, 0).withDistanceToExit(400).movingAt(4f);
        this.enemies(slowNearTheExit, fastFarBack);

        this.landOne(tower);

        assertThat(fastFarBack.hits()).hasSize(1);
        assertThat(slowNearTheExit.hits()).isEmpty();
    }

    @Test
    void theEnemyAMissileHitsTakesMagicAndIsFrozen() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.enemies(target);

        this.landOne(tower);

        assertThat(target.onlyHitAmount()).isEqualTo(tower.parts().published().stats().damage());
        assertThat(target.hits().getFirst().type()).isEqualTo(DamageType.MAGIC);
        assertThat(target.hasEffect(EffectKind.FREEZE)).isTrue();
    }

    @Test
    void aHitAShieldTakesWholeFreezesNothing() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob shielded = this.enemyAt(tower, OUT, 0).shieldingEveryHit();
        this.enemies(shielded);

        this.landOne(tower);

        assertThat(shielded.hits()).hasSize(1);
        assertThat(shielded.hasEffect(EffectKind.FREEZE)).isFalse();
    }

    @Test
    void aMissileLandsWithTheStatsItWasLaunchedWithThoughTheChargeItSpentIsGone() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.enemies(target);
        tower.parts().statuses().grant(TowerStatus.nextShots(TowerTerm.HASTE, 1, TowerModifiers.damageTimes(3f)));
        int charged = tower.parts().published().stats().damage();

        this.landOne(tower);

        assertThat(tower.parts().published().stats().damage()).isLessThan(charged);
        assertThat(target.onlyHitAmount()).isEqualTo(charged);
    }

    @Test
    void aMissileWhoseEnemyIsFrozenInFlightTurnsToAnUnfrozenOneCloseBy() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob first = this.enemyAt(tower, OUT, 0).withDistanceToExit(10);
        FakeEnemyMob beside = this.enemyAt(tower, SCALE / 2.0, SCALE / 2.0).withDistanceToExit(500);
        this.enemies(first, beside);
        this.launch(tower);

        first.applyEffect(Effect.freeze(100, DamageSink.none()));
        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(first.hits()).isEmpty();
        assertThat(beside.hits()).hasSize(1);
    }

    @Test
    void aMissileWhoseEnemyIsFrozenInFlightStaysOnItWhenNothingElseWalksCloseBy() {
        ComposedTower<AerieTower> tower = this.towerWith();
        FakeEnemyMob only = this.enemyAt(tower, OUT, 0);
        this.enemies(only);
        this.launch(tower);

        only.applyEffect(Effect.freeze(100, DamageSink.none()));
        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(only.hits()).isNotEmpty();
    }

    /**
     * Whether a missile whose enemy is gone at once finds one half a cell past the bare tower's hunt, with
     * {@code wider} cells more.
     */
    private boolean huntsHalfACellPastTheBareHunt(float wider) {
        this.context = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
        ComposedTower<AerieTower> tower = this.towerWith();
        double off = (tower.parts().published().stats().value(TowerStat.HUNT_RADIUS) + 0.5) * SCALE;
        TowerFixtures.buffed(tower, this.context, TowerModifiers.huntRadius(wider));
        FakeEnemyMob first = this.enemyAt(tower, OUT, 0).withDistanceToExit(10);
        FakeEnemyMob beyond = this.enemyAt(tower, -off, 0).withDistanceToExit(500);
        this.enemies(first, beyond);
        tower.doTick(this.tick++);

        first.invalidate();
        TowerFixtures.flyProjectilesToCompletion(this.context);
        return !beyond.hits().isEmpty();
    }

    @Test
    void aMissileHuntsAsFarRoundItselfAsItsHuntRadius() {
        boolean bare = this.huntsHalfACellPastTheBareHunt(0f);
        boolean wider = this.huntsHalfACellPastTheBareHunt(1f);

        assertThat(bare).isFalse();
        assertThat(wider).isTrue();
    }

    @Test
    void aMissileWithNothingLeftToHuntFliesHomeIntoTheNest() {
        ComposedTower<AerieTower> tower = this.towerWith();
        tower.readyForWave();
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.enemies(target);
        tower.doTick(this.tick++);
        int left = tower.kind().nestMissiles().size();

        target.invalidate();
        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(target.hits()).isEmpty();
        assertThat(tower.kind().nestMissiles()).hasSize(left + 1);
    }

    @Test
    void theFreezeBeforeAReleaseShowsAsABuffAndTheCountAsTheNodesProgress() {
        ComposedTower<AerieTower> tower = this.towerWith(RELEASE);

        this.landFreezes(tower, ReleaseMechanic.EVERY - 1);

        assertThat(tower.kind().releaseReady()).isTrue();
        assertThat(tower.liveReadout().conditions()).extracting(TowerBuffState::term).contains(TowerTerm.RELEASE);
        assertThat(tower.liveReadout().progress()).contains(new NodeProgress(RELEASE.id(),
                ReleaseMechanic.EVERY - 1, ReleaseMechanic.EVERY));
    }

    @Test
    void aWaveStartsTheReleaseCountAtNone() {
        ComposedTower<AerieTower> tower = this.towerWith(RELEASE);
        this.landFreezes(tower, ReleaseMechanic.EVERY - 1);

        tower.readyForWave();

        assertThat(tower.kind().releaseReady()).isFalse();
    }

    @Test
    void aReleaseSendsAsManyMissilesAsTheNestHoldsAtOnceEachAtADifferentEnemySoonestOutFirst() {
        ComposedTower<AerieTower> tower = this.towerWith(RELEASE);
        int size = Math.round(tower.parts().published().stats().value(TowerStat.NEST_CAPACITY));
        this.landFreezes(tower, ReleaseMechanic.EVERY);
        FakeEnemyMob[] crowd = new FakeEnemyMob[size + 1];
        for (int i = 0; i < crowd.length; i++) {
            double angle = 2 * Math.PI * i / crowd.length;
            crowd[i] = this.enemyAt(tower, Math.cos(angle) * OUT, Math.sin(angle) * OUT).withDistanceToExit(100 + i);
        }
        this.enemies(crowd);

        tower.doTick(this.tick++);
        int launched = this.context.projectiles().getProjectiles().size();
        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(launched).isEqualTo(size);
        for (int i = 0; i < size; i++) {
            assertThat(crowd[i].hits()).hasSize(1);
        }
        assertThat(crowd[size].hits()).isEmpty();
    }

    @Test
    void aReleaseWithFewerEnemiesThanMissilesGoesRoundThemAgainSoALoneOneTakesEveryMissile() {
        ComposedTower<AerieTower> tower = this.towerWith(RELEASE);
        int size = Math.round(tower.parts().published().stats().value(TowerStat.NEST_CAPACITY));
        this.landFreezes(tower, ReleaseMechanic.EVERY);
        FakeEnemyMob lone = this.enemyAt(tower, OUT, 0);
        this.enemies(lone);

        tower.doTick(this.tick++);
        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(lone.hits()).hasSize(size);
    }

    @Test
    void aReleaseDueWithNoEnemyInRangeWaitsFullyCountedAndGoesOffAtTheFirstEnemyInRange() {
        ComposedTower<AerieTower> tower = this.towerWith(RELEASE);
        int size = Math.round(tower.parts().published().stats().value(TowerStat.NEST_CAPACITY));
        this.landFreezes(tower, ReleaseMechanic.EVERY);
        this.enemies();
        for (int i = 0; i < 100; i++) {
            tower.doTick(this.tick++);
        }
        int launchedWhileEmpty = this.context.projectiles().getProjectiles().size();
        boolean readyWhileEmpty = tower.kind().releaseReady();
        List<NodeProgress> progressWhileEmpty = tower.liveReadout().progress();

        this.enemies(this.enemyAt(tower, OUT, 0));
        tower.doTick(this.tick++);

        assertThat(launchedWhileEmpty).isZero();
        assertThat(readyWhileEmpty).isTrue();
        assertThat(progressWhileEmpty).contains(new NodeProgress(RELEASE.id(), ReleaseMechanic.EVERY,
                ReleaseMechanic.EVERY));
        assertThat(this.context.projectiles().getProjectiles()).hasSizeGreaterThanOrEqualTo(size);
        assertThat(tower.kind().freezesTowardRelease()).isZero();
    }

    /**
     * A tower in a fresh world loading as slowly as a tower can, with room for {@code room} more missiles, its nest
     * full and the load after its first launch about to start.
     */
    private ComposedTower<AerieTower> slowTower(int room, UpgradeNode... nodes) {
        this.context = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
        this.tick = 1;
        ComposedTower<AerieTower> tower = TowerFixtures.buffed(this.towerWith(nodes), this.context,
                TowerModifiers.attackSpeed(-0.75f).plus(TowerModifiers.nestCapacity(room)));
        tower.readyForWave();
        return tower;
    }

    /** About the ticks a slow tower takes to load one missile: what is left of a load just begun. */
    private int slowLoadTicks() {
        ComposedTower<AerieTower> tower = this.slowTower(0);
        this.landFreezes(tower, 1);
        this.ticksToTheNextLoad(tower);
        this.landFreezes(tower, 1);
        return this.ticksToTheNextLoad(tower);
    }

    /** The ticks left of the load in progress once {@code freezes} freezes landed, each on a fresh enemy. */
    private int ticksLeftAfter(int freezes, UpgradeNode... nodes) {
        ComposedTower<AerieTower> tower = this.slowTower(freezes, nodes);
        this.landFreezes(tower, freezes);
        return this.ticksToTheNextLoad(tower);
    }

    @Test
    void feedingBringsTheNextLoadSoonerForEveryFreezeHoweverManyFedItAlready() {
        int freezes = this.slowLoadTicks() / (2 * FeedingMechanic.FED_TICKS) + 2;
        int plain = this.ticksLeftAfter(freezes);

        int fed = this.ticksLeftAfter(freezes, FEEDING);

        assertThat(plain - fed).isEqualTo(freezes * FeedingMechanic.FED_TICKS);
    }

    @Test
    void aRubyDealsItsBonusOnTopOfTheTowersDamageAndFreezesWhatIsImmuneToFreezing() {
        ComposedTower<AerieTower> tower = this.towerWith(RUBY);
        tower.readyForWave();
        this.spendTheFrostAhead(tower);
        FakeEnemyMob immune = this.enemyAt(tower, OUT, 0).immuneTo(EffectKind.FREEZE);
        this.enemies(immune);

        this.landOne(tower);

        assertThat(immune.onlyHitAmount()).isEqualTo(
                Math.round(tower.parts().published().stats().damage() + tower.parts().published().stats().value(TowerStat.SECOND_MISSILE_DAMAGE)));
        assertThat(immune.activeEffects()).anySatisfy(effect -> assertThat(effect.ice()).isEqualTo(IceKind.RUBY));
    }

    @Test
    void aShadeGoesPastAShieldWithItsBonusOnTopOfTheTowersDamageAndFreezes() {
        ComposedTower<AerieTower> tower = this.towerWith(SHADE);
        tower.readyForWave();
        this.spendTheFrostAhead(tower);
        FakeEnemyMob shielded = this.enemyAt(tower, OUT, 0).shieldingEveryHit();
        this.enemies(shielded);

        this.landOne(tower);

        assertThat(shielded.onlyHitAmount()).isEqualTo(
                Math.round(tower.parts().published().stats().damage() + tower.parts().published().stats().value(TowerStat.SECOND_MISSILE_DAMAGE)));
        assertThat(shielded.hasEffect(EffectKind.FREEZE)).isTrue();
    }

    @Test
    void moreSecondMissileDamageMakesASecondMissileHitHarderAndLeavesAFrostHitAlone() {
        ComposedTower<AerieTower> plain = this.towerWith(RUBY);
        int plainFrost = this.hitOf(plain, MissileKind.FROST);
        int plainSecond = this.hitOf(plain, MissileKind.RUBY);
        ComposedTower<AerieTower> charged = TowerFixtures.buffed(this.towerWith(RUBY), this.context,
                TowerModifiers.secondMissileDamage(30f));

        int frostGain = this.hitOf(charged, MissileKind.FROST) - plainFrost;
        int secondGain = this.hitOf(charged, MissileKind.RUBY) - plainSecond;

        assertThat(frostGain).isZero();
        assertThat(DamageUnits.inPoints(secondGain)).isEqualTo(30f);
    }

    @Test
    void aShadeHitStopsRegenerationForAsLongAsItsFreeze() {
        ComposedTower<AerieTower> tower = this.towerWith(SHADE);
        tower.readyForWave();
        this.spendTheFrostAhead(tower);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.enemies(target);

        this.landOne(tower);

        assertThat(target.activeEffect(EffectKind.WITHERED)).hasValueSatisfying(wither -> assertThat(
                wither.remainingTicks()).isEqualTo(target.activeEffect(EffectKind.FREEZE).orElseThrow().remainingTicks()));
    }

    @Test
    void aStrongerMissileOnTheIceTheTowerHoldsTurnsItToItsOwnAndShattersAsItsKindAtTheThaw() {
        ComposedTower<AerieTower> tower = this.towerWith(SHADE, SHATTER);
        tower.readyForWave();
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.5).movingAt(0f);
        this.enemies(target);
        while (tower.kind().nestMissiles().getFirst() == MissileKind.FROST) {
            this.landOne(tower);
        }
        this.landOne(tower);
        IceKind ice = target.activeEffect(EffectKind.FREEZE).orElseThrow().ice();
        this.enemies(target, close);

        target.expire(EffectKind.FREEZE);
        tower.doTick(this.tick++);

        assertThat(ice).isEqualTo(IceKind.SHADE);
        assertThat(close.attackers()).singleElement()
                .satisfies(burst -> assertThat(burst.piercesShields()).isTrue());
    }

    @Test
    void everyWaveStartsTheNestsOrderOver() {
        ComposedTower<AerieTower> tower = this.towerWith(RUBY);
        tower.readyForWave();
        List<MissileKind> first = tower.kind().nestMissiles();
        this.landFreezes(tower, 1);

        tower.readyForWave();

        assertThat(first).contains(MissileKind.RUBY);
        assertThat(tower.kind().nestMissiles()).isEqualTo(first);
    }

    @Test
    void aMissileOfAKindNoLongerOwnedLeavesTheNest() {
        ComposedTower<AerieTower> tower = this.towerWith(RUBY);
        tower.readyForWave();

        tower.downgrade(RUBY);
        tower.doTick(this.tick++);

        assertThat(tower.kind().nestMissiles()).isNotEmpty().containsOnly(MissileKind.FROST);
    }

    @Test
    void anIceWakeChillsTheEnemiesCloseToTheIceWhileItHolds() {
        ComposedTower<AerieTower> tower = this.towerWith(ICE_WAKE);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.3).movingAt(0f);
        FakeEnemyMob far = this.enemyAt(tower, OUT, SCALE * 2).movingAt(0f);
        this.enemies(frozen, close, far);
        this.landOne(tower);

        tower.doTick(this.tick++);

        assertThat(frozen.hasEffect(EffectKind.FREEZE)).isTrue();
        assertThat(close.hasEffect(EffectKind.CHILL)).isTrue();
        assertThat(far.hasEffect(EffectKind.CHILL)).isFalse();
    }

    @Test
    void aShatterBurstsOnTheEnemiesAroundAsTheFreezeEnds() {
        ComposedTower<AerieTower> tower = this.towerWith(SHATTER);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.5).movingAt(0f);
        FakeEnemyMob far = this.enemyAt(tower, OUT, SCALE * 2).movingAt(0f);
        this.enemies(frozen, close, far);
        this.landOne(tower);
        tower.doTick(this.tick++);
        List<Integer> beforeThaw = List.of(frozen.hits().size(), close.hits().size(), far.hits().size());

        frozen.expire(EffectKind.FREEZE);
        tower.doTick(this.tick++);

        assertThat(beforeThaw).containsExactly(1, 0, 0);
        assertThat(close.hits()).hasSize(1);
        assertThat(far.hits()).isEmpty();
        assertThat(frozen.hits()).hasSize(1);
    }

    @Test
    void theBurstOfAWavesLastTickIsKeptPastItsEndAndForgottenInTime() {
        ComposedTower<AerieTower> tower = this.towerWith(SHATTER);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        this.enemies(frozen);
        this.landOne(tower);
        frozen.expire(EffectKind.FREEZE);
        int burstAt = this.tick;
        tower.doTick(this.tick++);

        tower.endWave();
        this.enemies();
        List<ShatterMark> after = tower.kind().shatterMarks();
        while (this.tick <= burstAt + MomentMemory.TICKS) {
            tower.doTick(this.tick++);
        }

        assertThat(after).extracting(ShatterMark::startedAtTick).containsExactly(burstAt);
        assertThat(tower.kind().shatterMarks()).isEmpty();
    }

    @Test
    void aShatterDealsItsOwnFlatDamageWhateverTheMissileDealt() {
        int plain = this.burstOf(this.towerWith(SHATTER));
        ComposedTower<AerieTower> charged = TowerFixtures.buffed(this.towerWith(SHATTER), this.context,
                TowerModifiers.shatterDamage(30f).plus(TowerModifiers.damage(50f)));

        int gain = this.burstOf(charged) - plain;

        assertThat(DamageUnits.inPoints(gain)).isEqualTo(30f);
    }

    /** What a Shatter deals an enemy beside the one {@code tower} froze, as that freeze ends. */
    private int burstOf(ComposedTower<AerieTower> tower) {
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.5).movingAt(0f);
        this.enemies(frozen);
        this.landOne(tower);
        this.enemies(frozen, close);
        frozen.expire(EffectKind.FREEZE);
        tower.doTick(this.tick++);
        return close.onlyHitAmount();
    }

    @Test
    void anIceWakeShowsRoundEachEnemyTheTowerHoldsFrozenUntilItThaws() {
        ComposedTower<AerieTower> tower = this.towerWith(ICE_WAKE);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        this.enemies(frozen);
        this.landOne(tower);
        tower.doTick(this.tick++);
        List<IceWakeMark> held = tower.kind().iceWakes();

        frozen.expire(EffectKind.FREEZE);
        tower.doTick(this.tick++);

        assertThat(held).containsExactly(new IceWakeMark(new Vec2(frozen.getX(), frozen.getY()), IceKind.FROST));
        assertThat(tower.kind().iceWakes()).isEmpty();
    }
    @Test
    void aFrozenEnemyThatDiesShattersToo() {
        ComposedTower<AerieTower> tower = this.towerWith(SHATTER);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.5).movingAt(0f);
        this.enemies(frozen, close);
        this.landOne(tower);

        frozen.invalidate();
        tower.doTick(this.tick++);

        assertThat(close.hits()).hasSize(1);
    }

    @Test
    void aMissileABlindingFieldMakesMissReportsNoHitSoItsOnHitProcLeavesNoUnravel() {
        this.context = WorldFixtures.newWorldOnBoard(() -> 0.0, SCALE, 20, 20);
        ComposedTower<AerieTower> tower = this.towerWith(UpgradeNode.of("test.unravel", "Unravel", 1)
                .withProc(Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1))));
        this.context.zones().add(Zone.blinding(tower.getX(), tower.getY(), 2 * SCALE, Zone.UNTIL_WAVE_END,
                DisruptionPenalty.blinding(0.75f), ZoneOwner.nobody()));
        FakeEnemyMob enemy = this.enemyAt(tower, OUT, 0);
        this.enemies(enemy);
        tower.beginTick(this.tick);

        this.landOne(tower);

        assertThat(enemy.hits()).isEmpty();
        assertThat(enemy.effectStacks(EffectKind.UNRAVELED)).isZero();
    }

    /** {@code round} over and over, from its start, through {@code tower}'s full nest. */
    private static List<MissileKind> roundThrough(ComposedTower<AerieTower> tower, MissileKind... round) {
        return IntStream.range(0, tower.kind().nestMissiles().size()).mapToObj(i -> round[i % round.length]).toList();
    }

    @Test
    void eachStoneFillsTheNestsPlacesByItsOwnRoundWhicheverNodeCameFirst() {
        ComposedTower<AerieTower> moon = this.towerWith(MOONSTONE, RUBY);
        ComposedTower<AerieTower> blood = this.towerWith(BLOODSTONE, SHADE);
        ComposedTower<AerieTower> richBlood = this.towerWith(BLOODSTONE, RICH, SHADE);

        moon.readyForWave();
        blood.readyForWave();
        richBlood.readyForWave();

        assertThat(moon.kind().nestMissiles()).isNotEmpty().containsExactlyElementsOf(
                roundThrough(moon, MissileKind.FROST, MissileKind.FROST, MissileKind.MOONSTONE));
        assertThat(blood.kind().nestMissiles()).isNotEmpty().containsExactlyElementsOf(
                roundThrough(blood, MissileKind.FROST, MissileKind.RUBY, MissileKind.SHADE));
        assertThat(richBlood.kind().nestMissiles()).isNotEmpty().containsExactlyElementsOf(
                roundThrough(richBlood, MissileKind.RUBY, MissileKind.SHADE));
    }

    @Test
    void aMoonstoneMissileDealsTheSecondMissilesDamageAndNothingMore() {
        ComposedTower<AerieTower> tower = this.towerWith(RUBY, MOONSTONE);
        tower.readyForWave();
        this.spendTheFrostAhead(tower);
        FakeEnemyMob immune = this.enemyAt(tower, OUT, 0).immuneTo(EffectKind.FREEZE);
        this.enemies(immune);

        this.landOne(tower);

        TowerStats stats = tower.parts().published().stats();
        assertThat(immune.onlyHitAmount()).isEqualTo(
                Math.round(stats.damage() + stats.value(TowerStat.SECOND_MISSILE_DAMAGE)));
        assertThat(immune.attackers()).singleElement()
                .satisfies(hit -> assertThat(hit.piercesShields()).isFalse());
        assertThat(immune.hasEffect(EffectKind.FREEZE)).isFalse();
        assertThat(immune.hasEffect(EffectKind.WITHERED)).isFalse();
    }

    @Test
    void aMissilesOnHitProcLandsOnAnEnemyItCouldNotFreeze() {
        ComposedTower<AerieTower> tower = this.towerWith(UpgradeNode.of("test.unravel", "Unravel", 1)
                .withProc(Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1))));
        FakeEnemyMob immune = this.enemyAt(tower, OUT, 0).immuneTo(EffectKind.FREEZE);
        this.enemies(immune);

        this.landOne(tower);

        assertThat(immune.hasEffect(EffectKind.FREEZE)).isFalse();
        assertThat(immune.effectStacks(EffectKind.UNRAVELED)).isEqualTo(1);
    }

    /**
     * The ticks a slow tower owning {@code nodes} takes to load one missile from the start of a load, while
     * {@code elsewhere}, out of its range, is the only enemy on the board.
     */
    private int loadTicksWhile(FakeEnemyMob elsewhere, UpgradeNode... nodes) {
        ComposedTower<AerieTower> tower = this.slowTower(0, nodes);
        this.landFreezes(tower, 1);
        this.ticksToTheNextLoad(tower);
        this.landFreezes(tower, 1);
        this.enemies(elsewhere);
        int before = tower.kind().nestMissiles().size();
        int ticks = 0;
        while (tower.kind().nestMissiles().size() == before && ticks < 400) {
            tower.doTick(this.tick++);
            ticks++;
        }
        return ticks;
    }

    /** An enemy well out of range of a tower at the fixtures' cell, {@code cells} from its exit. */
    private FakeEnemyMob outOfRangeAt(float cells) {
        return FakeEnemyMob.at(17 * SCALE, 17 * SCALE).withDistanceToExit(cells * SCALE);
    }

    @Test
    void theAlarmSpeedsLoadingOnlyWhileAnEnemyIsAboutToLeakOrWithinItsReachOfAnExit() {
        float slowRate = 1f - 0.75f;
        double faster = slowRate / (slowRate + ALARM_FASTER);
        int plain = this.loadTicksWhile(this.outOfRangeAt(FinishLine.REACH_CELLS / 2));

        int far = this.loadTicksWhile(this.outOfRangeAt(FinishLine.REACH_CELLS + 1).atPathShare(0.5f), ALARM);
        int near = this.loadTicksWhile(this.outOfRangeAt(FinishLine.REACH_CELLS / 2).atPathShare(0.5f), ALARM);
        int aboutToLeak = this.loadTicksWhile(this.outOfRangeAt(FinishLine.REACH_CELLS * 5)
                .atPathShare(FinishLine.SHARE), ALARM);

        assertThat(far).isEqualTo(plain);
        assertThat((double) near).isCloseTo(plain * faster, within(2.0));
        assertThat((double) aboutToLeak).isCloseTo(plain * faster, within(2.0));
    }

    @Test
    void twoAeriesAskingOnOneTickBothHearTheAlarm() {
        ComposedTower<AerieTower> first = this.towerWith(ALARM);
        ComposedTower<AerieTower> second = TowerFixtures.aerieOwning(this.context, 15, 3, UpgradeTree.of(ALARM),
                MECHANICS);
        this.enemies(this.outOfRangeAt(FinishLine.REACH_CELLS / 2).atPathShare(0.5f));

        first.doTick(this.tick);
        second.doTick(this.tick);

        assertThat(first.kind().alarmSounds()).isTrue();
        assertThat(second.kind().alarmSounds()).isTrue();
    }

    @Test
    void aFreezeEndingBurstsOnlyForTheTowerWhoseIceItWas() {
        ComposedTower<AerieTower> tower = this.towerWith(SHATTER);
        ComposedTower<AerieTower> other = TowerFixtures.aerieOwning(this.context, 15, 15, UpgradeTree.of(SHATTER),
                MECHANICS);
        FakeEnemyMob frozen = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob close = this.enemyAt(tower, OUT, SCALE * 0.5).movingAt(0f);
        this.enemies(frozen);
        this.landOne(tower);
        this.enemies(frozen, close);

        frozen.expire(EffectKind.FREEZE);
        tower.doTick(this.tick);
        other.doTick(this.tick++);

        assertThat(close.hits()).hasSize(1);
        assertThat(other.kind().shatterMarks()).isEmpty();
    }

    /** What the one ability of {@code tower} holds. */
    private static AbilityUnits barOf(Tower tower) {
        return tower.abilities().getFirst().bar().fill();
    }

    /** One turn of {@code tower} on {@code tick}, the house caster casting its spell first if it is ready. */
    private static void turn(ComposedTower<?> tower, int tick) {
        tower.beginTick(tick);
        AutoCaster.castAtOwnAim(tower);
        tower.doTick(tick);
    }

    /** A Moonstone Aerie at {@code x}, {@code y}, its bar full. */
    private ComposedTower<AerieTower> moonstoneAt(int x, int y) {
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(this.context, x, y, UpgradeTree.of(MOONSTONE),
                MECHANICS);
        tower.fillAbilityBars();
        return tower;
    }

    @Test
    void theEaglesTakeTheVisibleEnemyNearestItsExitAtItsLanesEndThatIsNoBoss() {
        ComposedTower<AerieTower> tower = this.moonstoneAt(3, 3);
        FakeEnemyMob taken = this.outOfRangeAt(FinishLine.REACH_CELLS / 2);
        FakeEnemyMob further = this.outOfRangeAt(FinishLine.REACH_CELLS - 0.5f);
        FakeEnemyMob boss = this.outOfRangeAt(FinishLine.REACH_CELLS / 4).ranked(Rank.BOSS);
        FakeEnemyMob hidden = this.outOfRangeAt(FinishLine.REACH_CELLS / 4).hidden();
        FakeEnemyMob notThere = this.outOfRangeAt(FinishLine.REACH_CELLS + 1);
        this.enemies(further, boss, hidden, taken, notThere);

        turn(tower, this.tick++);

        assertThat(taken.isCarried()).isTrue();
        assertThat(List.of(further, boss, hidden, notThere)).noneMatch(FakeEnemyMob::isCarried);
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.none());
    }

    @Test
    void thePlayersEaglesTakeOnlyAnEnemyNearItsExitThatIsNoBossAndNobodyCarriesAlready() {
        ComposedTower<AerieTower> tower = this.moonstoneAt(3, 3);
        float near = MoonstoneMechanic.NEAR_EXIT_CELLS - 0.5f;
        FakeEnemyMob far = this.outOfRangeAt(MoonstoneMechanic.NEAR_EXIT_CELLS + 0.5f).atPathShare(0.5f);
        FakeEnemyMob boss = this.outOfRangeAt(near).ranked(Rank.BOSS);
        FakeEnemyMob carried = this.outOfRangeAt(near);
        carried.carryBack(0, SCALE, 1);
        FakeEnemyMob taken = this.outOfRangeAt(near).atPathShare(0.5f);
        this.enemies(far, boss, carried, taken);
        SpellCaster caster = tower.spellCaster().orElseThrow();
        tower.beginTick(this.tick);

        List<Boolean> refused = Stream.of(far, boss, carried)
                .map(enemy -> caster.cast(SpellAim.on(enemy))).toList();
        AbilityUnits afterRefusals = barOf(tower);
        boolean cast = caster.cast(SpellAim.on(taken));

        assertThat(refused).containsOnly(false);
        assertThat(afterRefusals).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
        assertThat(cast).isTrue();
        assertThat(taken.isCarried()).isTrue();
        assertThat(List.of(far, boss)).noneMatch(FakeEnemyMob::isCarried);
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.none());
    }

    @Test
    void thePlayersIceShockwaveCastsWithNoEnemyInReachAndNoOtherIsReadyWhileItsRingGrows() {
        ComposedTower<AerieTower> tower = this.towerWith(BLOODSTONE);
        tower.fillAbilityBars();
        this.enemies();
        SpellCaster caster = tower.spellCaster().orElseThrow();
        tower.beginTick(this.tick);

        boolean cast = caster.cast(SpellAim.at(new Vec2(0, 0)));
        tower.fillAbilityBars();

        assertThat(cast).isTrue();
        assertThat(tower.kind().spellMarks().rings()).hasSize(1);
        assertThat(caster.offer().ready()).isFalse();
        assertThat(caster.cast(SpellAim.at(new Vec2(0, 0)))).isFalse();
    }

    @Test
    void twoAeriesNeverSendEaglesForOneEnemy() {
        ComposedTower<AerieTower> first = this.moonstoneAt(3, 3);
        ComposedTower<AerieTower> second = this.moonstoneAt(15, 3);
        FakeEnemyMob nearest = this.outOfRangeAt(FinishLine.REACH_CELLS / 4);
        FakeEnemyMob next = this.outOfRangeAt(FinishLine.REACH_CELLS / 2);
        this.enemies(nearest, next);

        turn(first, this.tick);
        turn(second, this.tick++);

        assertThat(nearest.isCarried()).isTrue();
        assertThat(next.isCarried()).isTrue();
    }

    @Test
    void aSpellCastsOnlyWithAFullBarAndATargetAndPaysOnlyWhenItCasts() {
        ComposedTower<AerieTower> tower = this.towerWith(BLOODSTONE);
        FakeEnemyMob near = this.enemyAt(tower, OUT, 0);
        tower.parts().abilityBars().earn(AbilityUnits.of(4.5f));
        this.enemies(near);
        turn(tower, this.tick++);
        List<RingMark> withPartOfABar = tower.kind().spellMarks().rings();
        tower.fillAbilityBars();
        this.enemies();
        turn(tower, this.tick++);
        List<RingMark> noTarget = tower.kind().spellMarks().rings();
        AbilityUnits waiting = barOf(tower);
        this.enemies(near);

        turn(tower, this.tick++);

        assertThat(withPartOfABar).isEmpty();
        assertThat(noTarget).isEmpty();
        assertThat(waiting).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
        assertThat(tower.kind().spellMarks().rings()).hasSize(1);
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.none());
    }

    @Test
    void theEaglesKeepAFullBarWhileNobodyStandsAtALanesEnd() {
        ComposedTower<AerieTower> tower = this.moonstoneAt(3, 3);
        this.enemies(this.enemyAt(tower, OUT, 0), this.outOfRangeAt(FinishLine.REACH_CELLS + 1).atPathShare(0.5f));

        for (int i = 0; i < 20; i++) {
            turn(tower, this.tick++);
        }

        assertThat(tower.kind().spellMarks().eagles()).isEmpty();
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
    }

    @Test
    void anEnemyTheEaglesOfAnAerieSoldMeanwhileCarryIsSetDownWhereItIsAndWalksOn() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob runner = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("runner"));
        int t = walkedToItsLanesEnd(world, runner);
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(world, 28, 1, UpgradeTree.of(MOONSTONE), MECHANICS);
        tower.fillAbilityBars();
        turn(tower, t);
        double taken = runner.distanceToExit();
        for (int end = t + 100; t < end && runner.distanceToExit() <= taken; ) {
            t++;
            EnemyFixtures.tickEnemies(world, t, t);
            turn(tower, t);
        }
        double atSale = runner.distanceToExit();
        boolean carriedAtSale = runner.isCarried();

        world.towers().sell(tower);
        List<Double> after = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            t++;
            EnemyFixtures.tickEnemies(world, t, t);
            after.add(runner.distanceToExit());
        }

        assertThat(carriedAtSale).isTrue();
        assertThat(atSale).isGreaterThan(taken);
        assertThat(runner.isCarried()).isFalse();
        assertThat(after).isSortedAccordingTo((a, b) -> Double.compare(b, a));
        assertThat(after.getLast()).isLessThan(atSale);
    }

    /**
     * The ticks left of the load in progress once a ring cast with a full bar has frozen an enemy in range and
     * {@code outOfRange} enemies beyond it.
     */
    private int ticksLeftAfterARing(int outOfRange, UpgradeNode... nodes) {
        ComposedTower<AerieTower> tower = this.slowTower(0, nodes);
        tower.fillAbilityBars();
        List<FakeEnemyMob> ringed = new ArrayList<>();
        ringed.add(this.enemyAt(tower, OUT, 0));
        for (int i = 0; i < outOfRange; i++) {
            ringed.add(this.enemyAt(tower, 6 * SCALE, i * SCALE));
        }
        this.enemies(ringed.toArray(EnemyMob[]::new));
        for (int i = 0; i < 400 && !ringed.stream().allMatch(enemy -> enemy.hasEffect(EffectKind.FREEZE)); i++) {
            turn(tower, this.tick++);
        }
        return this.ticksToTheNextLoad(tower);
    }

    @Test
    void theRingsFreezesFeedTheNest() {
        int outOfRange = 2;
        int plain = this.ticksLeftAfterARing(outOfRange, BLOODSTONE);

        int fed = this.ticksLeftAfterARing(outOfRange, BLOODSTONE, FEEDING);

        assertThat(plain - fed).isEqualTo((outOfRange + 1) * FeedingMechanic.FED_TICKS);
    }

    @Test
    void theRingFreezesAnImmuneEnemyAndOneBehindAShieldCountingForReleaseAndChargingNothing() {
        ComposedTower<AerieTower> tower = this.towerWith(BLOODSTONE, RELEASE);
        tower.fillAbilityBars();
        FakeEnemyMob immune = this.enemyAt(tower, OUT, 0).immuneTo(EffectKind.FREEZE);
        FakeEnemyMob shielded = this.outOfRangeAt(FinishLine.REACH_CELLS * 5).shieldingEveryHit();
        this.enemies(immune, shielded);

        for (int i = 0; i < 1000 && !shielded.hasEffect(EffectKind.FREEZE); i++) {
            turn(tower, this.tick++);
        }

        assertThat(immune.hasEffect(EffectKind.FREEZE)).isTrue();
        assertThat(shielded.hasEffect(EffectKind.FREEZE)).isTrue();
        assertThat(tower.kind().freezesTowardRelease()).isEqualTo(2);
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.none());
    }

    @Test
    void theRingHoldsABossFrozenNoLongerThanItsFreezeMeterLets() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss"), Rank.BOSS);
        int held = 40;
        boss.applyEffect(Effect.freeze(held, DamageSink.none()));
        EnemyFixtures.tickEnemies(world, 1, held + 1);
        int freezeTicks = 300;
        ComposedTower<AerieTower> tower = TowerFixtures.buffed(TowerFixtures.aerieOwning(world, 1, 1,
                UpgradeTree.of(BLOODSTONE), MECHANICS), world, TowerModifiers.freezeDuration(freezeTicks));
        tower.fillAbilityBars();

        for (int t = held + 2; t < held + 200 && !boss.hasEffect(EffectKind.FREEZE); t++) {
            EnemyFixtures.tickEnemies(world, t, t);
            turn(tower, t);
        }

        assertThat(boss.activeEffect(EffectKind.FREEZE)).hasValueSatisfying(freeze ->
                assertThat(freeze.remainingTicks()).isLessThan(freezeTicks));
    }

    /** Freezes {@code tower} from now on, for longer than any test waits. */
    private static void freeze(GameWorld world, ComposedTower<?> tower) {
        world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 0, 100_000));
    }

    @Test
    void aRingAlreadyCastGoesOnOverTheBoardWhileItsTowerIsFrozenAndChargesNothing() {
        ComposedTower<AerieTower> tower = this.towerWith(BLOODSTONE);
        tower.fillAbilityBars();
        FakeEnemyMob near = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob far = this.enemyAt(tower, 10 * SCALE, 0).movingAt(0f);
        this.enemies(near, far);
        turn(tower, this.tick++);
        List<RingMark> cast = tower.kind().spellMarks().rings();
        freeze(this.context, tower);

        for (int i = 0; i < 1000 && !far.hasEffect(EffectKind.FREEZE); i++) {
            turn(tower, this.tick++);
        }

        assertThat(cast).hasSize(1);
        assertThat(tower.isFrozen()).isTrue();
        assertThat(far.hasEffect(EffectKind.FREEZE)).isTrue();
        assertThat(barOf(tower)).isEqualTo(AbilityUnits.none());
    }

    @Test
    void aRingWhoseFightEndedStrikesNobodyAndKeepsNoSpellWaiting() {
        ComposedTower<AerieTower> tower = this.towerWith(BLOODSTONE);
        tower.fillAbilityBars();
        this.enemies(this.enemyAt(tower, OUT, 0));
        turn(tower, this.tick++);
        List<RingMark> cast = tower.kind().spellMarks().rings();
        tower.kind().endFight();
        FakeEnemyMob next = this.enemyAt(tower, 10 * SCALE, 0).movingAt(0f);
        this.enemies(next);
        tower.fillAbilityBars();

        for (int i = 0; i < 1000 && !tower.kind().spellMarks().rings().isEmpty(); i++) {
            turn(tower, this.tick++);
        }

        assertThat(cast).hasSize(1);
        assertThat(tower.kind().spellMarks().rings()).isEmpty();
        assertThat(next.hasEffect(EffectKind.FREEZE)).isFalse();
        assertThat(tower.spellCaster().orElseThrow().offer().ready()).isTrue();
    }

    @Test
    void eaglesSentForABodyThatHatchesOnTheirWayFlyHome() {
        GameWorld rehearsal = WorldFixtures.newWorldOnStraightPath();
        int sentAt = walkedToItsLanesEnd(rehearsal, EnemyFixtures.liveMob(rehearsal, EnemyFixtures.simpleDefinition("egg")));
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("hatchling"));
        DefinedEnemyMob egg = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("egg").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnceTrigger(sentAt + 1), new SpawnEnemiesAction("hatchling", 1, true)))));
        walkedToItsLanesEnd(world, egg);
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(world, 28, 1, UpgradeTree.of(MOONSTONE), MECHANICS);
        tower.fillAbilityBars();
        turn(tower, sentAt);
        int sent = tower.kind().spellMarks().eagles().size();

        for (int t = sentAt + 1; t < sentAt + 200; t++) {
            EnemyFixtures.tickEnemies(world, t, t);
            turn(tower, t);
        }

        assertThat(sent).isPositive();
        assertThat(egg.fate()).isEqualTo(EnemyInspection.Fate.HATCHED);
        assertThat(tower.kind().spellMarks().eagles()).isEmpty();
    }

    /** Walks {@code runner}, alone in {@code world}, until eagles may take it; the tick that comes next. */
    private static int walkedToItsLanesEnd(GameWorld world, DefinedEnemyMob runner) {
        int t = 1;
        for (; t < 2000 && !FinishLine.isAtLanesEnd(runner.pathShare(), runner.distanceToExit(), SCALE); t++) {
            EnemyFixtures.tickEnemies(world, t, t);
        }
        return t;
    }

    @Test
    void eaglesAlreadySentKeepCarryingTheirEnemyWhileTheirTowerIsFrozen() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob runner = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("runner"));
        int t = walkedToItsLanesEnd(world, runner);
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(world, 28, 1, UpgradeTree.of(MOONSTONE), MECHANICS);
        tower.fillAbilityBars();
        turn(tower, t);
        double taken = runner.distanceToExit();
        freeze(world, tower);
        List<Double> carried = new ArrayList<>();

        for (int end = t + 20; t < end; ) {
            t++;
            EnemyFixtures.tickEnemies(world, t, t);
            turn(tower, t);
            carried.add(runner.distanceToExit());
        }

        assertThat(tower.isFrozen()).isTrue();
        assertThat(runner.isCarried()).isTrue();
        assertThat(carried.getLast()).isGreaterThan(taken);
    }
}
