package td.sound.listen;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.BossScore;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.SpawnEnemiesAction;
import td.enemy.SpawnParameters;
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
import java.util.Map;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The end of a boss is heard once, as such or as a death. Its arrival and a phase that begins in play are heard only by
 * cues of its own, and each once: never before the board shows it, and never again. Only that it comes near is heard before.
 */
class BossSoundingsTest {

    private static final BossScore SCORE = new BossScore(100);
    private static final BodyArchetype BODY = BodyArchetype.MAGMA;
    /** Any four cues will do. */
    private static final Cue ARRIVAL = Cue.EN_DODGE;
    private static final Cue IN_PLAY = Cue.EN_SPLIT;
    private static final Cue STILL = Cue.EN_GALE_GUST;
    private static final Cue END = Cue.EN_RAINCLOUD_BURST;
    private static final BossCues OWN = BossCues.of(Map.of(BODY, Map.of(BossMoment.ARRIVAL, ARRIVAL, BossMoment.phase(1), IN_PLAY,
            BossMoment.phase(2), STILL, BossMoment.END, END)));

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void onlyThePhaseTheGameStandsStillForIsHeardAndOnlyWhileItDoes() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, bossOfThreePhases());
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
    void aBossWithCuesOfItsOwnIsHeardByThemEachWhileItsMomentLastsAndNoOther() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, bossOfThreePhases());
        this.clock.tick(1);
        List<Sounding> first = this.heardOf(OWN);

        this.clock.tick(2);
        List<Sounding> inPlay = this.heardOf(OWN);
        this.clock.tick(3);
        List<Sounding> gathering = this.heardOf(OWN);
        this.world.phaseTurn().reach(0.6f);
        List<Sounding> broken = this.heardOf(OWN);
        this.world.phaseTurn().end();
        List<Sounding> after = this.heardOf(OWN);
        this.kill(boss);
        this.clock.tick(1);

        assertThat(first).extracting(Sounding::cue, Sounding::source).containsExactly(tupleOf(ARRIVAL, boss));
        assertThat(inPlay).extracting(Sounding::cue, Sounding::source).containsExactly(tupleOf(ARRIVAL, boss), tupleOf(IN_PLAY, boss));
        assertThat(gathering).extracting(Sounding::cue, Sounding::source)
                .containsExactly(tupleOf(ARRIVAL, boss), tuple(STILL, SoundSource.game()));
        assertThat(broken).isEqualTo(gathering);
        assertThat(after).extracting(Sounding::cue).containsExactly(ARRIVAL);
        assertThat(this.heardOf(OWN)).extracting(Sounding::cue, Sounding::source).containsExactly(tupleOf(END, boss));
    }

    @Test
    void aPhaseABossInIceHasYetToShowIsNotHeardNorTheOneItShowsOnceMore() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, bossOfThreePhases());
        this.clock.tick(3);
        boss.applyEffect(Effect.freeze(40, DamageSink.none()));

        this.clock.tick(4);

        assertThat(boss.appearance().phase().reached()).isEqualTo(2);
        assertThat(boss.appearance().phase().shown()).isEqualTo(1);
        assertThat(this.heardOf(OWN)).extracting(Sounding::cue).containsExactly(ARRIVAL);
    }

    @Test
    void aBossIsHeardToComeNearOnlyShortlyBeforeItEnters() {
        EnemyDefinition definition = boss("late").withArchetype(BODY);
        DefinedEnemyMob boss = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(20, definition.baseSpeed(), definition.baseHealth(), definition.price()), Rank.GRUNT);
        this.world.enemies().add(boss);
        BossCues cues = BossCues.of(Map.of(BODY, Map.of(BossMoment.APPROACH, IN_PLAY, BossMoment.ARRIVAL, ARRIVAL)));

        this.clock.tick(1);
        List<Sounding> longBefore = this.heardOf(cues);
        List<Sounding> last = List.of();
        while (boss.isInactive()) {
            last = this.heardOf(cues);
            this.clock.tick(1);
        }

        assertThat(longBefore).isEmpty();
        assertThat(last).extracting(Sounding::cue, Sounding::source).containsExactly(tupleOf(IN_PLAY, boss));
        assertThat(this.heardOf(cues)).extracting(Sounding::cue).containsExactly(ARRIVAL);
    }

    @Test
    void aBossArrivesOnceItIsOnTheBoardAndNoPieceOfItDoes() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("half").withArchetype(BODY));
        this.world.getEnemyCatalog().register(boss("whole").withArchetype(BODY).withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction("half", 0.5f, 1f, 1f)))));
        EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("herald").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("whole", new AbilitySpawnShape(2, 2.0), true)))));

        this.clock.tick(2);
        List<DefinedEnemyMob> bosses = EnemyFixtures.bodiesOf(this.world, "whole");
        List<Sounding> oneOnTheBoard = this.heardOf(OWN);
        this.kill(bosses.getFirst());
        this.clock.tick(2);
        List<DefinedEnemyMob> halves = EnemyFixtures.bodiesOf(this.world, "half");

        assertThat(bosses).extracting(DefinedEnemyMob::isInactive).containsExactly(false, true);
        assertThat(oneOnTheBoard).filteredOn(Sounding::cue, ARRIVAL).extracting(Sounding::source).containsExactly(sourceOf(bosses.getFirst()));
        assertThat(halves).hasSize(2).allMatch(EnemySoundings::isShown);
        assertThat(this.heardOf(OWN)).filteredOn(Sounding::cue, ARRIVAL).extracting(Sounding::source)
                .doesNotContain(sourceOf(halves.getFirst()), sourceOf(halves.getLast()));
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

    /** The second phase begins in play, and the game stands still for the third. */
    private static EnemyDefinition bossOfThreePhases() {
        return boss("boss").withArchetype(BODY)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAfterTicks(2, BoardMood.dark(Darkness.DARK))
                        .thenAfterTicks(5, BoardMood.dark(Darkness.BLACK)));
    }

    private void kill(DefinedEnemyMob mob) {
        mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
    }

    /** What is heard where no boss has a cue of its own. */
    private List<Sounding> heard() {
        return this.heardOf(BossCues.of(Map.of()));
    }

    /** What both readers of the enemies say together, since each leaves to the other what is not its own. */
    private List<Sounding> heardOf(BossCues cues) {
        SoundingList heard = new SoundingList(this.clock.now(), this.world.getBoard());
        EnemyMob[] enemies = this.world.enemies().getEnemies();
        BossSoundings bosses = new BossSoundings(enemies, cues, BossReaders.of(Map.of()), 0, heard);
        bosses.list();
        new EnemySoundings(enemies, EnemyVoices.builtIn(), bosses, new RoundSight(Ending.NONE, OptionalInt.empty(), 0), heard).list();
        return heard.all();
    }

    private static Tuple tupleOf(Cue cue, DefinedEnemyMob mob) {
        return tuple(cue, sourceOf(mob));
    }

    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }
}
