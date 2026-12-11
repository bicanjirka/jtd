package td.enemy;

/** The closed set of preconditions that fire an {@link Ability}. */
public sealed interface AbilityTrigger permits PeriodicTrigger, OnceTrigger, HealthThresholdTrigger, OnDeathTrigger, TimeSinceLastHitTrigger, OnCriticalHitTakenTrigger, OnFirstDamageTakenTrigger, OnDodgeTrigger, KinFallenTrigger, OnFreezeTrigger, EffectEndedTrigger, KinFallenNearbyTrigger, PhaseBeganTrigger, ShieldBrokenTrigger, CandlesLitTrigger, CrossingTrigger, ShadowCaughtTrigger {

    /** Whether what it fires comes of its mob's death; what any other fires is for the living. */
    default boolean answersDeath() {
        return false;
    }
}
