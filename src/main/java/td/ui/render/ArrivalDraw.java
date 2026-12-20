package td.ui.render;

/**
 * An enemy that came by an ability instead of the gate: called in, split off or hatched. The tear it came out of opens behind its middle
 * {@code x, y} and is gone as {@code progress} runs from 0 to 1; {@code scale} is its body's.
 */
public record ArrivalDraw(float x, float y, float scale, float progress) implements EnemyPulseDraw {
}
