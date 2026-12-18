package td.balance;

import java.util.OptionalInt;
import java.util.function.IntPredicate;

/**
 * A boss's credit boundary (the feature request's "Rules of every boss"): the least purse with which a defence still
 * kills it, searched from a purse given ({@link TurningPoint}), what a level's author reads to know what the level must
 * pay out before the boss. A defence is taken to win with every purse above one it wins with.
 */
final class CreditBoundary {

    /** How many times the purse searched from a search goes up to before it says there is none. */
    private static final int MOST_TIMES = 4;

    private CreditBoundary() {
    }

    /** The least purse {@code wins}, searched from {@code from}; none if it loses even with that many times as much. */
    static OptionalInt of(IntPredicate wins, int from) {
        return TurningPoint.of(credits -> !wins.test(credits), from, 1, from * MOST_TIMES).firstFailed();
    }
}
