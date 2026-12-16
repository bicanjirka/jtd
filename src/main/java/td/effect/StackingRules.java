package td.effect;

import td.damage.AttackOrigin;

import java.util.ArrayList;
import java.util.List;

/**
 * How an effect applied again joins the one of its kind already active: each rule takes the effect there and the one
 * coming in, and gives the effect to hold. With none there, what comes in holds; heals, shields, stat debuffs in shares
 * and doses join by their own rules ({@link Effect#joinedBy}, {@link Effect#dosedBy}).
 */
final class StackingRules {

    private StackingRules() {
    }

    /**
     * A timed kind applied again: one that is not renewed only takes the stronger ice, of two slows the stronger holds,
     * and anything else keeps the stronger and the longer time, so a weak top-up never cuts short a strong effect.
     */
    static Effect timed(Effect held, Effect incoming) {
        if (incoming.kind().isNotRenewed()) {
            return held.encasedAlsoBy(incoming);
        }
        return incoming.slowStrength() > 0f ? strongerSlowOf(held, incoming) : strongerOf(held, incoming);
    }

    /**
     * A pool fed {@code incoming}'s fuel, with no cap: fuel from a source already feeding it joins that source's share,
     * so every source is credited for its own and a stream fed every tick stays one share. The fade step of the marks it
     * holds is the last application's.
     */
    static Effect fed(Effect pool, Effect incoming) {
        List<FuelContribution> fuel = new ArrayList<>(pool.fuel());
        for (FuelContribution more : incoming.fuel()) {
            int own = more.origin() == AttackOrigin.none() ? -1 : indexOfOrigin(fuel, more.origin());
            if (own >= 0) {
                fuel.set(own, fuel.get(own).fedBy(more.fuel()));
            } else {
                fuel.add(more);
            }
        }
        return pool.withFuel(fuel).withFuelFade(incoming.fadeTicks());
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
            case EffectDynamics.FuelPool _ -> effect.fuelLevel();
            case EffectDynamics.HealOverTime heal -> heal.perTick();
            case EffectDynamics.ShieldPool shield -> shield.remaining();
            case EffectDynamics.Distance distance -> distance.perCell().amount();
            case EffectDynamics.GrowingSlow _ -> effect.grownSlow();
            case EffectDynamics.Dose dose -> dose.perTick();
            case EffectDynamics.TurnPool pool -> pool.left();
        };
    }

    private static int indexOfOrigin(List<FuelContribution> fuel, AttackOrigin origin) {
        for (int i = 0; i < fuel.size(); i++) {
            if (fuel.get(i).origin().equals(origin)) {
                return i;
            }
        }
        return -1;
    }
}
