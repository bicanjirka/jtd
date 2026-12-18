package td.ui.render;

/**
 * A damage number over the board: {@code value} in whole points, or the word {@link #LETHAL} for a lethal hit that
 * killed, centred on {@code x, y}.
 *
 * @param heightCells a regular number's digit height, as a share of a cell
 * @param leastPixels the least a regular number's digits are tall on screen
 * @param alpha       how strongly it shows, as it fades or as its enemy hides
 */
public record DamageNumberDraw(int value, boolean lethal, NumberTint tint, NumberSize size, float x, float y,
                               float heightCells, float leastPixels, float alpha) implements BoardDraw {

    /** A digit's advance, as a share of its height: every digit takes the same room, so a counter stands still. */
    public static final float ADVANCE = 0.64f;
    /** What a lethal hit that killed shows in place of a number. */
    public static final String LETHAL = "LETHAL";

    /** How many digits {@code value} is written with. */
    public static int digits(int value) {
        int digits = 1;
        for (int rest = Math.abs(value) / 10; rest > 0; rest /= 10) {
            digits++;
        }
        return digits;
    }

    /** How many characters it is written with: {@code value}'s digits, or the word's letters. */
    public static int characters(int value, boolean lethal) {
        return lethal ? LETHAL.length() : digits(value);
    }

    /** How wide it is written with characters {@code height} tall. */
    public static float width(int value, boolean lethal, float height) {
        return characters(value, lethal) * ADVANCE * height;
    }
}
