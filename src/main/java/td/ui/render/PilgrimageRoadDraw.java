package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The road of light the Pilgrimage has walked, which its march walks after it.
 *
 * @param course   from its foot back to the head of the lane
 * @param width    in board pixels
 * @param strength 0 to 1
 */
public record PilgrimageRoadDraw(List<Vec2> course, float width, float strength) implements PilgrimageBossDraw {

    public PilgrimageRoadDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
