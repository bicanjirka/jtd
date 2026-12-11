package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * Some of the line the Last Lap leaves on its lane.
 *
 * @param stretches the corners of each stretch of it
 * @param heat      how hot it burns: the lap it is on, the first 0, or one more right behind the boss
 * @param isCut     whether each stretch shows where it ends
 */
public record LastLapLineDraw(List<List<Vec2>> stretches, int heat, boolean isCut) implements LastLapBossDraw {

    public LastLapLineDraw {
        stretches = List.copyOf(stretches);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
