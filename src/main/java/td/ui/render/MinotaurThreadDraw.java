package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The thread the Minotaur leaves glowing along its lane, through {@code line}, in board pixels, from where it fell.
 *
 * @param drawn how much of it is drawn from its first point on, 0 to 1
 */
public record MinotaurThreadDraw(List<Vec2> line, float drawn) implements MinotaurBossDraw {

    public MinotaurThreadDraw {
        line = List.copyOf(line);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
