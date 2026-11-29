package td.ui.render;

/**
 * A line from a tower to its target, or from a splash centre to a mob it caught.
 * {@code strokeWidth} thins as the tower recharges; {@code alpha} (0..1) fades the look's colour.
 */
public record BeamDraw(EffectLook look, float fromX, float fromY, float toX, float toY,
                       float strokeWidth, float alpha) implements TowerEffectDraw {

    /** A beam at its look's own opacity. */
    public static BeamDraw solid(EffectLook look, float fromX, float fromY, float toX, float toY,
            float strokeWidth) {
        return new BeamDraw(look, fromX, fromY, toX, toY, strokeWidth, 1f);
    }
}
