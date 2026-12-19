package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The lamps of the fallen Pilgrimage, let go along the road and rising out over the board.
 *
 * @param course the road they rise from
 * @param share  how far up they are, 0 to 1 once all are gone
 */
public record PilgrimageLanternsDraw(List<Vec2> course, float share) implements PilgrimageBossDraw {

    /** The share by which the last of them has been let go. */
    public static final float ALL_RISEN = 0.4f;

    public PilgrimageLanternsDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.HIGH_AIR;
    }
}
