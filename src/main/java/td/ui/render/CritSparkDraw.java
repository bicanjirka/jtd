package td.ui.render;

/**
 * A brief burst off an enemy's body where a critical hit landed.
 *
 * @param wide     how far to either side of {@code x, y} what it bursts off reaches: the body, or the shell or ice round it
 * @param high     how far above and below
 * @param cell     the board's pixels a cell
 * @param toward   the way it bursts off the body, in radians
 * @param progress {@code 0} when it landed, {@code 1} gone
 */
public record CritSparkDraw(float x, float y, float wide, float high, float cell, float toward, float progress) implements BoardDraw {
}
