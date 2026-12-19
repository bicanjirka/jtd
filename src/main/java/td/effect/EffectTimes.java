package td.effect;

import java.util.Optional;
import java.util.function.IntUnaryOperator;

/** How an effect's time runs down, and what scales in its place as it comes in. */
final class EffectTimes {

    private EffectTimes() {
    }

    /**
     * {@code effect} with {@code ticks} gone from the time it has left, from each share's for one kept in shares; empty
     * once none is left.
     */
    static Optional<Effect> after(Effect effect, int ticks) {
        if (effect.isLasting() && effect.shieldShares().isEmpty()) {
            return Optional.of(effect);
        }
        EffectDynamics dynamics = switch (effect.dynamics()) {
            case EffectDynamics.Shares shares -> shares.retimed(left -> left - ticks);
            case EffectDynamics.OneClock one -> one;
        };
        Effect after = new Effect(effect.kind(), effect.remainingTicks() - ticks, effect.authoredDurationTicks(),
                effect.sink(), effect.origin(), dynamics);
        return after.remainingTicks() > 0 ? Optional.of(after) : Optional.empty();
    }

    /** {@code effect} at {@code factor}: the amount it holds, or else its time. */
    static Effect scaled(Effect effect, float factor) {
        return switch (effect.dynamics()) {
            case EffectDynamics.Amount amount -> effect.withDynamics(amount.scaledBy(factor));
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> lengthened(effect, factor);
        };
    }

    /**
     * Both the remaining and the authored duration times {@code factor}, rounded and never below a tick, and a shared
     * count's fade step with them.
     */
    static Effect lengthened(Effect effect, float factor) {
        if (effect.isLasting() && factor > 0f) {
            return effect;
        }
        IntUnaryOperator length = ticks -> Math.max(1, Math.round(ticks * factor));
        return switch (effect.dynamics()) {
            // A dose's time follows its rate, so it is the rate that scales.
            case EffectDynamics.Dose dose -> {
                EffectDynamics.Dose scaled = dose.scaledBy(factor);
                yield new Effect(effect.kind(), scaled.ticksLeft(), scaled.ticksLeft(), effect.sink(), effect.origin(), scaled);
            }
            case EffectDynamics.Stacks stacks ->
                    lengthened(effect, length, stacks.withFadeTicks(length.applyAsInt(stacks.fadeTicks())));
            case EffectDynamics.Shares shares -> lengthened(effect, length, shares.retimed(length));
            case EffectDynamics.Flag _, EffectDynamics.Encasing _, EffectDynamics.Slow _, EffectDynamics.Distance _,
                 EffectDynamics.GrowingSlow _, EffectDynamics.Amount _ -> lengthened(effect, length, effect.dynamics());
        };
    }

    private static Effect lengthened(Effect effect, IntUnaryOperator length, EffectDynamics dynamics) {
        return new Effect(effect.kind(), length.applyAsInt(effect.remainingTicks()),
                length.applyAsInt(effect.authoredDurationTicks()), effect.sink(), effect.origin(), dynamics);
    }
}
