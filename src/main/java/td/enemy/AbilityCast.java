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
    static Optional<EffectKind> givenBy(AbilityAction action) {
        return switch (action) {
            case ApplyEffectAction apply -> Optional.of(apply.template().kind());
            case LeaveZoneAction zone -> zone.kind().gives();
            case BirthAction _, FellCalledAction _, ShoveAlliesAction _, RestoringAction _, FreezeTowersAction _, BlackoutAction _,
                 SignalAction _ -> Optional.empty();
        };
    }
}
