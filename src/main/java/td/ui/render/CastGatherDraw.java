package td.ui.render;

/**
 * An enemy gathering an ability before it casts: {@code progress} runs 0 to 1 up to the release.
 *
 * @param look  the family of what it is casting, which colours the gathering
 * @param alpha how strongly it shows: faint on a hidden caster, never gone
 */
public record CastGatherDraw(CastLook look, float centerX, float centerY, float progress, float alpha)
        implements EnemyPulseDraw {
}
