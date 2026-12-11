package td.ui.render;

import java.util.List;

/** The seams across the lanes between the stretches the Haunting has yet to walk, each {@code reach} pixels to either side. */
public record HauntingSeamsDraw(List<Seam> seams, float reach) implements HauntingBossDraw {

    public HauntingSeamsDraw {
        seams = List.copyOf(seams);
    }

    /**
     * One, at its middle.
     *
     * @param acrossX across the lane, one long
     * @param light   how brightly it shows, 0 to 1
     */
    public record Seam(float x, float y, float acrossX, float acrossY, float light) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
