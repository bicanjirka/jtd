package td.ui.render;

/**
 * The frost an Ice Wake lays on the ground round a frozen enemy, out to how far it chills, in the tone of the ice the
 * enemy wears; {@code variant} picks how its rime lies, {@code unit} is a cell.
 */
public record IceWakeDraw(float centerX, float centerY, float radius, EffectLook ice, int variant, float unit)
        implements TowerEffectDraw {
}
