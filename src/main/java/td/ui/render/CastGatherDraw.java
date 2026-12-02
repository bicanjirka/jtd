package td.ui.render;

/** An enemy gathering an ability before it casts: {@code progress} runs 0 to 1 up to the release. */
public record CastGatherDraw(MarkerLook color, float centerX, float centerY, float scale, float progress)
        implements EnemyPulseDraw {
}
