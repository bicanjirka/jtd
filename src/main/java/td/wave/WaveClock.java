package td.wave;

/**
 * Where the game is in its waves: how many have started, whether one is out, and the ticks the last one started and
 * ended on.
 *
 * @param started   how many waves have started
 * @param out       whether a wave is out: from its start until its clear, or until the board is cleared of it
 * @param startTick the tick the last wave started on
 * @param endTick   the tick the last wave out ended on; {@code 0} before any ended
 * @param cleared   how many rounds were past once that wave was played to its end; {@code 0} where the board was only
 *                  cleared of it, so that whoever tells of a round's end tells it of a round that was played
 */
public record WaveClock(long started, boolean out, int startTick, int endTick, int cleared) {

    private static final WaveClock FIRST = new WaveClock(0, false, 0, 0, 0);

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
        return new WaveClock(this.started + 1, true, gameTime, this.endTick, this.cleared);
    }

    /** The wave out was played to its end on tick {@code gameTime}, which leaves {@code roundsPast} rounds past. */
    WaveClock clear(int gameTime, int roundsPast) {
        return new WaveClock(this.started, false, this.startTick, gameTime, roundsPast);
    }

    /** The board was cleared of the wave out on tick {@code gameTime}; with none out, nothing changes. */
    WaveClock end(int gameTime) {
        return this.out ? new WaveClock(this.started, false, this.startTick, gameTime, 0) : this;
    }

    /** A level starts over: no wave out and the clock from zero; the count goes on, so no old stamp matches. */
    WaveClock startOver() {
        return new WaveClock(this.started, false, 0, 0, 0);
    }
}
