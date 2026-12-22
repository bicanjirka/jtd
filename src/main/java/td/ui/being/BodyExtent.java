package td.ui.being;

/**
 * How far an enemy's art reaches, in shares of its body's scale, whichever way it faces: round the middle of its art
 * ({@code reach}), up the screen and down it from the point it stands on; how far below that point its ground is;
 * how far above it the middle of its art is, where what wraps it (ice, an egg, a shock) is centred; and how far above it
 * the row of its signs stands ({@code signs}).
 */
public record BodyExtent(float reach, float above, float beneath, float feet, float centre, float signs) {

    static BodyExtent of(double reach, double above, double beneath, double feet, double centre, double signs) {
        return new BodyExtent((float) reach, (float) above, (float) beneath, (float) feet, (float) centre, (float) signs);
    }
}
