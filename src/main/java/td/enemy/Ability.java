package td.enemy;

/**
 * A trigger and what it sets off, cast as {@code cast} says. An ability that answers an event (a death, a dodge, a
 * crit or the first hit) is always instant: the moment it answers is gone by the time a wind-up ends.
 */
public record Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action, CastTime cast) {

    public Ability {
        if (!cast.isInstant() && answersAnEvent(trigger)) {
            throw new IllegalArgumentException(term + " answers an event, so it can't wind up");
        }
    }

    /** An instant ability. */
    public Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action) {
        this(term, trigger, action, CastTime.instant());
    }

    public Ability withCast(CastTime cast) {
        return new Ability(this.term, this.trigger, this.action, cast);
    }

    private static boolean answersAnEvent(AbilityTrigger trigger) {
        return switch (trigger) {
            case OnDeathTrigger _, OnDodgeTrigger _, OnCriticalHitTakenTrigger _, OnFirstDamageTakenTrigger _ -> true;
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, TimeSinceLastHitTrigger _,
                 KinFallenTrigger _ -> false;
        };
    }
}
