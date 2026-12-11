package td.ui.enemy;

/**
 * How what a body is drawn by is told in one number: a digit for each, the first the highest, every one with a range of
 * its own. A digit past its range would be another body's number, so it throws.
 */
final class PoseNumber {

    private final int[] ranges;

    /** One whose digits go from 0 up to each of {@code ranges}, less one. */
    PoseNumber(int... ranges) {
        this.ranges = ranges.clone();
    }

    int of(int... digits) {
        int number = 0;
        for (int place = 0; place < this.ranges.length; place++) {
            if (digits[place] < 0 || digits[place] >= this.ranges[place]) {
                throw new IllegalArgumentException("Digit " + place + " of a pose is " + digits[place] + " of " + this.ranges[place]);
            }
            number = number * this.ranges[place] + digits[place];
        }
        return number;
    }

    /** The digit of {@code number} at {@code place}, the highest being 0. */
    int digit(int number, int place) {
        int below = number;
        for (int i = this.ranges.length - 1; i > place; i--) {
            below /= this.ranges[i];
        }
        return below % this.ranges[place];
    }
}
