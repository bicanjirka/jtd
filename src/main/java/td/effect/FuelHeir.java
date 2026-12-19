package td.effect;

import td.damage.AttackOrigin;
import td.damage.DamageType;

import java.util.function.Function;

/**
 * Who takes what one source's share of a pool still holds once the enemy carrying it dies: a fire that passes on. The
 * share is handed once, whole, as an effect to bind to whom it lands on.
 */
@FunctionalInterface
public interface FuelHeir {

    /** No heir: the share dies with its carrier. */
    static FuelHeir none() {
        return (_, _, _) -> {
        };
    }

    /**
     * Hands what each source's share of {@code effect}, a dead carrier's that fell at {@code (x, y)}, still holds to
     * its heir; nothing for an effect that holds no fuel. Called once, as the death is taken, so nothing is passed twice.
     */
    static void passOn(Effect effect, double x, double y) {
        switch (effect.dynamics()) {
            case EffectDynamics.FuelPool pool -> {
                for (FuelContribution contribution : pool.fuel()) {
                    if (contribution.fuel() > 0f) {
                        contribution.heir().inherit(sink -> held(effect.kind(), pool.type(), contribution, sink), x, y);
                    }
                }
            }
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> {
            }
        }
    }

    /**
     * {@code share}, what a dead carrier's pool of {@code kind} dealing {@code type} still held of one source's, as a
     * pool of its own fed through {@code sink}: it names the same heir, and whom it lands on takes it as it was held.
     */
    private static Effect held(EffectKind kind, DamageType type, FuelContribution share, DamageSink sink) {
        return new Effect(kind, Effect.LASTING_TICKS, Effect.LASTING_TICKS, sink, AttackOrigin.none(),
                EffectDynamics.FuelPool.held(type, FuelContribution.of(sink, AttackOrigin.none(), share.fuel(),
                        share.heir()), Effect.STACK_INTERVAL_TICKS, Effect.FADE_STEP_TICKS));
    }

    /**
     * {@code share}, what a carrier that fell at {@code (x, y)} still held, as a pool on whom it lands once bound to the
     * sink that credits it there; whom it lands on takes it as it was held, and it names this heir again.
     */
    void inherit(Function<DamageSink, Effect> share, double x, double y);
}
