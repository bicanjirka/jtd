package td.balance;

import td.enemy.BossPower;

import java.util.OptionalInt;
import java.util.function.IntPredicate;

/**
 * The most boss power at which a defence still wins, searched from the standard ({@link TurningPoint}). A defence that
 * wins even at the most power a script may write has that as its limit, and one that loses even at the least has none.
 */
final class PowerLimit {

    private static final String NONE = "none";

    private PowerLimit() {
    }

    static OptionalInt of(IntPredicate wins) {
        return TurningPoint.of(wins, BossPower.standard().percent(), BossPower.LEAST, BossPower.MOST).lastHeld();
    }

    /** {@code limit} as a sheet says it. */
    static String shown(OptionalInt limit) {
        return limit.stream().mapToObj(String::valueOf).findFirst().orElse(NONE);
    }
}
