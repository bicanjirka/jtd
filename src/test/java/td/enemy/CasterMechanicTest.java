package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What a caster's mechanic says of the bodies it brings: the health of the one that takes its place, a squad's lane. */
class CasterMechanicTest {

    private static final int HEALTH = 1000;
    private static final int OTHER_LANE = 1;

    @Test
    void aBodyThatTakesItsCastersPlaceStartsWithTheHealthTheCastersMechanicSays() {
        int whole = hatchedHealth(hatching("plain"));

        int spent = hatchedHealth(hatching("spent").withMechanics(List.of(new HalvingHeir())));

        assertThat(spent).isEqualTo(whole / 2);
    }

    @Test
    void aSquadStepsOnTheLaneItsCastersMechanicNames() {
        GameWorld world = twoLanes();
        DefinedEnemyMob caster = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("caster")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1), new SquadAction("heir", Rank.GRUNT, 1, 0.5f, 0))))
                .withMechanics(List.of(new OtherLane())));

        EnemyClock.over(world).tick(3);

        assertThat(heir(world).getY()).isEqualTo(500);
        assertThat(caster.getY()).isEqualTo(100);
    }

    private static GameWorld twoLanes() {
        GameWorld world = WorldFixtures.newWorld();
        world.installLevel(LevelFixtures.lanes(10, new Path(List.of(new Vec2(0, 100), new Vec2(900, 100))),
                new Path(List.of(new Vec2(0, 500), new Vec2(900, 500)))));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("heir").withHealthAndPrice(HEALTH, 5));
        return world;
    }

    private static EnemyDefinition hatching(String id) {
        return EnemyFixtures.simpleDefinition(id).withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(1), new SpawnEnemiesAction("heir", 1, true))));
    }

    private static int hatchedHealth(EnemyDefinition egg) {
        GameWorld world = twoLanes();
        EnemyFixtures.liveMob(world, egg);

        EnemyClock.over(world).tick(2);

        return heir(world).getMaxHealthPoints();
    }

    private static DefinedEnemyMob heir(GameWorld world) {
        return Arrays.stream(world.enemies().getEnemies()).map(mob -> mob.accept(body -> body))
                .filter(body -> body.definition().id().equals("heir")).findFirst().orElseThrow();
    }

    /** Its mob's heir starts with half the health it would have. */
    private record HalvingHeir() implements EnemyMechanic {

        @Override
        public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
            return (HeirHealth) health -> health / 2;
        }
    }

    /** Its mob's squads walk the second lane. */
    private record OtherLane() implements EnemyMechanic {

        @Override
        public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
            return (SquadLane) () -> OTHER_LANE;
        }
    }
}
