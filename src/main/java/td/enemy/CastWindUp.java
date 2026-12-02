package td.enemy;

import td.effect.EffectKind;

import java.util.Optional;

/**
 * A cast being wound up.
 *
 * @param gives the effect it will put on whoever it reaches, as {@link AbilityCast#gives} says once released
 * @param fill  how far it is wound up, from {@code 0} to {@code 1}
 */
public record CastWindUp(CastFamily family, Optional<EffectKind> gives, CastStance stance, float fill) {
}
