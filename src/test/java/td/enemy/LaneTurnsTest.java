package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A straight lane, from x 0 to x 1000, turned over while enemies walk it. */
class LaneTurnsTest {

    private static final int SPEED = 10;
    private static final int LENGTH = 1000;
    private static final int LIVES = 100;
    private static final float GRACE_CELLS = 3;
    private static final int WITHIN_GRACE = 50;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final Map<DefinedEnemyMob, Integer> leaks = new HashMap<>();
    private int time;

    LaneTurnsTest() {
        this.world.economy().startEconomy(0, LIVES);
    }

    @Test
    void oneThatWalkedPartOfItsLaneWalksThatBackAndLeaksAtItsEntranceForItsLives() {
        DefinedEnemyMob walker = this.mobAt(600);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        this.tickUntilAllLeaked();

        assertThat(this.leaks).containsEntry(walker, 600 / SPEED);
        assertThat(this.world.economy().state().lives()).isEqualTo(LIVES - walker.livesOnLeak());
    }

    @Test
    void oneWithinTheGraceOfItsEntranceWalksOutThereForNothingAndLeaksOnlyAfterTheWholeLane() {
        DefinedEnemyMob walker = this.mobAt(WITHIN_GRACE);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        EnemyFixtures.tickEnemies(this.world, 1, 2 * WITHIN_GRACE / SPEED);
        this.time = 2 * WITHIN_GRACE / SPEED;
        int livesAfterItsEntrance = this.world.economy().state().lives();
        this.tickUntilAllLeaked();

        assertThat(WITHIN_GRACE).isLessThan((int) (GRACE_CELLS * BoardFixtures.SCALE));
        assertThat(livesAfterItsEntrance).isEqualTo(LIVES);
        assertThat(this.leaks.get(walker)).isBetween((WITHIN_GRACE + LENGTH) / SPEED, (WITHIN_GRACE + LENGTH) / SPEED + 2);
        assertThat(this.world.economy().state().lives()).isEqualTo(LIVES - walker.livesOnLeak());
    }

