package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.KinCallBackRule;
import td.enemy.KinFallenTrigger;
import td.enemy.MechanicAction;
import td.enemy.MobMoments.Moment;
import td.enemy.OnDeathTrigger;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.enemy.SplitAction;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.sound.scene.Cue;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.FightVoice;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Two twins built here, each of which calls the other back unless it falls too. */
class TwinsFightReaderTest {

    private static final int PULSES = 10;
    private static final int TICKS_A_PULSE = 5;
    private static final int BOND_TICKS = PULSES * TICKS_A_PULSE;
    private static final int HOLD = 3 * TICKS_A_PULSE;
    private static final Set<FightVoice> BOTH = Set.of(FightVoice.FIRST, FightVoice.SECOND);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    /** What one pulse finds. */
    private record Read(Optional<Fight> fight, List<Sounding> soundings) {

        List<Long> numbersOf(Cue cue) {
            return this.soundings.stream().filter(sounding -> sounding.cue() == cue)
                    .map(sounding -> sounding.number().orElseThrow()).toList();
        }

        List<SoundSource> sourcesOf(Cue cue) {
            return this.soundings.stream().filter(sounding -> sounding.cue() == cue).map(Sounding::source).toList();
        }

        List<Cue> cues() {
            return this.soundings.stream().map(Sounding::cue).toList();
        }
    }

