package td.spell;

/**
 * The player's cast, as the window sends it: the spell's source, how many times the player passed to the next ready
 * tower, and the aim. The engine resolves the caster and the target when it lands.
 */
public record CastRequest(SpellSource source, int skip, AimInput aim) {
}
