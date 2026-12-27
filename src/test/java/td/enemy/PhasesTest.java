package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermText;
import td.world.GameWorld;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PhasesTest {

    private static final BoardMood DARK = BoardMood.dark(Darkness.DARK);
    private static final Phases THREE = Phases.startingIn(BoardMood.calm()).thenAtHealth(0.6f, DARK)
            .thenAtHealth(0.3f, BoardMood.dark(Darkness.BLACK));

    @Test
    void healingUndoesNoPhase() {
        int hurt = THREE.reached(0, at(0.5f));

        int healed = THREE.reached(hurt, at(1f));

        assertThat(hurt).isEqualTo(1);
        assertThat(healed).isEqualTo(1);
    }

    @Test
    void aHitPastTwoMarksBeginsTheLaterPhase() {
        assertThat(THREE.reached(0, at(0.1f))).isEqualTo(2);
    }

    @Test
    void aMarkThatIsNoShareOfHealthIsNeverReachedByLosingHealth() {
        Phases split = Phases.startingIn(BoardMood.calm()).thenAtSplit(DARK).thenAtHealth(0.5f, DARK);

        assertThat(split.reached(0, at(0f))).isZero();
        assertThat(split.reached(1, at(0f))).isEqualTo(2);
    }

    @Test
    void onlyHealthMarksStandAsNotches() {
        Phases split = Phases.startingIn(BoardMood.calm()).thenAtSplit(DARK).thenAtHealth(0.5f, DARK);

        assertThat(split.marksAhead()).containsExactly(List.of(0.5f), List.of(0.5f), List.of());
    }

    @Test
    void aPhaseBeginsAfterItsTimeAndAfterItsCallsAndNoLaterOneBeforeIt() {
        Phases phases = Phases.startingIn(BoardMood.calm()).thenAfterTicks(50, DARK).thenAfterCalls(3, DARK)
                .thenAtHealth(0.5f, DARK);

        assertThat(phases.reached(0, new FightStanding(0.1f, 49, called(3), 0))).isZero();
        assertThat(phases.reached(0, new FightStanding(0.1f, 50, called(2), 0))).isEqualTo(1);
        assertThat(phases.reached(1, new FightStanding(0.1f, 50, called(3), 0))).isEqualTo(3);
    }

    @Test
    void aPhaseAtAMomentBeginsOnceThatMomentFirstCameAndHoldsAfter() {
        Phases phases = Phases.startingIn(BoardMood.calm()).thenAtMoment(MobMoments.Moment.SHIELD_BROKEN, DARK);

        assertThat(phases.reached(0, new FightStanding(1f, 0, CalledTally.none(), 0, MobMoments.Moment.SHIELD_HIT::equals))).isZero();
        assertThat(phases.reached(0, new FightStanding(1f, 0, CalledTally.none(), 0, MobMoments.Moment.SHIELD_BROKEN::equals)))
                .isEqualTo(1);
        assertThat(phases.reached(1, at(1f))).isEqualTo(1);
    }

    @Test
    void aMarkAtAMomentIsComeToOnlyByThatMomentComingInThePhaseBeforeIt() {
        Phases twice = Phases.startingIn(BoardMood.calm()).thenAtMoment(MobMoments.Moment.SHIELD_BROKEN, DARK)
                .thenAtMoment(MobMoments.Moment.SHIELD_BROKEN, BoardMood.dark(Darkness.BLACK));
        MobMoments moments = new MobMoments(MobPast.untold());
        MobPhase phase = new MobPhase(twice, new MobHealth(100), moments, 0);
        phase.follow(1, 0, CalledTally.none(), 0);
        moments.record(MobMoments.Moment.SHIELD_BROKEN, 5);

        phase.follow(6, 0, CalledTally.none(), 0);
        int asItFirstCame = phase.reached();
        phase.follow(7, 0, CalledTally.none(), 0);
        int aTickLater = phase.reached();
        moments.record(MobMoments.Moment.SHIELD_BROKEN, 9);
        phase.follow(10, 0, CalledTally.none(), 0);

        assertThat(asItFirstCame).isEqualTo(1);
        assertThat(aTickLater).isEqualTo(1);
        assertThat(phase.reached()).isEqualTo(2);
    }

    @Test
    void aTraitFollowsThePhaseItsMobHasReached() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE)
                .withTraits(List.of(new PhaseArmorTrait())));
        boss.doTick(1);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        float before = boss.stats().value(EnemyStat.ARMOR);

        boss.doTick(2);

        assertThat(boss.stats().value(EnemyStat.ARMOR) - before).isEqualTo(PhaseArmorTrait.ARMOR_PER_PHASE);
    }

    @Test
    void aMarkCrossedBeginsItsPhaseThoughTheBossHealsBackBeforeItsTick() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.doTick(1);

        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.restoreHealth();
        boss.doTick(2);

        assertThat(boss.life().phase().reached()).isEqualTo(1);
    }

    @Test
    void aSilencedBossBeginsItsNextPhase() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.applyEffect(Effect.silenced(100, DamageSink.none()));

        boss.doTick(1);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);

        assertThat(boss.life().phase().reached()).isEqualTo(1);
    }

    @Test
    void theGameStandsStillForTheLastPhaseAloneAndNotForGood() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.doTick(1);

        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);
        boolean asTheSecondBegins = world.phaseTurn().isOn();
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(3);
        world.phaseTurn().reach(0.9f);
        boolean asTheLastBegins = world.phaseTurn().isOn();
        world.phaseTurn().reach(1f);

        assertThat(asTheSecondBegins).isFalse();
        assertThat(asTheLastBegins).isTrue();
        assertThat(world.phaseTurn().isOn()).isFalse();
    }

    @Test
    void aBossThatIsAwayStaysInThePhaseItBrokeIntoWhileAnotherHoldsTheGame() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyClock clock = EnemyClock.over(world);
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("standIn"));
        DefinedEnemyMob away = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("away")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAfterTicks(2, DARK))
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(1),
                        new SendInPlaceAction(new SpawnEnemiesAction("standIn", new AbilitySpawnShape(1, 0), false), 1f, 0f)))));
        DefinedEnemyMob other = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("other")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAfterTicks(5, DARK)));

        clock.tick(3);
        boolean itsOwnTurn = world.phaseTurn().isOn();
        world.phaseTurn().end();
        for (int tick = 0; tick < 10 && !world.phaseTurn().isOn(); tick++) {
            clock.tick(1);
        }

        assertThat(itsOwnTurn).isTrue();
        assertThat(world.phaseTurn().isOn()).isTrue();
        assertThat(away.appearance().errand().isAway()).isTrue();
        assertThat(other.appearance().phase().shown()).isZero();
        assertThat(away.appearance().phase().shown()).isEqualTo(1);
        assertThat(away.appearance().phase().turnShare()).isEqualTo(1f);
    }

    @Test
    void theGameStandsStillForNoBossInIceBeforeItIsOutNorForOneKilledMeanwhile() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.doTick(1);
        boss.applyEffect(Effect.freeze(100, DamageSink.none()));

        boss.doDamage(Damage.physical(boss.getHealth() * 4 / 5));
        boss.doTick(2);
        boolean inIce = world.phaseTurn().isOn();
        boss.clearEffects();
        boss.doTick(3);
        boolean out = world.phaseTurn().isOn();
        boss.doDamage(Damage.physical(boss.getHealth()));

        assertThat(inIce).isFalse();
        assertThat(out).isTrue();
        assertThat(world.phaseTurn().isOn()).isFalse();
    }

    @Test
    void theGameStandsStillForEachPhaseThatAsksForALongPause() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.6f, DARK).withLongPause().thenAtHealth(0.3f, DARK)));
        boss.doTick(1);

        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);
        Set<PhaseTurn.Occasion> asTheSecondBegins = world.phaseTurn().occasions();
        world.phaseTurn().end();
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(3);

        assertThat(asTheSecondBegins).containsExactly(PhaseTurn.Occasion.LONG_PHASE_BEGAN);
        assertThat(world.phaseTurn().occasions()).containsExactly(PhaseTurn.Occasion.PHASE_BEGAN);
    }

    @Test
    void aBossTakenAtItsEndHoldsTheGameButNoLongerStands() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.6f, DARK).takenAtEnd()));
        boss.doTick(1);

        boss.doDamage(Damage.physical(boss.getHealth()));
        boss.doTick(2);
        MobPhase phase = boss.appearance().phase();
        Set<PhaseTurn.Occasion> held = world.phaseTurn().occasions();
        float shareAtTheStart = phase.turnShare();
        world.phaseTurn().end();

        assertThat(held).containsExactly(PhaseTurn.Occasion.BOSS_TAKEN);
        assertThat(shareAtTheStart).isGreaterThanOrEqualTo(PhaseTurn.BREAK_SHARE);
        assertThat(phase.takenShare()).isEmpty();
    }

    @Test
    void aTurnTwoTakeEndsOnceNeitherNeedsIt() {
        PhaseTurn turn = new PhaseTurn();
        turn.begin("one", PhaseTurn.Occasion.PHASE_BEGAN);
        turn.begin("another", PhaseTurn.Occasion.PHASE_BEGAN);

        turn.end("one");
        boolean withOneLeft = turn.isOn();
        turn.end("another");

        assertThat(withOneLeft).isTrue();
        assertThat(turn.isOn()).isFalse();
    }

    @Test
    void aTurnAskedToEndDoesAsItIsNextTakenOn() {
        PhaseTurn turn = new PhaseTurn();
        turn.begin("boss", PhaseTurn.Occasion.PHASE_BEGAN);

        boolean skipped = turn.skip();
        turn.reach(0.1f);

        assertThat(skipped).isTrue();
        assertThat(turn.isOn()).isFalse();
    }

    @Test
    void askingForTheEndOfNoTurnLeavesTheNextOneOn() {
        PhaseTurn turn = new PhaseTurn();

        boolean skipped = turn.skip();
        turn.begin("boss", PhaseTurn.Occasion.PHASE_BEGAN);
        turn.reach(0.1f);

        assertThat(skipped).isFalse();
        assertThat(turn.isOn()).isTrue();
    }

    @Test
    void whatAPhaseStartsComesThoughItsBossIsHeld() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, dazedByItsSecondPhase());
        boss.doTick(1);
        boss.applyEffect(Effect.silenced(100, DamageSink.none()));
        boss.applyEffect(Effect.freeze(100, DamageSink.none()));

        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);

        assertThat(boss.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void whatAPhaseStartsComesOnceThoughTheBossHealsBackOverItsMark() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, dazedByItsSecondPhase());
        boss.doTick(1);
        boolean asItEnters = boss.hasEffect(EffectKind.DAZED);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);

        boss.clearEffects();
        boss.restoreHealth();
        boss.doTick(3);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(4);

        assertThat(asItEnters).isFalse();
        assertThat(boss.hasEffect(EffectKind.DAZED)).isFalse();
    }

    private static FightStanding at(float healthShare) {
        return new FightStanding(healthShare, 0, CalledTally.none(), 0);
    }

    private static CalledTally called(int bodies) {
        return new CalledTally(bodies, bodies, 0);
    }

    private static EnemyDefinition dazedByItsSecondPhase() {
        return EnemyFixtures.simpleDefinition("boss").withPhases(THREE).withAbilities(List.of(new Ability(AbilityTerm.GUARD,
                new PhaseBeganTrigger(1), new ApplyEffectAction(new DazeTemplate(100), new SelfTarget()))));
    }

    private record PhaseArmorTrait() implements Trait {

        private static final float ARMOR_PER_PHASE = 10f;

        @Override
        public StatModifiers<EnemyStat> modifiers(TraitContext context) {
            return StatModifiers.of(EnemyStat.ARMOR, StatModifier.flat(ARMOR_PER_PHASE * context.phase()));
        }

        @Override
        public TraitEntry entry() {
            return TraitEntry.of(TraitTerm.RAMPARTS, TermText.of("armor by its phase"));
        }
    }
}
