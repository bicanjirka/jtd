package td.balance;

import td.enemy.BossPower;

import java.util.OptionalInt;
import java.util.function.IntPredicate;

/**
 * The most boss power at which a defence still wins: doubled or halved from the standard until the verdict changes, then
 * halved apart to within a twentieth of itself, as fine as a verdict on a dozen seeds can tell. A defence that wins even
 * at the most power a script may write has that as its limit, and one that loses even at the least has none. A defence
 * is taken to win at every power below one it wins at.
 */
final class PowerLimit {

    private static final String NONE = "none";

    private PowerLimit() {
    }

    static OptionalInt of(IntPredicate wins) {
        int low = BossPower.standard().percent();
        int high = low;
        if (wins.test(low)) {
            while (wins.test(high)) {
                if (high == BossPower.MOST) {
                    return OptionalInt.of(high);
                }
                low = high;
                high = Math.min(BossPower.MOST, high * 2);
            }
        } else {
            while (!wins.test(low)) {
                if (low == BossPower.LEAST) {
                    return OptionalInt.empty();
                }
                high = low;
                low = Math.max(BossPower.LEAST, low / 2);
            }
        }
        while (high - low > Math.max(1, low / 20)) {
            int middle = Math.clamp(Math.round((float) Math.sqrt((double) low * high)), low + 1, high - 1);
            if (wins.test(middle)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return OptionalInt.of(low);
    }

    /** {@code limit} as a sheet says it. */
    static String shown(OptionalInt limit) {
        return limit.stream().mapToObj(String::valueOf).findFirst().orElse(NONE);
    }
}
