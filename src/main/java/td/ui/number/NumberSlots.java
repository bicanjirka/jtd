package td.ui.number;

/** Where a new number starts so it starts on no other: two never begin on the same spot. */
final class NumberSlots {

    private static final float STEP = 0.55f;
    private static final int[] OFFSETS = {0, 1, -1, 2, -2};

    private NumberSlots() {
    }

    /**
     * Where a number {@code width} by {@code height} wanted at {@code x, y} goes so it starts on no other: {@code x}
     * moved aside, the same way every time.
     *
     * @param taken      {@code x, y, width, height} of each number already rising, centred, four floats each
     * @param takenCount how many numbers {@code taken} holds
     */
    static float clearOf(float x, float y, float width, float height, float[] taken, int takenCount) {
        float tried = x;
        for (int offset : OFFSETS) {
            tried = x + offset * width * STEP;
            if (isClear(tried, y, width, height, taken, takenCount)) {
                return tried;
            }
        }
        return tried;
    }

    private static boolean isClear(float x, float y, float width, float height, float[] taken, int takenCount) {
        for (int i = 0; i < takenCount; i++) {
            int at = i * 4;
            if (Math.abs(x - taken[at]) * 2 < width + taken[at + 2] && Math.abs(y - taken[at + 1]) * 2 < height + taken[at + 3]) {
                return false;
            }
        }
        return true;
    }
}
