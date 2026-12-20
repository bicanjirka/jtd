package td.ui.render;

/**
 * One zone's disc in its patch, as far as the zone reaches. {@code fade} is how much of what stands on the disc is up, from 1
 * down to 0 as the zone ends, {@code phase} is animation time, so that can flicker, and {@code stir} how much the enemies
 * on it stir that up, from 0 to 1.
 */
public record ZoneDraw(float centerX, float centerY, float radius, float fade, float phase, float stir) {
}
