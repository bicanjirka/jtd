package td.enemy;

import td.effect.EffectKind;

import java.util.Optional;

/**
 * The most recent ability a mob released, recorded on the caster. {@code radius} is {@code 0} for one that reaches no
 * further than the caster. Needed because refreshing an effect on allies that already have it causes no gain or loss
 * transition, so the cast would otherwise be invisible.
 *
 * @param family what kind of thing the ability does
 * @param gives  the effect it puts on whoever it reaches, directly or through the ground it leaves; empty for one that
 *               gives none
 * @param radius how far it reaches, in pixels
 * @param tick   the tick it was released on
 */
public record AbilityCast(CastFamily family, Optional<EffectKind> gives, float radius, int tick) {

    /** {@code action} released on tick {@code tick}, reaching {@code radius} pixels. */
    static AbilityCast of(AbilityAction action, float radius, int tick) {
        return new AbilityCast(CastFamily.of(action), givenBy(action), radius, tick);
    }

    /** The effect {@code action} puts on whoever it reaches. */
    private static Optional<EffectKind> givenBy(AbilityAction action) {
        return switch (action) {
            case ApplyEffectAction apply -> Optional.of(apply.template().kind());
            case LeaveZoneAction zone -> switch (zone.kind()) {
                case HEALING_GROUND -> Optional.of(EffectKind.HEAL);
                case HASTE_GROUND -> Optional.of(EffectKind.HASTENED);
                case WARD_MINE -> Optional.of(EffectKind.SHIELD);
                case BLINDING_FIELD -> Optional.empty();
                case BURNING_GROUND, TAR, FROST_GROUND, FALLOUT, FLARE -> throw new IllegalArgumentException(
                        zone.kind() + " is a tower zone, not an enemy one");
            };
            case SpawnEnemiesAction _, ShoveAlliesAction _, RewindAction _ -> Optional.empty();
        };
    }
}
