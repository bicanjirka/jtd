package td.wave;

import java.util.OptionalInt;

/** The wave out: its start and the {@link WaveClock} it moves. */
public final class WaveAnnouncer {

    // Moved on the game loop, read wherever a tower is inspected or a refund worked out.
    private volatile WaveClock clock = WaveClock.first();

    /** Where the game is in its waves now, read as one. */
    public WaveClock clock() {
        return this.clock;
    }

    /** How many waves have started. */
    public long started() {
        return this.clock.started();
    }

    /** Whether no wave is out: before the first, and from a wave's clear until the next starts. */
    public boolean betweenWaves() {
        return !this.clock.out();
    }

    /** How many ticks {@code gameTime} is into the last wave started; what a beat on the wave's clock counts. */
    public int tickOfWave(int gameTime) {
        return this.clock.tickOfWave(gameTime);
    }

    /**
     * Ticks from the end of the last wave to {@code gameTime} while no wave is out; empty while one is. Before the first
     * wave, and after a level starts over, the count runs from tick 0.
     */
    public OptionalInt ticksSinceWaveEnded(int gameTime) {
        WaveClock now = this.clock;
        return now.out() ? OptionalInt.empty() : OptionalInt.of(Math.max(0, gameTime - now.endTick()));
    }

    /** The wave out was played to its end on tick {@code gameTime}, which leaves {@code roundsPast} rounds past. */
    public void cleared(int gameTime, int roundsPast) {
        this.clock = this.clock.clear(gameTime, roundsPast);
    }

    /** The board was cleared of the wave out, if there was one, on tick {@code gameTime}. */
    public void ended(int gameTime) {
        this.clock = this.clock.end(gameTime);
    }

    /** A level starts over. */
    public void reset() {
        this.clock = this.clock.startOver();
    }

    /** A wave starts on tick {@code gameTime}. */
    public void announce(int gameTime) {
        this.clock = this.clock.start(gameTime);
    }
}
