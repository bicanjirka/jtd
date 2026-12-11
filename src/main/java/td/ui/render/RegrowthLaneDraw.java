package td.ui.render;

import java.util.List;

/** The small tails that grow along the lane the Regrowth takes. */
public record RegrowthLaneDraw(List<Sprout> sprouts, float seconds) implements RegrowthBossDraw {

    /**
     * One of them, rooted at ({@code x, y}).
     *
     * @param size  how tall it is, in cells
     * @param right whether it leans right
     */
    public record Sprout(float x, float y, float size, boolean right, int seed, State state) {
    }

    /** Whether it only grows, what heals the boss runs past it, or it withers. */
    public enum State { GROWING, LIT, DRY }

    public RegrowthLaneDraw {
        sprouts = List.copyOf(sprouts);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
