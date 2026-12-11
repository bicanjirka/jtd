package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Lane;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** A lane out and back, with a wall between the two ways that bars a shortcut. */
class LaneBreaksTest {

    private static final int SPEED = 50;
    private static final int LENGTH = 2100;
    private static final int WALL = 400;
    private static final int BEYOND = 1700;
    private static final int OPENED_LENGTH = WALL + 100 + (LENGTH - BEYOND);

    private final GameWorld world = onWalledLane();
    private final Map<DefinedEnemyMob, Integer> leaks = new HashMap<>();
    private int time;

    @Test
    void onlyOneThatHasYetToComeToTheWallWalksTheShorterWay() {
        DefinedEnemyMob before = this.mobAt(100);
        DefinedEnemyMob onTheLoop = this.mobAt(1000);
        DefinedEnemyMob past = this.mobAt(1800);

        this.open(past);
        this.tickUntilAllLeaked();

        assertThat(this.leaks).containsEntry(before, (OPENED_LENGTH - 100) / SPEED)
                .containsEntry(onTheLoop, (LENGTH - 1000) / SPEED)
                .containsEntry(past, (LENGTH - 1800) / SPEED);
    }

    @Test
    void theOneThatComesToTheWallGoesThrough() {
        DefinedEnemyMob breaker = this.mobAt(WALL - 10);
        breaker.doTick(1);

        this.open(breaker);

        assertThat(breaker.distanceToExit()).isEqualTo(OPENED_LENGTH - (WALL - 10 + SPEED));
    }

    @Test
    void oneStillToEnterTakesTheShorterWay() {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("late").withBaseSpeed(SPEED);
        DefinedEnemyMob waiting = new DefinedEnemyMob(definition, this.world, SpawnParameters.atSlot(10, SPEED, 1, 0), Rank.GRUNT);
        this.world.enemies().add(waiting);
        int delay = SpawnParameters.atSlot(10, SPEED, 1, 0).delayTicks();

        this.open(this.mobAt(1800));
        this.tickUntilAllLeaked();

        assertThat(delay).isPositive();
        assertThat(this.leaks.get(waiting)).isBetween(delay + OPENED_LENGTH / SPEED - 1, delay + OPENED_LENGTH / SPEED + 1);
    }

    @Test
    void theOneWithLessLeftToWalkRanksFurtherAlongWhicheverWayItIsOn() {
        DefinedEnemyMob farOnTheLoop = this.mobAt(1000);
        DefinedEnemyMob throughTheHole = this.mobAt(200);
        DefinedEnemyMob nearOnTheLoop = this.mobAt(1600);
        DefinedEnemyMob past = this.mobAt(1800);

        this.open(past);

        List<DefinedEnemyMob> nearestToLeaking = List.of(past, nearOnTheLoop, throughTheHole, farOnTheLoop);
        assertThat(nearestToLeaking).isSortedAccordingTo((a, b) -> Double.compare(a.distanceToExit(), b.distanceToExit()));
        assertThat(nearestToLeaking).isSortedAccordingTo((a, b) -> Integer.compare(b.getProgression(), a.getProgression()));
        assertThat(nearestToLeaking).isSortedAccordingTo((a, b) -> Float.compare(b.pathShare(), a.pathShare()));
    }

    @Test
    void aBodyBornOfOneOnTheLoopStandsWhereItStood() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("child"));
        DefinedEnemyMob parent = EnemyFixtures.liveMob(this.world, EnemyFixtures.definitionThatSpawns("parent", "child"));
        parent.jumpToDistance(1000);
        this.open(this.mobAt(1800));

        parent.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        parent.doTick(1);

        DefinedEnemyMob child = this.world.enemies().allOnBoard().stream().filter(mob -> mob.definition().id().equals("child"))
                .findFirst().orElseThrow();
        assertThat(new Vec2(child.getX(), child.getY())).isEqualTo(new Vec2(parent.getX(), parent.getY()));
        assertThat(child.distanceToExit()).isEqualTo(parent.distanceToExit());
    }

    private static GameWorld onWalledLane() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(0, 100), new Vec2(1000, 100), new Vec2(1000, 200), new Vec2(0, 200))));
        world.changeLane(0, world.level().laneAt(0).withShortcut(WALL, BEYOND));
        world.economy().startEconomy(0, 100);
        return world;
    }

    private DefinedEnemyMob mobAt(double distance) {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("wanderer").withBaseSpeed(SPEED));
        mob.jumpToDistance(distance);
        return mob;
    }

    private void open(DefinedEnemyMob by) {
        Lane lane = this.world.level().laneAt(0);
        LaneBreaks.open(this.world, by, lane.standing().getFirst());
    }

    private void tickUntilAllLeaked() {
        for (int t = 0; t < LENGTH && this.world.enemies().aliveCount() > 0; t++) {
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
