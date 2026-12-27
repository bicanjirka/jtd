package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.LeakCost;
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
import java.util.Map;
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

    @Test
    void aLifeIsHeardToBeLostOnlyForAnEnemyThatCostsOne() {
        DefinedEnemyMob costly = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("costly"));
        DefinedEnemyMob free = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("free").withLeakCost(LeakCost.NOTHING));

        for (int tick = 0; tick < 100_000 && !(costly.isDead() && free.isDead()); tick++) {
            this.clock.tick(1);
        }
        this.clock.tick(1);

        assertThat(List.of(costly.fate(), free.fate())).containsOnly(EnemyInspection.Fate.LEAKED);
        assertThat(this.heard()).filteredOn(Sounding::cue, Cue.SIG_LIFE_LOST).extracting(Sounding::source).containsExactly(sourceOf(costly));
    }

    @Test
    void anEnemyThatHidIsHeardOnceItCanBeAimedAtWhetherItIsShownOrItsHidingRunsOut() {
        DefinedEnemyMob runsOut = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("runsOut"));
        DefinedEnemyMob shown = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("shown"));
        DefinedEnemyMob hidden = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("hidden"));
        EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("neverHid"));
        runsOut.applyEffect(Effect.invisible(3, DamageSink.none()));
        shown.applyEffect(Effect.invisible(50, DamageSink.none()));
        hidden.applyEffect(Effect.invisible(50, DamageSink.none()));

        this.clock.tick(1);
        List<Sounding> whileAllHide = this.heard();
        shown.applyEffect(Effect.revealed(50, DamageSink.none()));
        this.clock.tick(5);

        assertThat(whileAllHide).isEmpty();
        assertThat(this.heard()).filteredOn(Sounding::cue, Cue.EN_UNVEIL).extracting(Sounding::source)
                .containsExactlyInAnyOrder(sourceOf(runsOut), sourceOf(shown));
        assertThat(hidden.isHidden()).isTrue();
    }

    private List<Sounding> heard() {
        SoundingList heard = new SoundingList(this.clock.now(), this.world.getBoard());
        EnemyMob[] enemies = this.world.enemies().getEnemies();
        BossSoundings bosses = new BossSoundings(enemies, BossCues.of(Map.of()), BossReaders.of(Map.of()), 0, heard);
        new EnemySoundings(enemies, EnemyVoices.builtIn(), bosses, new RoundSight(Ending.NONE, OptionalInt.empty(), 0), heard).list();
        return heard.all();
    }

    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }
}
