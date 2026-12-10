package td.ui.render;

import java.util.Optional;

/**
 * One of the Vigil's candles, and the petal of its window that burns with it.
 *
 * @param look  what lit it, or is about to; empty for a light of its own
 * @param lit   how far it has lit, 0 to 1
 * @param catching how near its wick is to lighting, 0 to 1
 * @param smoke how far the smoke has gone off one that went out, 1 for none
 */
public record VigilFlame(Optional<MarkerLook> look, float lit, float catching, float smoke) {

    /** Out, and cold. */
    public static final VigilFlame COLD = new VigilFlame(Optional.empty(), 0f, 0f, 1f);

    /** {@code lit} of the way lit in a light of its own. */
    public static VigilFlame own(float lit) {
        return new VigilFlame(Optional.empty(), lit, 0f, 1f);
    }

    /** Just gone out. */
    public static VigilFlame snuffed(float smoke) {
        return new VigilFlame(Optional.empty(), 0f, 0f, smoke);
    }
}
