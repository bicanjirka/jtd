package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The lamps of a dead Landslide gone up over a whole board {@code width} by {@code height} pixels to be stars of it.
 *
 * @param lamps where each rose from
 * @param share from 0 as they rise to 1 as they have faded
 */
public record LandslideStarsDraw(List<Vec2> lamps, float width, float height, float share, float seconds) implements LandslideBossDraw {

    public LandslideStarsDraw {
        lamps = List.copyOf(lamps);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.HIGH_AIR;
    }
}
