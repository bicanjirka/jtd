package td.ui.render;

/**
 * The moment an enemy's ability takes effect: its family's pieces thrown out to its reach over {@code progress}
 * (0 to 1).
 *
 * @param radius   how far the ability reaches
 * @param color    the colour of what it does
 * @param alpha    how strongly it shows: faint on a hidden caster, as its other signs
 * @param seed     the caster's, so the pieces it gathered are those it throws
 */
public record CastReleaseDraw(CastLook look, float centerX, float centerY, float radius, float progress,
                              MarkerLook color, float alpha, float seed) implements EnemyPulseDraw {
}
