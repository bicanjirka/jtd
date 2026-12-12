package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A squad a rule calls onto a straight lane, from x 0 to x 1000, with the lane or against it. */
class SquadPlaceTest {

    private static final int SPEED = 10;
    private static final int LENGTH = 1000;
    private static final int FROM = 600;
    private static final int LIVES = 100;
    private static final int LONG = 1000;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final DefinedEnemyMob caster;

    SquadPlaceTest() {
        this.world.economy().startEconomy(0, LIVES);
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("squaddie").withBaseSpeed(SPEED));
        this.caster = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caster").withBaseSpeed(0f), Rank.BOSS);
    }

    @Test
    void oneCalledAgainstItsLaneWalksBackToWhereTheLaneBeginsAndItsLeakCostsItsLivesThere() {
        DefinedEnemyMob body = this.called(SquadPlace.against(0, FROM));

        int ticks = this.ticksToLeak(body);

        assertThat(ticks).isBetween(FROM / SPEED, FROM / SPEED + 2);
        assertThat(body.getX()).isCloseTo(0, within(SPEED + 1.0));
        assertThat(this.world.economy().state().lives()).isEqualTo(LIVES - body.livesOnLeak());
        assertThat(this.world.level().laneAt(0).runsBackwards()).isFalse();
    }

    @Test
    void oneCalledWithItsLaneWalksOnToItsEnd() {
        DefinedEnemyMob body = this.called(SquadPlace.along(0, FROM));

        int ticks = this.ticksToLeak(body);

        assertThat(ticks).isBetween((LENGTH - FROM) / SPEED, (LENGTH - FROM) / SPEED + 2);
        assertThat(body.getX()).isCloseTo(LENGTH, within(SPEED + 1.0));
    }

    @Test
    void eitherWayTheyRankByWhatTheyHaveLeftToWalk() {
        DefinedEnemyMob against = this.called(SquadPlace.against(0, LENGTH - FROM - SPEED));
        DefinedEnemyMob along = this.called(SquadPlace.along(0, FROM));

        assertThat(against.distanceToExit()).isCloseTo(LENGTH - FROM - SPEED, within(1e-6));
        assertThat(along.distanceToExit()).isCloseTo(LENGTH - FROM, within(1e-6));
        assertThat(against.motion().progression()).isGreaterThan(along.motion().progression());
    }

    private DefinedEnemyMob called(SquadPlace place) {
        List<EnemyMob> before = List.of(this.world.enemies().getEnemies());
        MobBirths.squad(this.caster, new SquadAction("squaddie", Rank.GRUNT, 1, 0.5f, 0), place, this.world);
        return Arrays.stream(this.world.enemies().getEnemies()).filter(mob -> !before.contains(mob))
                .map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED)).findFirst().orElseThrow();
    }

    private int ticksToLeak(DefinedEnemyMob body) {
        int t = 0;
        while (body.fate() != EnemyInspection.Fate.LEAKED && t < LONG) {
            t++;
            EnemyFixtures.tickEnemies(this.world, t, t);
        }
        return t;
    }
}
