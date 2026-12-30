package td;

import td.enemy.PhaseTurn;

import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * How long what the loop waits for takes to show, which only the presentation knows (ADR 0045, 0052, 0064).
 *
 * @param standstillSeconds how long the game stands still for a boss's turn, on the wall clock
 * @param endingTicks       how many ticks from this one the last death of a won level takes to read
 * @param atRest            whether a frame shows a won board at rest, with nothing left to tell of the win
 * @param slow              what is told on the ticks, too fast to see in a fast game
 */
record ShowLengths<F>(ToDoubleFunction<PhaseTurn.Occasion> standstillSeconds, IntUnaryOperator endingTicks,
        Predicate<F> atRest, SlowMoments<F> slow) {

    /**
     * What a fast game slows to normal speed for.
     *
     * @param ofBosses whether a boss shows such a moment at a tick
     * @param ofPlace  whether a frame shows the place turning over between two acts
     */
    record SlowMoments<F>(IntPredicate ofBosses, Predicate<F> ofPlace) {
    }
}
