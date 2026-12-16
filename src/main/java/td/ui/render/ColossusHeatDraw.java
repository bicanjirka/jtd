package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * A line of heat run along the lane that crosses where the Iron Colossus will stop next, from the crossing toward the
 * exit its squad will run for, through {@code line}, and that exit glowing.
 *
 * @param reach how far the line has run from the crossing toward the exit, 0 to 1
 * @param heat  how strongly it shows, 0 to 1
 * @param glow  the exit's glow, in board pixels across
 */
public record ColossusHeatDraw(List<Vec2> line, float reach, float heat, float glow) implements ColossusBossDraw {

    public ColossusHeatDraw {
        line = List.copyOf(line);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
