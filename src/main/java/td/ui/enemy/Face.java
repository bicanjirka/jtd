package td.ui.enemy;

import java.awt.Color;
import java.util.Optional;

/**
 * What a head shows on the side it faces: a dark patch (a hood's opening, a visor) of {@code patchSize} of the head, if
 * it has one, and a pair of eyes.
 */
record Face(Optional<Color> patch, double patchSize, Eyes eyes) {

    /** Eyes in the dark of a hood or a visor. */
    static Face hooded(Color patch, double patchSize, Eyes eyes) {
        return new Face(Optional.of(patch), patchSize, eyes);
    }

    /** Eyes on the head itself. */
    static Face bare(Eyes eyes) {
        return new Face(Optional.empty(), 0, eyes);
    }

    /**
     * A pair of eyes: how big against the head, how far apart (radians round the head either side of its facing), how
     * high up the head (radians above its middle), their colour, and whether they shine as a light does or are dark
     * eyes with a glint.
     */
    record Eyes(double size, double spread, double lift, Color color, boolean glowing) {

        static Eyes glowing(double size, double spread, double lift, Color color) {
            return new Eyes(size, spread, lift, color, true);
        }

        static Eyes dark(double size, double spread, double lift, Color color) {
            return new Eyes(size, spread, lift, color, false);
        }
    }
}
