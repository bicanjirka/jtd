package td.enemy;

/** The closed set of preconditions that fire an {@link Ability}. */
public sealed interface AbilityTrigger extends PhaseBound permits PeriodicTrigger, OnceTrigger, HealthThresholdTrigger, OnDeathTrigger,
        TimeSinceLastHitTrigger, OnFirstDamageTakenTrigger, KinFallenTrigger, OnFreezeTrigger, EffectEndedTrigger,
        KinFallenNearbyTrigger, PhaseBeganTrigger, ShieldBrokenTrigger, MomentTrigger,
        CrossingStopTrigger {

    Occasion occasion();

    /**
     * Whether it fires while its caster is stopped or silenced too: what it answers holds the caster, may have come with
     * what does, or does not come again.
     */
    default boolean evenWhileHeld() {
        return false;
    }

    /** The ticks it counts down before it first fires. */
    default int firstWaitTicks() {
        return 0;
    }

    @Override
    default int namedPhase() {
        return 0;
    }

    /** How many ticks later than that each mob may draw its own moment. */
    default int spreadTicks() {
        return 0;
    }

    /** What makes a trigger fire, and whether it does again. */
    enum Occasion {
        /** A state that comes again and again. */
        RECURS,
        /** A state it comes to once. */
        ONCE,
        /** An event that comes again: its moment is gone by the time a wind-up ends. */
        EVENT,
        ONE_EVENT,
        /** Its mob's death; what any other fires is for the living. */
        DEATH;

        boolean isEvent() {
            return this == EVENT || this == ONE_EVENT || this == DEATH;
        }
    }
}
