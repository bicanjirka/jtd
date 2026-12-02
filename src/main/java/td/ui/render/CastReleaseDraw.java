package td.ui.render;

/**
 * The moment an enemy's ability takes effect: a ring shaped by what it does, grown and faded from {@code progress}
 * (0 to 1).
 *
 * @param radius   how far the ability reaches
 * @param scale    the enemy's body scale, which sizes the ring's details
 * @param color    the colour of what it does
 * @param onAllies whether it reaches out to the enemies round it, not only the caster
 * @param alpha    how strongly it shows: faint on a hidden caster, as its other signs
 */
public record CastReleaseDraw(CastLook look, float centerX, float centerY, float radius, float scale, float progress,
                              MarkerLook color, boolean onAllies, float alpha) implements EnemyPulseDraw {
}
