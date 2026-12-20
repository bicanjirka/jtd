package td.ui.render;

/**
 * An enemy gathering an ability before it casts, its family's pieces round it: {@code progress} runs 0 to 1 up to the release.
 *
 * @param look  the family of what it is casting
 * @param color the colour of what it will give, as its release's
 * @param alpha how strongly it shows: faint on a hidden caster, never gone
 * @param seed  tells one caster's pieces from another's
 */
public record CastGatherDraw(CastLook look, MarkerLook color, float centerX, float centerY, float progress, float alpha, float seed)
        implements EnemyPulseDraw {
}
