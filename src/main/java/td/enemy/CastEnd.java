package td.enemy;

/**
 * How a cast ended.
 *
 * @param windUp what was being cast, and how far it was wound up when it ended: in full once released
 * @param tick   the game tick it ended on
 */
public record CastEnd(CastWindUp windUp, CastOutcome outcome, int tick) {
}
