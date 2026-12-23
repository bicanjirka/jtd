package td.wave;

/**
 * Where the game is in its waves: how many have started, whether one is out, and the ticks the last one started and
 * ended on.
 *
 * @param started   how many waves have started
 * @param out       whether a wave is out: from its start until its clear, or until the board is cleared of it
 * @param startTick the tick the last wave started on
 * @param endTick   the tick the last wave out ended on; {@code 0} before any ended
 */
public record WaveClock(long started, boolean out, int startTick, int endTick) {

    private static final WaveClock FIRST = new WaveClock(0, false, 0, 0);

    /** Before any wave. */
    static WaveClock first() {
        return FIRST;
    }

    /** How many ticks {@code gameTime} is into the last wave started; what a beat on the wave's clock counts. */
    public int tickOfWave(int gameTime) {
        return gameTime - this.startTick;
    }

    /** A wave starts on tick {@code gameTime}. */
    WaveClock start(int gameTime) {
        return new WaveClock(this.started + 1, true, gameTime, this.endTick);
    }

    /** The wave out is over on tick {@code gameTime}; with none out, nothing changes. */
    WaveClock end(int gameTime) {
        return this.out ? new WaveClock(this.started, false, this.startTick, gameTime) : this;
    }

    /** A level starts over: no wave out and the clock from zero; the count goes on, so no old stamp matches. */
    WaveClock startOver() {
        return new WaveClock(this.started, false, 0, 0);
    }
}
