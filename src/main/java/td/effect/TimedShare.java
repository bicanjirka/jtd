package td.effect;

/**
 * A share on its own clock: the time it has left, and whether it has anything left to give. {@link SourceShares}
 * runs them down.
 *
 * @param <S> the share's own type, so a copy keeps it
 */
interface TimedShare<S extends TimedShare<S>> {

    /** The ticks it has left; {@link Effect#LASTING_TICKS} for one that lasts until something ends it. */
    int remainingTicks();

    S withRemainingTicks(int ticks);

    /** Whether it has nothing left to give. */
    boolean isGone();
}
