package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * A toll of the Pilgrimage's bell, running along the road.
 *
 * @param course   the road it lights, from its front back
 * @param width    how wide its front is, in board pixels
 * @param strength 1 as it is tolled to 0 as it dies away
 * @param clear    how far it has come out from under the train to the open road, where pilgrims walk over it: 0 to 1
 */
public record PilgrimageTollDraw(List<Vec2> course, float width, float strength, float clear) implements PilgrimageBossDraw {

    public PilgrimageTollDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
