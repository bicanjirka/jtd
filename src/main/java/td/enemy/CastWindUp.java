package td.enemy;

/**
 * A cast being wound up.
 *
 * @param fill how far it is wound up, from {@code 0} to {@code 1}
 */
public record CastWindUp(CastFamily family, CastStance stance, float fill) {
}
