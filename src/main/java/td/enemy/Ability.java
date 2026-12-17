package td.enemy;

/**
 * A trigger and what it sets off, cast as {@code cast} says. An ability that answers an event is always instant: the
 * moment it answers is gone by the time a wind-up ends. One that answers an event that comes again may rest
 * {@code cooldownTicks} after it fires, so a stream of dodges or crits does not keep what it gives up for good.
 *
 * @param waitsOutHolds whether what stops or silences its caster only puts it off: a cast that is broken starts over, and
 *                      what would fire even so comes once the caster is free
 * @param phases        the phases of its caster's fight in which it counts and fires at all
 */
public record Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action, CastTime cast,
                      int cooldownTicks, boolean waitsOutHolds, PhaseSpan phases) implements PhaseBound {

    public Ability {
        if (!cast.isInstant() && trigger.occasion().isEvent()) {
            throw new IllegalArgumentException(term + " answers an event, so it can't wind up");
        }
        if (cooldownTicks < 0) {
            throw new IllegalArgumentException(term + "'s cooldown must not be negative, was " + cooldownTicks);
        }
        if (cooldownTicks > 0 && trigger.occasion() != AbilityTrigger.Occasion.EVENT) {
            throw new IllegalArgumentException(term + " does not answer an event that comes again, so it takes no cooldown");
        }
        if (waitsOutHolds && cast.isInstant() && !trigger.evenWhileHeld()) {
            throw new IllegalArgumentException(term + " neither winds up nor fires while held, so it waits out no hold");
        }
    }

    /** An instant ability. */
    public Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action) {
        this(term, trigger, action, CastTime.instant());
    }

    /** An ability cast as {@code cast}, with no cooldown, in every phase. */
    public Ability(AbilityTerm term, AbilityTrigger trigger, AbilityAction action, CastTime cast) {
        this(term, trigger, action, cast, 0, false, PhaseSpan.all());
    }

    public Ability withCast(CastTime cast) {
        return new Ability(this.term, this.trigger, this.action, cast, this.cooldownTicks, this.waitsOutHolds, this.phases);
    }

    /** Resting {@code ticks} after it fires before it may answer again. */
    public Ability withCooldown(int ticks) {
        return new Ability(this.term, this.trigger, this.action, this.cast, ticks, this.waitsOutHolds, this.phases);
    }

    /** The same ability doing {@code action} in place of its own. */
    Ability withAction(AbilityAction action) {
        return new Ability(this.term, this.trigger, action, this.cast, this.cooldownTicks, this.waitsOutHolds, this.phases);
    }

    /** Only put off by what stops or silences its caster. */
    public Ability waitingOutHolds() {
        return new Ability(this.term, this.trigger, this.action, this.cast, this.cooldownTicks, true, this.phases);
    }

    /** Only in {@code span} of its caster's fight. */
    public Ability inPhases(PhaseSpan span) {
        return new Ability(this.term, this.trigger, this.action, this.cast, this.cooldownTicks, this.waitsOutHolds, span);
    }

    @Override
    public int namedPhase() {
        return Math.max(this.phases.latestNamed(), this.trigger.namedPhase());
    }

    /** Whether a cast of it that is broken starts over before any other, rather than waiting for its trigger again. */
    boolean startsOverWhenBroken() {
        return this.waitsOutHolds || this.trigger.occasion() == AbilityTrigger.Occasion.ONCE;
    }

    /** Whether it fires even while what stops or silences its caster holds. */
    boolean neverHeldBack() {
        return this.trigger.evenWhileHeld() && !this.waitsOutHolds;
    }
}
