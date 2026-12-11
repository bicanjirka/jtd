package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The stretch the Haunting walks, filling from its start as it is hurt there.
 *
 * @param course  the lane along it, at even steps
 * @param covered how much of what keeps the mist off it has been dealt, 0 to 1
 * @param whole   how long ago all of it had been, 0 to 1; a negative number while it has not
 * @param closed  how far it has closed up now that it was crossed, 0 to 1
 * @param half    whether half of it is behind the Haunting, which is seen from there on
 */
public record HauntingTrackDraw(List<Vec2> course, float covered, float whole, float closed, boolean half) implements HauntingBossDraw {

    public HauntingTrackDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
