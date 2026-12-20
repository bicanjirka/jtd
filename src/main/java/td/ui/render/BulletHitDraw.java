package td.ui.render;

/**
 * Where a bullet of {@code round} struck a body at ({@code x}, {@code y}), {@code progress} 0..1 after it: what it throws on
 * along {@code headingRadians}, the way it flew. {@code seed} tells one hit from another.
 */
public record BulletHitDraw(BulletRound round, float x, float y, float headingRadians, float progress, int seed,
                            float cellPixels) implements RifleShotDraw {
}
