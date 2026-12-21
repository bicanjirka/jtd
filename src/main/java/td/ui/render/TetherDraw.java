package td.ui.render;

/**
 * One hold of the Tether: a ring of {@code radius} round what it holds at {@code x}, {@code y}, and its thread to the
 * tear it hangs from at {@code anchorX}, {@code anchorY}, in board pixels.
 */
public record TetherDraw(float x, float y, float anchorX, float anchorY, float radius) implements LevelSpellDraw {
}
