package td.enemy;

/**
 * The most recent ability a mob released, recorded on the caster. {@code radius} is {@code 0} for one that reaches no
 * further than the caster. Needed because refreshing an effect on allies that already have it causes no gain or loss
 * transition, so the cast would otherwise be invisible.
 */
public record AbilityCast(CastFamily family, float radius, int tick) {
}
