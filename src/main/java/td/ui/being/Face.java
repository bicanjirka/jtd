package td.ui.being;

import java.awt.Color;
import java.util.Optional;

/**
 * What a head shows on the side it faces: a dark patch of {@code patchSize} of the head, if it has one, in the shape of
 * its {@code opening}, and a pair of eyes.
 */
public record Face(Optional<Color> patch, double patchSize, Opening opening, Eyes eyes) {

    /** The patch's shape: a hood's round opening, or a helm's slit running round the head through both eyes. */
    public enum Opening {
        ROUND,
        SLIT
    }

    /** Eyes in the dark of a hood or a visor. */
    public static Face hooded(Color patch, double patchSize, Eyes eyes) {
        return new Face(Optional.of(patch), patchSize, Opening.ROUND, eyes);
    }

    /** Eyes in the dark of a helm's slit, {@code height} of the head tall. */
    public static Face slit(Color patch, double height, Eyes eyes) {
        return new Face(Optional.of(patch), height, Opening.SLIT, eyes);
    }

    /** Eyes on the head itself. */
    public static Face bare(Eyes eyes) {
        return new Face(Optional.empty(), 0, Opening.ROUND, eyes);
    }

    /**
     * A pair of eyes: how big against the head, how far apart (radians round the head either side of its facing), how
     * high up the head (radians above its middle), their colour, whether they shine as a light does or are dark
     * eyes with a glint, and whether they are narrowed, their inner ends leaning down: a fiercer look.
     */
    public record Eyes(double size, double spread, double lift, Color color, boolean glowing, boolean narrowed) {

        public static Eyes glowing(double size, double spread, double lift, Color color) {
            return new Eyes(size, spread, lift, color, true, false);
        }

        public static Eyes dark(double size, double spread, double lift, Color color) {
            return new Eyes(size, spread, lift, color, false, false);
        }

        /** These eyes, narrowed or wide open. Only a {@link Being.Style#SMOOTH} being narrows them. */
        public Eyes narrowed(boolean fierce) {
            return new Eyes(this.size, this.spread, this.lift, this.color, this.glowing, fierce);
        }
    }
}
