package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.EffectTemplate;
import td.effect.ShieldTemplate;
import td.enemy.MobMoments.Moment;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;

class AbilityEvaluatorTest {

    private static List<Boolean> fireSequence(AbilityTrigger trigger, AbilityState state, AbilityContext context, int ticks) {
        List<Boolean> results = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            results.add(AbilityEvaluator.shouldFire(trigger, state, context));
        }
        return results;
    }

    @Test
    void aPeriodicTriggerFiresEveryIntervalTicksWhileAlive() {
        AbilityTrigger trigger = new PeriodicTrigger(3);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        assertThat(fireSequence(trigger, state, context, 6)).containsExactly(false, false, true, false, false, true);
    }

    @Test
    void aPeriodicTriggerStopsCountingAndFiringBelowItsHealthFloorAndResumesWhenHealed() {
        AbilityTrigger trigger = new PeriodicTrigger(2, 0.5f);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        context.setHealthFraction(0.4f);
        assertThat(fireSequence(trigger, state, context, 4)).containsExactly(false, false, false, false);
        context.setHealthFraction(0.5f);
        assertThat(fireSequence(trigger, state, context, 2)).containsExactly(false, true);
    }

    @Test
    void aPeriodicAbilityGatedBelowAShareOfHealthWaitsForIt() {
        AbilityTrigger trigger = PeriodicTrigger.whileBelow(2, 0.5f);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        context.setHealthFraction(0.8f);
        assertThat(fireSequence(trigger, state, context, 4)).containsExactly(false, false, false, false);
        context.setHealthFraction(0.5f);
        assertThat(fireSequence(trigger, state, context, 2)).containsExactly(false, true);
    }

    @Test
    void aKinsFallSeenATickLateStillFiresButOnceAcrossBothTicks() {
        AbilityTrigger trigger = new KinFallenNearbyTrigger("kin", 2f);
        AbilityState seenAtOnce = AbilityState.forTrigger(trigger);
        AbilityState seenLate = AbilityState.forTrigger(trigger);
        FakeAbilityContext fellJustNow = new FakeAbilityContext();
        fellJustNow.setTicksSinceKinFell(OptionalInt.of(0));
        FakeAbilityContext fellATickAgo = new FakeAbilityContext();
        fellATickAgo.setTicksSinceKinFell(OptionalInt.of(1));

        boolean atOnceFirst = AbilityEvaluator.shouldFire(trigger, seenAtOnce, fellJustNow);
        boolean atOnceSecond = AbilityEvaluator.shouldFire(trigger, seenAtOnce, fellATickAgo);
        boolean lateFirst = AbilityEvaluator.shouldFire(trigger, seenLate, new FakeAbilityContext());
        boolean lateSecond = AbilityEvaluator.shouldFire(trigger, seenLate, fellATickAgo);

        assertThat(List.of(atOnceFirst, atOnceSecond)).containsExactly(true, false);
        assertThat(List.of(lateFirst, lateSecond)).containsExactly(false, true);
    }

    @Test
    void aOnceTriggerFiresExactlyOnceAfterItsDelayThenNeverAgain() {
        AbilityTrigger trigger = new OnceTrigger(2);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        assertThat(fireSequence(trigger, state, context, 5)).containsExactly(false, true, false, false, false);
    }

    @Test
    void aHealthThresholdTriggerFiresExactlyOnceWhenHealthFirstCrossesTheFraction() {
        AbilityTrigger trigger = new HealthThresholdTrigger(0.5f);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();
        context.setHealthFraction(0.8f);

        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setHealthFraction(0.4f);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
        // still below the threshold, but already fired once - must not fire again every tick
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();
    }

    @Test
    void anOnDeathTriggerFiresOnlyOnTheTickDeathIsObserved() {
        AbilityTrigger trigger = new OnDeathTrigger();
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setJustDied(true);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();
    }

    @Test
    void aTimeSinceLastHitTriggerFiresAfterItsWindowElapsesAndCanFireAgainAfterAHitResetsIt() {
        AbilityTrigger trigger = new TimeSinceLastHitTrigger(5);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();
        context.setTicksSinceLastHit(4);

        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setTicksSinceLastHit(5);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
        // still idle past the window, but already fired for this idle stretch
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setTicksSinceLastHit(0); // a hit landed, resetting the window
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setTicksSinceLastHit(5); // idle long enough again
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
    }

    @Test
    void aTriggerOnASurvivedCritFiresEveryTimeItIsObservedUnlikeAFireOnceTrigger() {
        AbilityTrigger trigger = MomentTrigger.survivesCrit();
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setJust(Moment.CRITICAL_HIT, true);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
        // still true if asked again: a later crit must be able to fire it again
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();

        context.setJust(Moment.CRITICAL_HIT, false);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();
    }

    @Test
    void aTriggerOnADodgeFiresEveryTimeADodgeIsObserved() {
        AbilityTrigger trigger = MomentTrigger.dodges();
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();
        boolean beforeAnyDodge = AbilityEvaluator.shouldFire(trigger, state, context);

        context.setJust(Moment.DODGE, true);
        boolean first = AbilityEvaluator.shouldFire(trigger, state, context);
        boolean again = AbilityEvaluator.shouldFire(trigger, state, context);

        assertThat(beforeAnyDodge).isFalse();
        assertThat(first).isTrue();
        assertThat(again).isTrue();
    }

    @Test
    void anOnFirstDamageTakenTriggerFiresOnceOnTheFirstHitObservedThenNeverAgain() {
        AbilityTrigger trigger = new OnFirstDamageTakenTrigger();
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setJust(Moment.DAMAGE_TAKEN, true);
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isTrue();
        // still true this tick, but it fires only once
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();

        context.setJust(Moment.DAMAGE_TAKEN, false);
        context.setJust(Moment.DAMAGE_TAKEN, true); // a later hit must not re-fire it either
        assertThat(AbilityEvaluator.shouldFire(trigger, state, context)).isFalse();
    }

    @Test
    void executingAnApplyEffectActionAppliesItsTemplateToItsTarget() {
        FakeAbilityContext context = new FakeAbilityContext();
        EffectTemplate template = new ShieldTemplate(0.5f, 10);
        EffectTarget target = new SelfTarget();

        AbilityExecutor.execute(new ApplyEffectAction(template, target), context);

        assertThat(context.appliedEffects).containsExactly(new FakeAbilityContext.AppliedEffect(template, target));
    }

    @Test
    void executingASpawnEnemiesActionSpawnsWithItsParameters() {
        FakeAbilityContext context = new FakeAbilityContext();

        AbilityExecutor.execute(new SpawnEnemiesAction("wardenEgg", 1, true), context);

        assertThat(context.spawnCalls)
                .containsExactly(new FakeAbilityContext.SpawnCall("wardenEgg", AbilitySpawnShape.normal(), true));
    }

    @Test
    void aKinFallenTriggerWaitsToSeeItsKinThenFiresOnceItHasBeenDownLongEnough() {
        AbilityTrigger trigger = new KinFallenTrigger("twin", 2);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();

        List<Boolean> beforeTheKinCame = fireSequence(trigger, state, context, 3);
        context.setKinAlive("twin", true);
        List<Boolean> whileItLives = fireSequence(trigger, state, context, 2);
        context.setKinAlive("twin", false);
        List<Boolean> afterItFell = fireSequence(trigger, state, context, 4);

        assertThat(beforeTheKinCame).containsExactly(false, false, false);
        assertThat(whileItLives).containsExactly(false, false);
        assertThat(afterItFell).containsExactly(false, true, false, false);
    }

    @Test
    void aKinThatComesBackBeforeTheCountEndsStartsItAgain() {
        AbilityTrigger trigger = new KinFallenTrigger("twin", 3);
        AbilityState state = AbilityState.forTrigger(trigger);
        FakeAbilityContext context = new FakeAbilityContext();
        context.setKinAlive("twin", true);
        fireSequence(trigger, state, context, 1);
        context.setKinAlive("twin", false);
        fireSequence(trigger, state, context, 2);

        context.setKinAlive("twin", true);
        fireSequence(trigger, state, context, 1);
        context.setKinAlive("twin", false);

        assertThat(fireSequence(trigger, state, context, 3)).containsExactly(false, false, true);
    }
}
