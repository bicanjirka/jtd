package td.ui.render;

/**
 * One zone's disc in its patch, as far as the zone reaches. {@code fade} runs from 1 while it has time left to 0 when
 * it ends, for what stands on the disc to die down by, and {@code phase} is animation time, so that can flicker.
 */
public record ZoneDraw(float centerX, float centerY, float radius, float fade, float phase) {
}
