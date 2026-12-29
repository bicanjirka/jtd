package td.effect;

import td.stat.EnemyStat;
import td.stat.StatAccumulator;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/** What active effects add to their carrier's stats: each its own modifiers, and only the strongest slow of them all. */
final class EffectContribution {

    private EffectContribution() {
    }

    /** What every one of {@code active} adds together, as {@link ActiveEffects#contributeTo} says. Nothing here allocates. */
    static void addAll(Map<EffectKind, Effect> active, StatAccumulator<EnemyStat> accumulator) {
        float strongestSlow = 0f;
        float strongestCastSlow = 0f;
        for (Map.Entry<EffectKind, Effect> entry : active.entrySet()) {
            add(entry.getKey(), entry.getValue(), accumulator);
            if (!entry.getKey().isSpeedCeiling()) {
                strongestSlow = Math.max(strongestSlow, slowNow(entry.getValue(), active));
            }
            if (entry.getKey().slowsCasts()) {
                strongestCastSlow = Math.max(strongestCastSlow, slowNow(entry.getValue(), active));
            }
        }
        if (strongestSlow > 0f) {
            accumulator.multiply(EnemyStat.MOVE_SPEED, 1f - strongestSlow);
        }
        if (strongestCastSlow > 0f) {
            accumulator.multiply(EnemyStat.CAST_SPEED, 1f - strongestCastSlow);
        }
    }

    /** What {@code effect}, one of {@code active}, adds alone: its modifiers, and its slow if that is the one that counts. */
    static void addAlone(Effect effect, Map<EffectKind, Effect> active, StatAccumulator<EnemyStat> accumulator) {
        add(effect.kind(), effect, accumulator);
        strongestSlow(active.values()).filter(effect::equals)
                .ifPresent(slow -> accumulator.multiply(EnemyStat.MOVE_SPEED, 1f - slowNow(slow, active)));
        if (effect.kind().slowsCasts()) {
            accumulator.multiply(EnemyStat.CAST_SPEED, 1f - slowNow(effect, active));
        }
    }

    /** The slow that counts now: of equals, the first in kind order. */
    private static Optional<Effect> strongestSlow(Collection<Effect> active) {
        return active.stream()
                .filter(effect -> !effect.kind().isSpeedCeiling() && slowNow(effect) > 0f)
                .reduce((a, b) -> slowNow(b) > slowNow(a) ? b : a);
    }

    /** {@code effect}'s own modifiers, the active one of {@code kind}, and the ceiling it holds speed to if it is one. */
    private static void add(EffectKind kind, Effect effect, StatAccumulator<EnemyStat> accumulator) {
        switch (kind.rule().stacking()) {
            case COUNT -> kind.modifiersAt(effect.stacks()).applyTo(accumulator);
            case TIMED, POOL, DOSE -> kind.modifiersAt(1).applyTo(accumulator);
            // A heal's shares carry regeneration instead of stacks; a shield's and a Bleed's carry neither.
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

    /** The share of speed {@code effect}, one of {@code active}, takes away now, as the others make it; they leave a ceiling as it is. */
    static float slowNow(Effect effect, Map<EffectKind, Effect> active) {
        return effect.kind().isSpeedCeiling() ? slowNow(effect) : EffectInteractions.slowAmong(active.keySet(), slowNow(effect));
    }

    /**
     * The share of speed {@code effect} takes away now by itself: its strength, fading over the end of its own time, so one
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
