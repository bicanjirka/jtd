package td.ui.paint;

/** Numbers that look random and are always the same: what is scattered stays where it fell from frame to frame. */
public final class Noise {

    private Noise() {
    }

    /** A number from 0 to 1 that only {@code k} decides. */
    public static double of(int k) {
        double value = Math.sin(k * 12.9898 + 4.1) * 43758.5453;
        return value - Math.floor(value);
    }

    /** A number from 0 to 1 that only {@code seed} and {@code index} decide. */
    public static double of(int seed, int index) {
        double value = Math.sin(seed * 12.9898 + index * 78.233) * 43758.5453;
        return value - Math.floor(value);
    }
}
