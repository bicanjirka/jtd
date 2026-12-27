package td.ui.number;

/** Where a new number starts so it starts on no other and its digits don't read as one number with its neighbour's. */
final class NumberSlots {

    private static final float STEP = 0.55f;
    private static final int[] OFFSETS = {0, 1, -1, 2, -2};

    private NumberSlots() {
    }

    /**
     * Where a number {@code width} by {@code height} wanted at {@code x, y} goes so it starts on no other: {@code x}
     * moved aside, the same way every time.
     *
     * @param apart      the clear space it wants on each side
     * @param taken      {@code x, y, width, height} of each number already rising, centred, four floats each
     * @param takenCount how many numbers {@code taken} holds
     */
    static float clearOf(float x, float y, float width, float height, float apart, float[] taken, int takenCount) {
        float tried = x;
        for (int offset : OFFSETS) {
            tried = x + offset * (width + apart) * STEP;
            if (isClear(tried, y, width, height, apart, taken, takenCount)) {
                return tried;
            }
        }
        return tried;
    }

    /** Whether a number there would lie on none of {@code taken}, nor nearer than {@code apart} beside one. */
    static boolean isClear(float x, float y, float width, float height, float apart, float[] taken, int takenCount) {
        for (int i = 0; i < takenCount; i++) {
            int at = i * 4;
            if (Math.abs(x - taken[at]) * 2 < width + 2 * apart + taken[at + 2] && Math.abs(y - taken[at + 1]) * 2 < height + taken[at + 3]) {
                return false;
            }
        }
        return true;
    }
}
