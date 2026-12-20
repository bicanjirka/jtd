package td.ui.render;

/**
 * A Mortar of {@code tier} at ({@code centerX}, {@code centerY}) reloading as {@code pose} says: the shell being carried
 * from where its shells stand into the barrel it is loaded in, which {@code headingRadians} turns.
 */
public record ShellCarryDraw(int tier, float centerX, float centerY, float cellPixels, TowerPose pose, float headingRadians)
        implements TowerMomentDraw {
}
