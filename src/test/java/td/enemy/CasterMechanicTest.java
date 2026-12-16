package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What a caster's mechanic says of the bodies it brings: the health of the one that takes its place. */
class CasterMechanicTest {

    private static final int HEALTH = 1000;

    @Test
    void aBodyThatTakesItsCastersPlaceStartsWithTheHealthTheCastersMechanicSays() {
        int whole = hatchedHealth(hatching("plain"));

        int spent = hatchedHealth(hatching("spent").withMechanics(List.of(new HalvingHeir())));

        assertThat(spent).isEqualTo(whole / 2);
    }

    private static int hatchedHealth(EnemyDefinition egg) {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("heir").withHealthAndPrice(HEALTH, 5));
        EnemyFixtures.liveMob(world, egg);

        EnemyClock.over(world).tick(2);

        return heir(world).getMaxHealthPoints();
    }

    private static EnemyDefinition hatching(String id) {
        return EnemyFixtures.simpleDefinition(id).withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(1), new SpawnEnemiesAction("heir", 1, true))));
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
}
