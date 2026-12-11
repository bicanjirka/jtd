package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * A toll of the Pilgrimage's bell, running along the road.
 *
 * @param course   the road it lights, from its front back
 * @param width    how wide its front is, in board pixels
 * @param strength 1 as it is tolled to 0 as it dies away
 */
public record PilgrimageTollDraw(List<Vec2> course, float width, float strength) implements PilgrimageBossDraw {

    public PilgrimageTollDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