    @Test
    void aBossWalksOnAsItDid() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, this.walking("boss"), Rank.BOSS);
        boss.jumpToDistance(600);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        this.tickUntilAllLeaked();

        assertThat(this.leaks).containsEntry(boss, (LENGTH - 600) / SPEED);
    }

    @Test
    void oneStillToEnterEntersAtWhatWasTheExit() {
        DefinedEnemyMob waiting = new DefinedEnemyMob(this.walking("late"), this.world,
                SpawnParameters.atSlot(10, SPEED, 1, 0), Rank.GRUNT);
        this.world.enemies().add(waiting);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        while (waiting.isInactive()) {
            waiting.doTick(++this.time);
        }

        assertThat(waiting.getX()).isGreaterThan(LENGTH - 2 * SPEED);
    }

    @Test
    void oneStillToEnterAsTheLanesRunForwardAgainEntersAtItsEntrance() {
        DefinedEnemyMob waiting = new DefinedEnemyMob(this.walking("late"), this.world,
                SpawnParameters.atSlot(10, SPEED, 1, 0), Rank.GRUNT);
        this.world.enemies().add(waiting);
        LaneTurns.over(this.world, GRACE_CELLS, this.time);

        LaneTurns.forward(this.world);
        while (waiting.isInactive()) {
            waiting.doTick(++this.time);
        }

        assertThat(waiting.getX()).isLessThan(2 * SPEED);
    }

    @Test
    void afterTheTurnTheOneWithLessLeftToWalkRanksFurtherAlong() {
        DefinedEnemyMob roundAgain = this.mobAt(WITHIN_GRACE);
        DefinedEnemyMob nearItsEntrance = this.mobAt(300);
        DefinedEnemyMob nearItsExit = this.mobAt(900);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);

        List<DefinedEnemyMob> nearestToLeaking = List.of(nearItsEntrance, nearItsExit, roundAgain);
        assertThat(nearestToLeaking).isSortedAccordingTo((a, b) -> Double.compare(a.distanceToExit(), b.distanceToExit()));
        assertThat(nearestToLeaking).isSortedAccordingTo((a, b) -> Integer.compare(b.getProgression(), a.getProgression()));
    }

    @Test
    void aLaneTurnedOverTwiceIsTurnedOnce() {
        DefinedEnemyMob walker = this.mobAt(600);

        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        LaneTurns.over(this.world, GRACE_CELLS, this.time);

        assertThat(walker.distanceToExit()).isCloseTo(600, within(1e-6));
        assertThat(this.world.level().laneAt(0).course().orElseThrow().poseAt(0).position().x()).isCloseTo(LENGTH, within(1e-6));
    }

    @Test
    void aBodyBornOfOneSentRoundByItsEntranceGoesRoundWithIt() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("child"));
        DefinedEnemyMob parent = EnemyFixtures.liveMob(this.world, EnemyFixtures.definitionThatSpawns("parent", "child"));
        parent.jumpToDistance(WITHIN_GRACE);
        LaneTurns.over(this.world, GRACE_CELLS, this.time);

        parent.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        parent.doTick(1);

        DefinedEnemyMob child = this.world.enemies().allOnBoard().stream().filter(mob -> mob.definition().id().equals("child"))
                .findFirst().orElseThrow();
        assertThat(new Vec2(child.getX(), child.getY())).isEqualTo(new Vec2(parent.getX(), parent.getY()));
        assertThat(child.distanceToExit()).isEqualTo(parent.distanceToExit());
    }

    @Test
    void timeTurnedBackAfterTheTurnTakesItBackNoFurtherThanWhereItTurned() {
        DefinedEnemyMob walker = this.mobAt(200);
        EnemyFixtures.tickEnemies(this.world, 1, 70);
        LaneTurns.over(this.world, GRACE_CELLS, this.time);
        double whereItTurned = walker.distanceToExit();
        EnemyFixtures.tickEnemies(this.world, 71, 80);

        walker.motion().turnBack(60);

        assertThat(walker.distanceToExit()).isCloseTo(whereItTurned, within(1e-6));
    }

    @Test
    void oneKilledBeforeTheTurnAndRaisedAfterItWalksTheWayTheBoardDoes() {
        int window = 20;
        int turnAt = 3 * window;
        DefinedEnemyMob walker = this.mobAt(100);
        DefinedEnemyMob keeper = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("keeper").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(turnAt), new TurnBackTimeAction(window)))), Rank.BOSS);
        EnemyFixtures.tickEnemies(this.world, 1, turnAt - window / 2);
        walker.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        EnemyFixtures.tickEnemies(this.world, turnAt - window / 2 + 1, turnAt - window / 4);
        LaneTurns.over(this.world, GRACE_CELLS, this.time);

        EnemyFixtures.tickEnemies(this.world, turnAt - window / 4 + 1, turnAt);

        DefinedEnemyMob risen = Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> mob != walker && mob != keeper).findFirst().orElseThrow();
        assertThat(risen.distanceToExit()).isCloseTo(100 + SPEED * (turnAt - window / 2.0), within(1e-6));
    }

    private EnemyDefinition walking(String id) {
        return EnemyFixtures.simpleDefinition(id).withBaseSpeed(SPEED);
    }

    private DefinedEnemyMob mobAt(double distance) {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.walking("walker"));
        mob.jumpToDistance(distance);
        return mob;
    }

    private void tickUntilAllLeaked() {
        for (int t = 0; t < 3 * LENGTH && this.world.enemies().aliveCount() > 0; t++) {
            this.time++;
            for (EnemyMob enemy : this.world.enemies().getEnemies()) {
                enemy.doTick(this.time);
                if (enemy.isDead()) {
                    this.leaks.putIfAbsent(enemy.accept(mob -> mob), this.time);
                }
            }
        }
    }
}
