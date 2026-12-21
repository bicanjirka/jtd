package td.ui.render;

/**
 * A front of {@code ice} going out over the ground from ({@code centerX}, {@code centerY}), its edge {@code radius}
 * pixels out: what it has come to, it has struck. {@code unit} is a cell.
 */
public record IceFrontDraw(EffectLook ice, float centerX, float centerY, float radius, float unit)
        implements TowerEffectDraw {
}
