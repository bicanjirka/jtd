package td.sound.listen;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.BossScore;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.OnDeathTrigger;
import td.enemy.Phases;
import td.enemy.SplitAction;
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
import static org.assertj.core.api.Assertions.tuple;

/** The end of a boss is heard once, as such or as a death, and a phase only where the game stands still for it. */
class BossSoundingsTest {

    private static final BossScore SCORE = new BossScore(100);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void onlyThePhaseTheGameStandsStillForIsHeardAndOnlyWhileItDoes() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, boss("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAfterTicks(2, BoardMood.dark(Darkness.DARK))
                        .thenAfterTicks(5, BoardMood.dark(Darkness.BLACK))));
        this.clock.tick(1);
        List<Sounding> first = this.heard();

        this.clock.tick(2);
        boolean brokeInPlay = boss.appearance().phase().brokeInPlay();
        List<Sounding> inPlay = this.heard();
        this.clock.tick(3);
        boolean stands = this.world.phaseTurn().isOn();
        List<Sounding> still = this.heard();
        this.world.phaseTurn().end();

        assertThat(brokeInPlay).isTrue();
        assertThat(stands).isTrue();
        assertThat(first).isEmpty();
        assertThat(inPlay).isEmpty();
        assertThat(still).extracting(Sounding::cue, Sounding::source).containsExactly(tuple(Cue.BOSS_PHASE, SoundSource.game()));
        assertThat(this.heard()).isEmpty();
    }

    @Test
    void thePiecesABossBreaksIntoTellTheirSharedStandstillOnce() {
        Phases split = Phases.startingIn(BoardMood.calm()).thenAtSplit(BoardMood.dark(Darkness.BLACK));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("half").withPhases(split));
        DefinedEnemyMob whole = EnemyFixtures.liveMob(this.world, boss("whole").withPhases(split).withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction("half", 0.5f, 1f, 1f)))));
        this.clock.tick(1);

        this.kill(whole);
        this.clock.tick(1);
        this.world.phaseTurn().reach(0.6f);

        assertThat(EnemyFixtures.bodiesOf(this.world, "half")).hasSize(2).allMatch(EnemySoundings::isShown);
        assertThat(this.heard()).filteredOn(Sounding::cue, Cue.BOSS_PHASE).hasSize(1);
    }

    @Test
    void aFightThatGoesOnInItsPiecesEndsWithTheLastOfThem() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("half"));
        DefinedEnemyMob whole = EnemyFixtures.liveMob(this.world, boss("whole").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction("half", 0.5f, 1f, 1f)))));
        this.clock.tick(1);

        this.kill(whole);
        this.clock.tick(2);
        List<DefinedEnemyMob> halves = EnemyFixtures.bodiesOf(this.world, "half");
        this.kill(halves.getFirst());
        this.clock.tick(1);
        List<Sounding> oneLeft = this.heard();
        this.kill(halves.getLast());
        this.clock.tick(1);

        assertThat(halves).hasSize(2);
        assertThat(oneLeft).extracting(Sounding::cue).doesNotContain(Cue.BOSS_DOWN);
        assertThat(oneLeft).extracting(Sounding::source).contains(sourceOf(whole), sourceOf(halves.getFirst()));
        assertThat(this.heard()).filteredOn(each -> each.source().equals(sourceOf(halves.getLast())))
                .extracting(Sounding::cue).containsExactly(Cue.BOSS_DOWN);
    }

    @Test
    void whatIsNoBossOrHasAReaderOfItsOwnIsNotToldAsABoss() {
        DefinedEnemyMob other = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("other"));
        DefinedEnemyMob twin = EnemyFixtures.liveMob(this.world, boss("twin").withArchetype(BodyArchetype.THUNDER));
        this.clock.tick(1);

        this.kill(other);
        this.kill(twin);
        this.clock.tick(1);

        assertThat(this.heard()).extracting(Sounding::cue, Sounding::source).containsExactly(tupleOf(Cue.EN_DEATH_SMALL, other));
    }

    private static EnemyDefinition boss(String id) {
        return EnemyFixtures.simpleDefinition(id).withBossScore(SCORE);
    }

    private void kill(DefinedEnemyMob mob) {
        mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
    }

    /** What both readers of the enemies say together, since each leaves to the other what is not its own. */
    private List<Sounding> heard() {
        SoundingList heard = new SoundingList(this.clock.now(), this.world.getBoard());
        new BossSoundings(this.world.enemies(), heard).list();
        new EnemySoundings(this.world.enemies(), EnemyVoices.builtIn(), new RoundSight(Ending.NONE, OptionalInt.empty(), 0), heard).list();
        return heard.all();
    }

    private static Tuple tupleOf(Cue cue, DefinedEnemyMob mob) {
        return tuple(cue, sourceOf(mob));
    }

    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }
}
