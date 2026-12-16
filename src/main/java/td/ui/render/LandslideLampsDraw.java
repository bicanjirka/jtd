package td.ui.render;

import td.path.Vec2;

import java.util.List;

/** The lamps on the cairns of a Landslide, in the order they were lit, the last of them {@code lit} of the way, 0 to 1. */
public record LandslideLampsDraw(List<Vec2> lamps, float lit, float seconds) implements LandslideBossDraw {

    public LandslideLampsDraw {
        lamps = List.copyOf(lamps);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
