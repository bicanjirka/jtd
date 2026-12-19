package td.effect;

import td.stat.EnemyStat;
import td.stat.StatAccumulator;

/** What one active effect adds to its carrier's stats, its slow apart, which only the strongest of all adds. */
final class EffectContribution {

    private EffectContribution() {
    }

    /** {@code effect}'s own modifiers, the active one of {@code kind}, and the ceiling it holds speed to if it is one. */
    static void add(EffectKind kind, Effect effect, StatAccumulator<EnemyStat> accumulator) {
        switch (kind.rule().stacking()) {
            case COUNT -> kind.modifiersAt(effect.stacks()).applyTo(accumulator);
            case TIMED, POOL, DOSE -> kind.modifiersAt(1).applyTo(accumulator);
            // A heal's shares carry regeneration instead of stacks; a shield's carry neither.
            case SHARES -> {
                if (kind.maxStacks() > 0) {
                    kind.modifiersAt(effect.stacks()).applyTo(accumulator);
                } else {
                    accumulator.addFlat(EnemyStat.REGENERATION, effect.healPerTick());
                }
            }
        }
        if (kind.isSpeedCeiling()) {
            accumulator.capAtShareOfBase(EnemyStat.MOVE_SPEED, 1f - slowNow(effect));
        }
    }

    /** Whether {@code after}, of {@code kind}, adds to the stats what {@code before} did, slow included. */
    static boolean same(EffectKind kind, Effect before, Effect after) {
        if (before == after) {
            return true;
        }
        if (slowNow(before) != slowNow(after)) {
            return false;
        }
        return switch (kind.rule().stacking()) {
            case COUNT -> before.stacks() == after.stacks();
            case TIMED, POOL, DOSE -> true;
            case SHARES -> kind.maxStacks() > 0 ? before.stacks() == after.stacks()
                    : before.healPerTick() == after.healPerTick();
        };
    }

    /**
     * The share of speed {@code effect} takes away now: its strength, fading over the end of its own time, so one
     * refreshed each pulse never fades. A growing slow does not fade: it ends at its strongest.
     */
    static float slowNow(Effect effect) {
        return switch (effect.dynamics()) {
            case EffectDynamics.GrowingSlow _ -> effect.grownSlow();
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> fadingSlowNow(effect);
        };
    }

    private static float fadingSlowNow(Effect effect) {
        float strength = effect.slowStrength();
        if (strength <= 0f) {
            return 0f;
        }
        int fadeTicks = Math.clamp(effect.authoredDurationTicks(), 1, ActiveEffects.SLOW_FADE_TICKS);
        return strength * Math.min(1f, (float) effect.remainingTicks() / fadeTicks);
    }
}
