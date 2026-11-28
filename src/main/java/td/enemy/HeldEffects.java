package td.enemy;

import td.effect.Effect;
import td.effect.EffectKind;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The effects an enemy holds, for a reader that needs an effect's own state or the whole set of kinds. */
public interface HeldEffects {

    /** Every effect active on it now, in kind order; a dead enemy keeps the ones it died under. */
    List<Effect> activeEffects();

    /** The active effect of {@code kind}, if there is one. */
    default Optional<Effect> activeEffect(EffectKind kind) {
        return this.activeEffects().stream().filter(effect -> effect.kind() == kind).findFirst();
    }

    /** Active effect kinds, in a stable order. */
    Set<EffectKind> activeEffectKinds();
}
