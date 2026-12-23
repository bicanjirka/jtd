package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.OnceTrigger;
import td.enemy.SpawnEnemiesAction;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;

class EnemySoundingsTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void nothingIsHeardOfAnEnemyThatHasNotEnteredNotEvenTheCastItTookOver() {
        EnemyDefinition heir = EnemyFixtures.simpleDefinition("heir");
        this.world.getEnemyCatalog().register(heir);
        EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("parent").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction(heir.id(), new AbilitySpawnShape(2, 2.0), true)))));

        this.clock.tick(2);

        List<DefinedEnemyMob> heirs = EnemyFixtures.bodiesOf(this.world, heir.id());
        assertThat(heirs).extracting(DefinedEnemyMob::isInactive).containsExactly(false, true);
        assertThat(heirs).allMatch(mob -> mob.moments().lastAbilityCast().isPresent());
        assertThat(this.heard()).filteredOn(Sounding::cue, Cue.EN_CALL).extracting(Sounding::source)
                .contains(sourceOf(heirs.getFirst()));
        assertThat(this.heard()).extracting(Sounding::source).doesNotContain(sourceOf(heirs.getLast()));
    }

    private List<Sounding> heard() {
        SoundingList heard = new SoundingList(this.clock.now(), this.world.getBoard());
        new EnemySoundings(this.world.enemies(), EnemyVoices.builtIn(), new RoundSight(Ending.NONE, OptionalInt.empty(), 0), heard).list();
        return heard.all();
    }

    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }
}
