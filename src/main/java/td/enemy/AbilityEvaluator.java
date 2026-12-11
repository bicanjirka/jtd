package td.enemy;

import td.effect.EffectKind;

import java.util.OptionalInt;

/**
 * Decides whether an {@link Ability}'s trigger fires this tick, and executes its action. A caller
 * evaluates each ability once per {@code doTick}.
 */
public final class AbilityEvaluator {

    private AbilityEvaluator() {
    }

    public static boolean shouldFire(AbilityTrigger trigger, AbilityState state, AbilityContext context) {
        return switch (trigger) {
            case PeriodicTrigger t -> firePeriodic(t, state, context);
            case OnceTrigger ignored -> fireOnce(state);
            case HealthThresholdTrigger t -> fireHealthThreshold(t, state, context);
            case OnDeathTrigger ignored -> fireOnDeath(state, context);
            case TimeSinceLastHitTrigger t -> fireTimeSinceLastHit(t, state, context);
            case OnCriticalHitTakenTrigger ignored -> context.justTookCriticalHit();
            case OnDodgeTrigger ignored -> context.justDodged();
            case OnFirstDamageTakenTrigger ignored -> fireOnFirstDamageTaken(state, context);
            case KinFallenTrigger t -> fireKinFallen(t, state, context);
            case OnFreezeTrigger ignored -> context.justGained(EffectKind.FREEZE);
            case EffectEndedTrigger t -> context.justLost(t.kind());
            case KinFallenNearbyTrigger t -> fireKinFallenNearby(t, state, context);
            case PhaseBeganTrigger t -> firePhaseBegan(t, state, context);
            case ShieldBrokenTrigger t -> context.brokenShieldPhase().equals(OptionalInt.of(t.phase()));
            case CandlesLitTrigger t -> context.justLitItsCandles() && context.phaseReached() >= t.fromPhase();
            case ShadowCaughtTrigger ignored -> context.justCaughtItsShadow();
            case CrossingTrigger t -> context.phaseReached() >= t.firstPhase() && switch (t.side()) {
                case HALF_WAY -> context.justCameHalfWay();
                case LEAVES -> context.justLeft();
                case COMES_BACK -> context.justCameBack();
            };
        };
    }

    public static void execute(AbilityAction action, AbilityActions context) {
        switch (action) {
            case ApplyEffectAction a -> context.applyEffect(a.template(), a.target());
            case BirthAction a -> context.bringForth(a);
            case FellCalledAction _ -> context.fellCalled();
            case LeaveZoneAction a -> context.leaveZone(a);
            case ShoveAlliesAction a -> context.shoveAllies(a);
            case RestoringAction a -> context.restore(a);
            case FreezeTowersAction a -> context.freezeTowers(a);
        }
    }

    private static boolean firePeriodic(PeriodicTrigger trigger, AbilityState state, CasterStanding context) {
        float health = context.healthFraction();
        if (health < trigger.minHealthFraction() || health > trigger.maxHealthFraction()
                || !trigger.runsIn(context.phaseReached())) {
            return false;
        }
        state.tickDown();
        if (state.ticksRemaining() <= 0) {
            state.resetTicks(trigger.intervalTicks());
            return true;
        }
        return false;
    }

    /** Counts down, fires once, then never again. */
    private static boolean fireOnce(AbilityState state) {
        if (state.isFired()) {
            return false;
        }
        state.tickDown();
        if (state.ticksRemaining() <= 0) {
            state.markFired();
            return true;
        }
        return false;
    }

    /** Fires once, the tick health first reaches the threshold. */
    private static boolean fireHealthThreshold(HealthThresholdTrigger trigger, AbilityState state, CasterStanding context) {
        if (state.isFired() || context.healthFraction() > trigger.fraction()) {
            return false;
        }
        state.markFired();
        return true;
    }

    private static boolean firePhaseBegan(PhaseBeganTrigger trigger, AbilityState state, CasterStanding context) {
        if (state.isFired() || context.phaseReached() < trigger.phase()) {
            return false;
        }
        state.markFired();
        return true;
    }

    private static boolean fireOnDeath(AbilityState state, AbilityContext context) {
        if (state.isFired() || !context.justDied()) {
            return false;
        }
        state.markFired();
        return true;
    }

    /** Fires once, the tick the first hit is observed. */
    private static boolean fireOnFirstDamageTaken(AbilityState state, AbilityContext context) {
        if (state.isFired() || !context.justTookDamage()) {
            return false;
        }
        state.markFired();
        return true;
    }

    /** Arms on seeing its kin alive, counts down while none lives and restarts when one does, and fires once. */
    private static boolean fireKinFallen(KinFallenTrigger trigger, AbilityState state, CasterStanding context) {
        if (state.isFired()) {
            return false;
        }
        if (context.kinAlive(trigger.kinId())) {
            state.arm();
            state.resetTicks(trigger.afterTicks());
            return false;
        }
        if (!state.isArmed()) {
            return false;
        }
        state.tickDown();
        if (state.ticksRemaining() <= 0) {
            state.markFired();
            return true;
        }
        return false;
    }

    /**
     * Fires when a kin fell within reach this tick. A fallen kin stamps its death on its own next tick, which runs
     * before or after this mob's, so a fall one tick old still fires unless the last tick already did.
     */
    private static boolean fireKinFallenNearby(KinFallenNearbyTrigger trigger, AbilityState state,
            CasterStanding context) {
        OptionalInt since = context.ticksSinceKinFellWithin(trigger.kinId(), trigger.radiusCells());
        boolean fell = since.equals(OptionalInt.of(0))
                || since.equals(OptionalInt.of(1)) && !state.isWaitingForReset();
        state.setWaitingForReset(fell);
        return fell;
    }

    /** Fires once the idle window is reached, then waits for a hit to re-arm. */
    private static boolean fireTimeSinceLastHit(TimeSinceLastHitTrigger trigger, AbilityState state, CasterStanding context) {
        boolean idleLongEnough = context.ticksSinceLastHit() >= trigger.windowTicks();
        if (!idleLongEnough) {
            state.setWaitingForReset(false);
            return false;
        }
        if (state.isWaitingForReset()) {
            return false;
        }
        state.setWaitingForReset(true);
        return true;
    }
}
