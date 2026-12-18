package td.balance;

import java.util.OptionalInt;
import java.util.function.IntPredicate;

/**
 * Where a verdict that holds up to some number and fails past it turns, within a range: doubled or halved from a start
 * until the verdict changes, then halved apart to within a twentieth of itself, as fine as a verdict on a dozen seeds can
 * tell. The verdict is taken to hold at every number below one it holds at.
 *
 * @param lastHeld    the most it was seen to hold at; none if it fails even at the range's least
 * @param firstFailed the least it was seen to fail at; none if it holds even at the range's most
 */
record TurningPoint(OptionalInt lastHeld, OptionalInt firstFailed) {

    static TurningPoint of(IntPredicate holds, int start, int least, int most) {
        int low = start;
        int high = start;
        if (holds.test(low)) {
            while (holds.test(high)) {
                if (high == most) {
                    return new TurningPoint(OptionalInt.of(high), OptionalInt.empty());
                }
                low = high;
                high = Math.min(most, high * 2);
            }
        } else {
            while (!holds.test(low)) {
                if (low == least) {
                    return new TurningPoint(OptionalInt.empty(), OptionalInt.of(low));
                }
                high = low;
                low = Math.max(least, low / 2);
            }
        }
        while (high - low > Math.max(1, low / 20)) {
            int middle = Math.clamp(Math.round((float) Math.sqrt((double) low * high)), low + 1, high - 1);
            if (holds.test(middle)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return new TurningPoint(OptionalInt.of(low), OptionalInt.of(high));
    }
}
