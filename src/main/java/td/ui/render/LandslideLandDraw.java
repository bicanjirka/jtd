package td.ui.render;

import java.util.List;

/** The land the Landslide raises round each of its bodies, on a board {@code width} by {@code height} pixels. */
public record LandslideLandDraw(List<Rise> rises, float width, float height) implements LandslideBossDraw {

    public LandslideLandDraw {
        rises = List.copyOf(rises);
    }

    /** Raises the hills up to {@code reach} round ({@code x, y}), those in the middle of it to {@code height} of what they are. */
    public record Rise(float x, float y, float reach, float height) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
