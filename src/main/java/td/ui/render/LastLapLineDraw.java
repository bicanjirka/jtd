package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * Some of the line the Last Lap leaves on its lane.
 *
 * @param heat      how hot it burns: the lap it is on, the first 0, or one more right behind the boss
 * @param isCut     whether each stretch lies torn off at its ends; else it thins all the way back from where it is laid
 */
public record LastLapLineDraw(List<Stretch> stretches, int heat, boolean isCut) implements LastLapBossDraw {
    /** The corners of one stretch of it, which begins {@code from} board pixels into the lap. */
    public record Stretch(List<Vec2> corners, double from) {
        public Stretch {
            corners = List.copyOf(corners);
        }
    }


    public LastLapLineDraw {
        stretches = List.copyOf(stretches);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
