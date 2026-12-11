package td.ui.render;

import java.util.List;

/**
 * The ground the Citadel's feet have broken.
 *
 * @param hot whether the fire in it burns in them
 */
public record CitadelTracksDraw(List<Print> prints, boolean hot, float alpha) implements CitadelBossDraw {

    /**
     * @param gone how far it has closed again, 0 to 1
     * @param seed what decides its shape
     */
    public record Print(float x, float y, float size, float gone, int seed) {
    }

    public CitadelTracksDraw {
        prints = List.copyOf(prints);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
