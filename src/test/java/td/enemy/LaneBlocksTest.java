package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A stone on the lanes: no walker steps into it, the crowd waits behind it, and everything else goes where it goes. */
class LaneBlocksTest {

    private static final int SCALE = BoardFixtures.SCALE;
    private static final float SPEED = 2f;
    private static final double STONE_X = 20 * SCALE;
    private static final double RADIUS = 0.5 * SCALE;
    private static final double SPREAD = 2.0 * SCALE;
    private static final double ENTRY = STONE_X - RADIUS;
    /** Long enough for a walker from the lane's start to reach the stone. */
    private static final int REACH_TICKS = (int) Math.ceil(STONE_X / SPEED) + 10;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick = 1;

    private DefinedEnemyMob walker(EnemyDefinitionTweak tweak) {
        return EnemyFixtures.liveMob(this.world, tweak.apply(EnemyFixtures.simpleDefinition("walker").withBaseSpeed(SPEED)));
    }

    private DefinedEnemyMob walker() {
        return this.walker(definition -> definition);
    }

    private LaneBlock stone() {
        LaneBlock stone = new LaneBlock(new Vec2(STONE_X, 0), RADIUS, SPREAD, () -> true);
        this.world.enemies().laneBlocks().stand(stone, this.world.enemies());
        return stone;
    }

    private void walk(int ticks) {
        for (int end = this.tick + ticks; this.tick < end; this.tick++) {
            for (EnemyMob enemy : this.world.enemies().getEnemies()) {
                enemy.doTick(this.tick);
            }
        }
    }

    private static double at(DefinedEnemyMob mob) {
        return mob.motion().distance();
    }

    @Test
    void aWalkerHiddenOrNotWaitsBehindTheStoneWithinItsSpreadAndWalksOnOnceItFalls() {
        DefinedEnemyMob plain = this.walker();
        DefinedEnemyMob hidden = this.walker(definition -> definition.withBase(EnemyStat.STEALTH, 1f));
        LaneBlock stone = this.stone();

        this.walk(REACH_TICKS);
        List<Double> waiting = List.of(at(plain), at(hidden));
        this.world.enemies().laneBlocks().fall(stone);
        this.walk((int) Math.ceil(2 * SPREAD / SPEED));

        assertThat(hidden.isHidden()).isTrue();
        assertThat(waiting).allSatisfy(distance -> assertThat(distance).isBetween(ENTRY - SPREAD, ENTRY));
        assertThat(List.of(at(plain), at(hidden))).allSatisfy(distance -> assertThat(distance).isGreaterThan(STONE_X + RADIUS));
    }

    @Test
    void anAirborneEnemyWalksOverTheStone() {
        DefinedEnemyMob floating = this.walker(definition -> definition.withTraits(List.of(GroundTrait.airborne())));
        this.stone();

        this.walk(REACH_TICKS + (int) Math.ceil(2 * RADIUS / SPEED));

        assertThat(at(floating)).isGreaterThan(STONE_X + RADIUS);
    }

    @Test
    void aCarriedEnemyIsCarriedBackThroughTheStoneThenWaitsBehindIt() {
        DefinedEnemyMob mob = this.walker();
        mob.shoveAlong(STONE_X + 2 * SCALE);
        this.stone();

        mob.carryBack(0, 4 * SCALE, SPEED);
        mob.applyEffect(Effect.freeze(1000, DamageSink.none()));
        for (int i = 0; i < Math.ceil(4 * SCALE / SPEED) + 2; i++) {
            mob.holdUp();
            mob.doTick(this.tick++);
        }
        double carried = at(mob);
        mob.clearEffects();
        this.walk(REACH_TICKS);

        assertThat(carried).isLessThan(ENTRY);
        assertThat(at(mob)).isBetween(ENTRY - SPREAD, ENTRY);
    }

    @Test
    void aWalkerOnlyMarkedForACarryStillWaitsBehindTheStone() {
        DefinedEnemyMob mob = this.walker();
        this.stone();

        mob.carryBack(10 * REACH_TICKS, SCALE, SPEED);
        for (int i = 0; i < REACH_TICKS; i++) {
            mob.holdUp();
            this.walk(1);
        }

        assertThat(mob.isCarried()).isTrue();
        assertThat(at(mob)).isBetween(ENTRY - SPREAD, ENTRY);
    }

    @Test
    void aBleedingWalkerWaitingAtTheStoneBleedsNoFasterThanOneStandingStill() {
        DefinedEnemyMob mob = this.walker();
        this.stone();
        this.walk(REACH_TICKS);
        List<Damage> bled = new ArrayList<>();

        mob.applyEffect(Effect.bleeding(100, 1000, bled::add));
        this.walk(Math.round(TickRate.TICKS_PER_SECOND));

        assertThat((float) bled.stream().mapToInt(Damage::amount).sum()).isCloseTo(100 * Effect.BLEED_LEAST_PACE, within(1f));
    }

    @Test
    void aWalkerShovedPastTheStoneLandsThereAndWalksOn() {
        DefinedEnemyMob mob = this.walker();
        this.stone();
        this.walk(REACH_TICKS);

        mob.shoveAlong(SPREAD + 2 * RADIUS + SCALE);
        double landed = at(mob);
        this.walk(10);

        assertThat(landed).isGreaterThan(STONE_X + RADIUS);
        assertThat(at(mob)).isGreaterThan(landed);
    }

    @Test
    void walkersUnderTheFallingStoneAreShovedBackOutOfItAndABossIsNotMovedAndWalksOut() {
        DefinedEnemyMob under = this.walker();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.simpleDefinition("boss").withBaseSpeed(SPEED), Rank.BOSS);
        under.shoveAlong(STONE_X);
        boss.shoveAlong(STONE_X);

        List<EnemyMob> shoved = this.world.enemies().laneBlocks().stand(new LaneBlock(new Vec2(STONE_X, 0), RADIUS, SPREAD, () -> true),
                this.world.enemies());
        double bossStood = at(boss);
        this.walk((int) Math.ceil(2 * RADIUS / SPEED) + 1);

        assertThat(shoved).containsExactly(under);
        assertThat(at(under)).isLessThan(ENTRY);
        assertThat(bossStood).isEqualTo(STONE_X);
        assertThat(at(boss)).isGreaterThan(STONE_X + RADIUS);
    }

    @Test
    void tenWalkersWaitingStandAtTenPlacesAllWithinTheSpread() {
        List<DefinedEnemyMob> crowd = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            crowd.add(this.walker());
        }
        this.stone();

        this.walk(REACH_TICKS);

        List<Double> places = crowd.stream().map(LaneBlocksTest::at).toList();
        assertThat(places).doesNotHaveDuplicates();
        assertThat(places).allSatisfy(distance -> assertThat(distance).isBetween(ENTRY - SPREAD, ENTRY));
    }

    @Test
    void aWalkerTurnedAboutByTheLaneTurningOverStopsAtTheStoneFromTheOtherSide() {
        DefinedEnemyMob mob = this.walker();
        mob.shoveAlong(STONE_X + 3 * SCALE);
        this.stone();

        LaneTurns.over(this.world, 0f, this.tick);
        this.walk(REACH_TICKS);

        assertThat(mob.position().x()).isBetween(STONE_X + RADIUS, STONE_X + RADIUS + SPREAD);
    }

    /** A change to a test's enemy definition. */
    private interface EnemyDefinitionTweak {
        EnemyDefinition apply(EnemyDefinition definition);
    }
}
