package td.ui.tower;

/** Where the light of everything flat that flies comes from: the upper left of the screen, whatever the level. */
final class FlatLight {

    private static final double X = -0.6;
    private static final double Y = -0.8;

    private FlatLight() {
    }

    /** How far the direction {@code x, y} on screen, one unit long, leads toward the light: -1 to 1. */
    static double toward(double x, double y) {
        return X * x + Y * y;
    }
}
