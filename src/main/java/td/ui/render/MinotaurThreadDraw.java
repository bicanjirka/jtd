package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The red thread pulled taut along {@code line}, in board pixels: ahead of a charge to the wall and through it, snapped as
 * the charge is stopped, or drawn from where it fell back the way it walked.
 *
 * @param strength how bright it is, 0 to 1
 * @param snapped  how far it has whipped back from its middle, 0 to 1; 0 while whole
 * @param drawn    how much of it is drawn from its first point on, 0 to 1
 */
public record MinotaurThreadDraw(List<Vec2> line, float strength, float snapped, float drawn) implements MinotaurBossDraw {

    public MinotaurThreadDraw {
        line = List.copyOf(line);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
