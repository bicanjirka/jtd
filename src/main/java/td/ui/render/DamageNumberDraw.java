package td.ui.render;

/**
 * A damage number over the board: {@code value} in whole points, centred on {@code x, y}.
 *
 * @param heightCells a regular number's digit height, as a share of a cell
 * @param leastPixels the least a regular number's digits are tall on screen
 * @param alpha       how strongly it shows, as it fades or as its enemy hides
 */
public record DamageNumberDraw(int value, NumberTint tint, NumberSize size, float x, float y, float heightCells,
                               float leastPixels, float alpha) implements BoardDraw {

    /** A digit's advance, as a share of its height: every digit takes the same room, so a counter stands still. */
    public static final float ADVANCE = 0.64f;

    /** How many digits {@code value} is written with. */
    public static int digits(int value) {
        int digits = 1;
        for (int rest = Math.abs(value) / 10; rest > 0; rest /= 10) {
            digits++;
        }
        return digits;
    }

    /** How wide {@code value} is written with digits {@code height} tall. */
    public static float width(int value, float height) {
        return digits(value) * ADVANCE * height;
    }
}
