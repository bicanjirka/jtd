package td.ui.render;

/**
 * The ground a Menhir comes down on, at {@code x, y}, a cell {@code cell} pixels wide: the shadow that gathers there
 * over its {@code fall}, 0..1, then the crater it smashes, {@code settle} 0..1 of the way through its landing and
 * {@code left} of it still there. {@code seed} tells one crater from another.
 */
public record MenhirGroundDraw(float x, float y, float cell, float fall, float settle, float left, int seed)
        implements TowerLifeDraw {
}
