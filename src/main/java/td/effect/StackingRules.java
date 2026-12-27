package td.effect;

/**
 * How an effect applied again joins the one of its kind already active: each rule takes the effect there and the one
 * coming in, and gives the effect to hold. With none there, what comes in holds.
 */
final class StackingRules {

    private StackingRules() {
    }

    /**
     * A timed kind applied again: one that is not renewed only takes the stronger ice, of two slows the stronger holds,
     * a growing slow starts over from what it had grown to, and anything else keeps the stronger and the longer time, so
     * a weak top-up never cuts short a strong effect.
     */
    static Effect timed(Effect held, Effect incoming) {
        if (incoming.kind().isNotRenewed()) {
            return encased(held, incoming);
        }
        if (incoming.grownSlow() > 0f && incoming.grownSlow() >= held.grownSlow()) {
            return incoming.withRemainingTicks(Math.max(held.remainingTicks(), incoming.remainingTicks()));
        }
        return incoming.slowStrength() > 0f ? strongerSlowOf(held, incoming) : strongerOf(held, incoming);
    }

    /** This freeze, held as it is, but made of the stronger of its ice and {@code incoming}'s; any other effect as it is. */
    private static Effect encased(Effect held, Effect incoming) {
        return switch (held.dynamics()) {
            case EffectDynamics.OneClock one -> held.withDynamics(one.encasedAlsoBy(incoming.ice()));
            case EffectDynamics.Shares _ -> held;
        };
    }

    /**
     * An effect kept in shares with {@code incoming}'s joined in: each refreshes its source's share or adds its own, and a
     * Bleed is always one more.
     */
    static Effect joined(Effect held, Effect incoming) {
        EffectDynamics joined = switch (incoming.dynamics()) {
            case EffectDynamics.HealOverTime more -> held.heals().with(more);
            case ShieldPool more -> held.shields().with(more);
            case EffectDynamics.StackShares more -> held.shareOfStacks().with(more);
            case EffectDynamics.Bleeds more -> held.bleeding().with(more);
            case EffectDynamics.OneClock _ -> throw incoming.wrongFamily("kept in shares");
        };
        return new Effect(held.kind(), held.remainingTicks(), Math.max(held.authoredDurationTicks(),
                incoming.authoredDurationTicks()), held.sink(), held.origin(), joined);
    }

    /** A dose with {@code incoming}'s added, lasting as long as both together run. */
    static Effect dosed(Effect held, Effect incoming) {
        EffectDynamics.Dose dose = doseOf(held).plus(doseOf(incoming));
        int ticks = dose.ticksLeft();
        return new Effect(held.kind(), ticks, Math.max(held.authoredDurationTicks(), ticks), held.sink(), held.origin(), dose);
    }

    /** A pool fed {@code incoming}'s fuel. */
    static Effect fed(Effect held, Effect incoming) {
        return held.withDynamics(poolOf(held).fedBy(poolOf(incoming)));
    }

    /**
     * The stacks a shared count holds once {@code incoming} lands on the {@code before} it holds: an application adds its
     * stacks up to the kind's cap, a holder raises it to its own level, never past the cap, and adds nothing.
     */
    static int countedStacks(int before, Effect incoming) {
        int cap = incoming.kind().maxStacks();
        return incoming.isHolder() ? Math.max(before, Math.min(cap, incoming.stacks()))
                : Math.min(cap, before + incoming.stacks());
    }

    private static Effect strongerOf(Effect a, Effect b) {
        Effect stronger = magnitude(a) >= magnitude(b) ? a : b;
        return stronger.withRemainingTicks(Math.max(a.remainingTicks(), b.remainingTicks()));
    }

    /** Of two slows of one kind, the stronger with its own time, so a weak long one can't stretch it; of equals, the longer. */
    private static Effect strongerSlowOf(Effect held, Effect incoming) {
        if (held.slowStrength() != incoming.slowStrength()) {
            return held.slowStrength() > incoming.slowStrength() ? held : incoming;
        }
        return held.remainingTicks() >= incoming.remainingTicks() ? held : incoming;
    }

    /** How hard an effect bites, in a unit specific to its family; only compared within one kind. */
    private static float magnitude(Effect effect) {
        return switch (effect.dynamics()) {
            // On/off, not gradated - any reapplication is at least as strong as what's already active.
            case EffectDynamics.Flag _, EffectDynamics.Encasing _ -> 1f;
            case EffectDynamics.Stacks stacks -> stacks.stacks();
            case EffectDynamics.StackShares shares -> shares.stacks();
            case EffectDynamics.Slow slow -> slow.strength();
            case FuelPool _ -> effect.fuelLevel();
            case EffectDynamics.HealOverTime heal -> heal.perTick();
            case ShieldPool shield -> shield.remaining();
            case EffectDynamics.Bleeds bleeds -> bleeds.bleeds().size();
            case EffectDynamics.GrowingSlow _ -> effect.grownSlow();
            case EffectDynamics.Dose dose -> dose.perTick();
            case EffectDynamics.TurnPool pool -> pool.left();
        };
    }

    private static EffectDynamics.Dose doseOf(Effect effect) {
        return switch (effect.dynamics()) {
            case EffectDynamics.Dose dose -> dose;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> throw effect.wrongFamily("a dose");
        };
    }

    private static FuelPool poolOf(Effect effect) {
        return switch (effect.dynamics()) {
            case FuelPool pool -> pool;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> throw effect.wrongFamily("a pool");
        };
    }
}