    @Test
    void nothingIsHeardOfABodyUntilItHasBrokenOutOfTheOneBefore() {
        Phases split = Phases.startingIn(BoardMood.calm()).thenAtSplit(BoardMood.dark(Darkness.BLACK));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("half").withArchetype(BodyArchetype.THUNDER)
                .withPhases(split));
        DefinedEnemyMob whole = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("whole").withPhases(split)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction("half", 0.5f, 1f, 1f)))));
        this.clock.tick(1);

        this.kill(whole);
        this.clock.tick(1);
        List<DefinedEnemyMob> halves = EnemyFixtures.bodiesOf(this.world, "half");
        Read unborn = this.read();
        this.world.phaseTurn().end();
        Read born = this.read();

        assertThat(halves).hasSize(2);
        assertThat(unborn).isEqualTo(new Read(Optional.empty(), List.of()));
        assertThat(born.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.STANDS, 0).withVoices(Set.of(FightVoice.FIRST)));
        assertThat(born.sourcesOf(Cue.BOSS_ARRIVE)).containsExactly(sourceOf(halves.get(0)), sourceOf(halves.get(1)));
    }

    @Test
    void nothingIsHeardOfATwinThatHasNotEntered() {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("late").withArchetype(BodyArchetype.THUNDER);
        DefinedEnemyMob late = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(1, definition.baseSpeed(), definition.baseHealth(), definition.price()), Rank.GRUNT);
        this.world.enemies().add(late);
        this.clock.tick(1);

        assertThat(late.isInactive()).isTrue();
        assertThat(this.read()).isEqualTo(new Read(Optional.empty(), List.of()));
    }

    @Test
    void twoThatFallInOneTickEndTheFightWithNoFallAndNoCount() {
        DefinedEnemyMob thunder = this.thunder();
        DefinedEnemyMob lightning = this.lightning();
        this.clock.tick(1);
        Read before = this.read();

        this.kill(thunder);
        this.kill(lightning);
        Read asTheyFall = this.read();
        this.clock.tick(1);
        Read after = this.read();
        int fell = this.clock.now();
        this.clock.tick(HOLD);

        assertThat(before.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.STANDS, 0).withVoices(BOTH));
        assertThat(asTheyFall.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.OVER, 0));
        assertThat(asTheyFall.soundings()).as("a death without its tick yet has no number to be told by").isEmpty();
        assertThat(after.fight()).isEqualTo(asTheyFall.fight());
        assertThat(after.cues()).containsExactly(Cue.BOSS_END);
        assertThat(after.numbersOf(Cue.BOSS_END)).containsExactly((long) fell);
        assertThat(this.read()).isEqualTo(after);
    }

    @Test
    void oneThatFallsBeforeTheOtherHasComeIsNoEnd() {
        DefinedEnemyMob thunder = this.thunder();
        this.clock.tick(1);

        this.kill(thunder);
        this.clock.tick(1);
        Read alone = this.read();
        DefinedEnemyMob lightning = this.lightning();
        this.clock.tick(1);
        Read joined = this.read();

        assertThat(alone).isEqualTo(new Read(Optional.of(Fight.of(FightTheme.TWINS, FightStage.STANDS, 0)), List.of()));
        assertThat(joined.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.STANDS, 0).withVoices(Set.of(FightVoice.SECOND)));
        assertThat(joined.sourcesOf(Cue.BOSS_ARRIVE)).containsExactly(sourceOf(lightning));
    }

    @Test
    void theCountIsHeldFromTheFallUntilTheStandstillIsOverOrSkipped() {
        DefinedEnemyMob thunder = this.thunder();
        this.lightningFalls();
        int fell = this.clock.now();
        Read beforeTheStandstill = this.read();

        this.clock.tick(1);
        Read inIt = this.read();
        this.world.phaseTurn().reach(0.9f);
        Read nearItsEnd = this.read();
        this.world.phaseTurn().skip();
        this.world.phaseTurn().reach(0.95f);
        Read skipped = this.read();

        assertThat(List.of(beforeTheStandstill, inIt, nearItsEnd)).allSatisfy(held -> {
            assertThat(held.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.HELD, 0).withVoices(Set.of(FightVoice.FIRST)));
            assertThat(held.numbersOf(Cue.BOSS_TWIN_FALLS)).containsExactly((long) fell);
            assertThat(held.cues()).doesNotContain(Cue.BOSS_BOND_COUNT);
        });
        assertThat(skipped.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.COUNTS, 0).withVoices(Set.of(FightVoice.FIRST)));
        assertThat(skipped.numbersOf(Cue.BOSS_TWIN_FALLS)).containsExactly((long) fell);
        assertThat(skipped.numbersOf(Cue.BOSS_BOND_COUNT)).containsExactly(1L);
        assertThat(skipped.sourcesOf(Cue.BOSS_BOND_COUNT)).containsExactly(sourceOf(thunder));
    }

    @Test
    void aCountThatRunsOutHasEachOfItsPulsesOnceAndNoneAfterTheRebirth() {
        this.thunder();
        this.lightningFalls();

        List<Long> counted = new ArrayList<>();
        while (EnemyFixtures.bodiesOf(this.world, "secondReborn").isEmpty() && this.clock.now() < 2 * BOND_TICKS) {
            counted.addAll(this.read().numbersOf(Cue.BOSS_BOND_COUNT));
            this.world.phaseTurn().end();
            this.clock.tick(1);
        }
        Read reborn = this.read();

        assertThat(counted.stream().distinct()).containsExactlyElementsOf(LongStream.rangeClosed(1, PULSES).boxed().toList());
        assertThat(counted).isSorted();
        assertThat(reborn.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.STANDS, 1).withVoices(BOTH));
        assertThat(reborn.cues()).containsExactly(Cue.BOSS_ARRIVE, Cue.BOSS_REBORN);
    }

    @Test
    void aCountThatIsHeldStandsAtItsNumberAndGoesOnFromThere() {
        DefinedEnemyMob thunder = this.thunder();
        this.lightningFalls();
        this.clock.tick(1);
        this.world.phaseTurn().end();
        this.clock.tick(TICKS_A_PULSE);
        Read before = this.read();

        thunder.applyEffect(Effect.silenced(HOLD, DamageSink.none()));
        this.clock.tick(HOLD - 1);
        Read held = this.read();
        this.clock.tick(TICKS_A_PULSE + 1);

        assertThat(before.numbersOf(Cue.BOSS_BOND_COUNT)).containsExactly(2L);
        assertThat(held.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.COUNTS, 0).withVoices(Set.of(FightVoice.FIRST)));
        assertThat(held.numbersOf(Cue.BOSS_BOND_COUNT)).containsExactly(2L);
        assertThat(this.read().numbersOf(Cue.BOSS_BOND_COUNT)).containsExactly(3L);
    }

    @Test
    void aSurvivorInIceAsItsKinFallsIsHeldUntilItIsOutAndHasHadItsStandstill() {
        DefinedEnemyMob thunder = this.thunder();
        DefinedEnemyMob lightning = this.lightning();
        this.clock.tick(1);
        thunder.applyEffect(Effect.freeze(HOLD, DamageSink.none()));
        this.kill(lightning);

        this.clock.tick(HOLD - 2);
        boolean stillInIce = this.world.phaseTurn().isOn();
        Read inIce = this.read();
        this.clock.tick(2);
        boolean stillAfterwards = this.world.phaseTurn().isOn();
        this.world.phaseTurn().end();

        assertThat(stillInIce).isFalse();
        assertThat(inIce.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.HELD, 0).withVoices(Set.of(FightVoice.FIRST)));
        assertThat(inIce.cues()).contains(Cue.BOSS_TWIN_FALLS).doesNotContain(Cue.BOSS_BOND_COUNT);
        assertThat(stillAfterwards).isTrue();
        assertThat(this.read().numbersOf(Cue.BOSS_BOND_COUNT)).containsExactly(1L);
    }

    @Test
    void afterARebirthAFallTakesAVoiceAwayAndIsNoFallOfItsOwn() {
        DefinedEnemyMob thunder = this.thunder();
        this.lightningFalls();
        this.clock.tick(1);
        this.world.phaseTurn().end();
        this.clock.tick(BOND_TICKS);
        DefinedEnemyMob reborn = EnemyFixtures.bodiesOf(this.world, "secondReborn").getFirst();

        this.kill(thunder);
        this.clock.tick(1);
        Read oneLeft = this.read();
        this.kill(reborn);
        this.clock.tick(1);
        Read over = this.read();

        assertThat(oneLeft.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.STANDS, 1).withVoices(Set.of(FightVoice.SECOND)));
        assertThat(oneLeft.cues()).containsExactly(Cue.BOSS_REBORN);
        assertThat(over.fight()).contains(Fight.of(FightTheme.TWINS, FightStage.OVER, 1));
        assertThat(over.sourcesOf(Cue.BOSS_END)).containsExactly(sourceOf(reborn));
    }

    private DefinedEnemyMob thunder() {
        return this.twin("first", "second", BodyArchetype.THUNDER);
    }

    private DefinedEnemyMob lightning() {
        return this.twin("second", "first", BodyArchetype.LIGHTNING);
    }

    /** One comes in beside the other, and is seen to fall. */
    private void lightningFalls() {
        DefinedEnemyMob lightning = this.lightning();
        this.clock.tick(1);
        this.kill(lightning);
        this.clock.tick(1);
    }

    private DefinedEnemyMob twin(String id, String kin, BodyArchetype body) {
        KinCallBackRule bond = new KinCallBackRule(kin, kin + "Reborn");
        EnemyDefinition definition = EnemyFixtures.simpleDefinition(id).withArchetype(body)
                .withAbilities(List.of(new Ability(AbilityTerm.BOND, new KinFallenTrigger(kin, BOND_TICKS), new MechanicAction(bond))))
                .withMechanics(List.of(bond))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtMoment(Moment.KIN_FELL, BoardMood.dark(Darkness.BLACK))
                        .thenAfterCalls(1, BoardMood.dark(Darkness.DARK)).withoutPause());
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition(id + "Reborn").withArchetype(body));
        return EnemyFixtures.liveMob(this.world, definition);
    }

    private void kill(DefinedEnemyMob mob) {
        mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
    }

    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }

    private Read read() {
        SoundingList heard = new SoundingList(this.clock.now(), this.world.getBoard());
        TwinsFightReader reader = new TwinsFightReader(this.world.enemies(), this.world.phaseTurn(), heard);
        reader.list();
        return new Read(reader.fight(), heard.all());
    }
}
