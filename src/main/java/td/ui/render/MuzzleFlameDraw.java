package td.ui.render;

/**
 * The fire of a rifle's shot at its muzzle ({@code x}, {@code y}), thrown along {@code headingRadians}, {@code progress} 0..1
 * through it and {@code size} times the common size; a {@code braked} muzzle throws some of it out to both sides.
 */
public record MuzzleFlameDraw(float x, float y, float headingRadians, float size, boolean braked, float progress,
                              float cellPixels) implements TowerMomentDraw {
}
