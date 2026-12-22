package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * A line of heat run along the lane that crosses where the Iron Colossus will stop next, from the crossing toward the
 * exit its squad will run for, through {@code line}, and that exit glowing.
 *
 * @param broken where on it a further lane crosses, in points of the line: it breaks off there
 * @param reach how far the line has run from the crossing toward the exit, 0 to 1
 * @param heat  how strongly it shows, 0 to 1
 * @param glow  the exit's glow, in board pixels across
 */
public record ColossusHeatDraw(List<Vec2> line, List<Double> broken, float reach, float heat, float glow) implements ColossusBossDraw {

    public ColossusHeatDraw {
        line = List.copyOf(line);
        broken = List.copyOf(broken);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
