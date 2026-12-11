package td.enemy;

/**
 * A trigger and what it sets off, cast as {@code cast} says. An ability that answers an event (a death, a dodge, a
 * crit, the first hit, a Freeze, an effect's end, a kin's fall, a phase, a broken shield, its candles, a crossing, a shadow caught) is always instant: the moment it answers is gone by the
 * time a wind-up ends. One that answers an event that comes again may rest {@code cooldownTicks} after it fires, so a
 * stream of dodges or crits does not keep what it gives up for good.
 *
 * @param waitsOutHolds whether what stops or silences its caster only puts it off: a cast that is broken starts over, and
 *                      what a phase begins with comes, once the caster is free
 */
public record Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action, CastTime cast,
                      int cooldownTicks, boolean waitsOutHolds) {

    public Ability {
        if (!cast.isInstant() && answersAnEvent(trigger)) {
            throw new IllegalArgumentException(term + " answers an event, so it can't wind up");
        }
        if (cooldownTicks < 0) {
            throw new IllegalArgumentException(term + "'s cooldown must not be negative, was " + cooldownTicks);
        }
        if (cooldownTicks > 0 && !answersARepeatedEvent(trigger)) {
            throw new IllegalArgumentException(term + " does not answer an event that comes again, so it takes no cooldown");
        }
    }

    /** An instant ability. */
    public Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action) {
        this(term, trigger, action, CastTime.instant());
    }

    /** An ability cast as {@code cast}, with no cooldown. */
    public Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action, CastTime cast) {
        this(term, trigger, action, cast, 0, false);
    }

    public Ability withCast(CastTime cast) {
        return new Ability(this.term, this.trigger, this.action, cast, this.cooldownTicks, this.waitsOutHolds);
    }

    /** Resting {@code ticks} after it fires before it may answer again. */
    public Ability withCooldown(int ticks) {
        return new Ability(this.term, this.trigger, this.action, this.cast, ticks, this.waitsOutHolds);
    }

    /** Only put off by what stops or silences its caster. */
    public Ability waitingOutHolds() {
        return new Ability(this.term, this.trigger, this.action, this.cast, this.cooldownTicks, true);
    }

    /**
     * Whether it fires even while what stops or silences its caster holds: it answers a Freeze, which is what holds it,
     * begins a phase of a boss's fight, unless it {@link #waitsOutHolds}, answers its shield breaking, which the hit that broke
     * it may have stopped it with, answers its candles, which what stops it may have come with, or answers a crossing,
     * which does not come again.
     */
    boolean neverHeldBack() {
        return switch (this.trigger) {
            case PhaseBeganTrigger _ -> !this.waitsOutHolds;
            case OnFreezeTrigger _, ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _ -> true;
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, OnDeathTrigger _, TimeSinceLastHitTrigger _,
                 OnCriticalHitTakenTrigger _, OnFirstDamageTakenTrigger _, OnDodgeTrigger _, KinFallenTrigger _,
                 EffectEndedTrigger _, KinFallenNearbyTrigger _, ShadowCaughtTrigger _ -> false;
        };
    }

    private static boolean answersARepeatedEvent(AbilityTrigger trigger) {
        return switch (trigger) {
            case OnDodgeTrigger _, OnCriticalHitTakenTrigger _, OnFreezeTrigger _, EffectEndedTrigger _,
                 KinFallenNearbyTrigger _, ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _, ShadowCaughtTrigger _ -> true;
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, OnDeathTrigger _, TimeSinceLastHitTrigger _,
                 OnFirstDamageTakenTrigger _, KinFallenTrigger _, PhaseBeganTrigger _ -> false;
        };
    }

    private static boolean answersAnEvent(AbilityTrigger trigger) {
        return switch (trigger) {
            case OnDeathTrigger _, OnDodgeTrigger _, OnCriticalHitTakenTrigger _, OnFirstDamageTakenTrigger _,
                 OnFreezeTrigger _, EffectEndedTrigger _, KinFallenNearbyTrigger _, PhaseBeganTrigger _,
                 ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _, ShadowCaughtTrigger _ -> true;
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, TimeSinceLastHitTrigger _,
                 KinFallenTrigger _ -> false;
        };
    }
}
