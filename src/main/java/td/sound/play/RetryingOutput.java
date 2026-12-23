package td.sound.play;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.SoundOutput;
import td.util.ThreadConfined;
import td.util.Threads;

import java.io.IOException;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * The machine's audio line while there is one, and silence at the same pace while there is none. A line that fails, hangs
 * or got no block while the machine slept is given up, and another is tried for, over and over. A new default device is followed
 * only if the system moves the stream itself or the old line stops.
 * <p>
 * All of it is the sound thread's but for {@link #watch}, {@link #told} and {@link #lookedAt}, which belong to a thread of its own:
 * only from there can it be told that a call to the audio driver hangs. One thing crosses between them, {@link #current}, written by the
 * sound thread and read by the watch: what is asked of the driver, together with since when. The watch answers by closing the
 * line, and asks nothing else of the driver: that close may hold it for good, so it tells of the hang first.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
public final class RetryingOutput implements SoundOutput {

    private static final Logger LOG = LoggerFactory.getLogger(RetryingOutput.class);

    private static final int BYTES_A_FRAME = 2 * Short.BYTES;
    private static final long RETRY_SECONDS = 5;
    /**
     * A line that still plays and whose newest block began so long ago: the machine slept, every thread was held up, or the
     * driver answered at last after a hang. It may be another's by now, so another is tried for at once.
     */
    private static final long SLEPT_NANOS = TimeUnit.SECONDS.toNanos(2);
    private static final long HUNG_NANOS = TimeUnit.MILLISECONDS.toNanos(500);
    private static final long WATCH_MILLIS = 500;
    /**
     * So long between two looks of the watch: the machine slept or the whole program was held up, and what waits then does not
     * wait for the driver. Little more than its pace, since a shorter standstill is taken for a hang and costs a line, while a
     * look left out costs nothing but the time to the next.
     */
    private static final long STOOD_STILL_NANOS = TimeUnit.MILLISECONDS.toNanos(750);

    private final Opener opener;
    private final SoundOutput silence;
    private final LongSupplier clock;
    private final Consumer<Runnable> watching;

    /** While there is no line and none is tried for. */
    private final Current silent;

    private volatile Current current;

    private boolean watchBegun;
    private long tryAt;
    private Said said = Said.NOTHING;
    private long frames;
    private long framesBeforeLine;

    /** The watch's own: what the log was told of last, each hang once. */
    private Current told;
    /** The watch's own, from when it begins: when it last looked. */
    private long lookedAt;

    /** Opens a line. */
    @FunctionalInterface
    interface Opener {
        SoundOutput open() throws IOException;
    }

    /** What the log said last of the line: only a change is told, never each try. */
    private enum Said {
        NOTHING, LINE, SILENCE
    }

    /** What the sound thread may be waiting for in the audio driver. */
    private enum Doing {
        SILENT, OPENING, PLAYING, CLOSING
    }

    /** What is done now, with what, and since when: a new one for each line and each try, never for a block. */
    private static final class Current {

        private final Doing doing;
        /** The line while it plays, else the silence. */
        private final SoundOutput output;
        /** When that began; while a line plays, when its newest block did. The sound thread writes it. */
        private volatile long since;

        private Current(Doing doing, SoundOutput output, long since) {
            this.doing = doing;
            this.output = output;
            this.since = since;
        }
    }

    /**
     * @param silence  takes the blocks while there is no line
     * @param clock    the time in nanoseconds
     * @param watching gets the {@link #watch} as the first line is tried for, to run it over and over on a thread that has
     *                 nothing else to do: a driver that hangs may hold it for good
     */
    RetryingOutput(Opener opener, SoundOutput silence, LongSupplier clock, Consumer<Runnable> watching) {
        this.opener = opener;
        this.silence = silence;
        this.clock = clock;
        this.watching = watching;
        this.tryAt = clock.getAsLong();
        this.silent = new Current(Doing.SILENT, silence, this.tryAt);
        this.current = this.silent;
        this.told = this.silent;
    }

    /** On this machine's line; nothing is opened, and no thread begins, before the first block. */
    public static RetryingOutput onThisMachine() {
        // Not at the lowest priority: it has to run while the sound thread is stuck.
        return new RetryingOutput(LineOutput::open, new NullOutput(), System::nanoTime,
                watch -> new SoundWorker(Threads.SOUND_WATCH, Thread.NORM_PRIORITY)
                        .scheduleWithFixedDelay(watch, WATCH_MILLIS, WATCH_MILLIS, TimeUnit.MILLISECONDS));
    }

    /** {@code false} only where the silence takes no more. */
    @Override
    public boolean write(byte[] block) {
        long now = this.clock.getAsLong();
        if (this.hasLine() && this.sleptBefore(now)) {
            this.giveUp("nothing was played for a while");
            this.tryAt = now;
        }
        if (!this.hasLine() && now - this.tryAt >= 0) {
            this.tryForLine();
        }
        boolean taken = this.hasLine() && this.lineTakes(block) || this.silence.write(block);
        this.frames += block.length / BYTES_A_FRAME;
        return taken;
    }

    /** Notes that the line's next block begins at {@code now}, and says whether the one before began too long ago. */
    private boolean sleptBefore(long now) {
        Current line = this.current;
        boolean slept = now - line.since > SLEPT_NANOS;
        line.since = now;
        return slept;
    }

    /** Whether the line took {@code block}; one that did not is given up. */
    private boolean lineTakes(byte[] block) {
        // Only now has it taken a block and said where it is: one that fails at its first is told of as silence, once.
        if (this.frames > this.framesBeforeLine) {
            this.tellOfLine();
        }
        try {
            if (this.current.output.write(block)) {
                return true;
            }
            this.fail("it takes no more sound");
        } catch (RuntimeException e) {
            this.fail("it failed with " + e);
        }
        return false;
    }

    private void beginWatch() {
        if (!this.watchBegun) {
            this.watchBegun = true;
            this.lookedAt = this.clock.getAsLong();
            this.watching.accept(this::watch);
        }
    }

    private void tryForLine() {
        this.beginWatch();
        this.current = new Current(Doing.OPENING, this.silence, this.clock.getAsLong());
        try {
            SoundOutput line = this.opener.open();
            this.framesBeforeLine = this.frames;
            this.current = new Current(Doing.PLAYING, line, this.clock.getAsLong());
        } catch (IOException | RuntimeException e) {
            this.current = this.silent;
            this.tryLater();
            this.tellOfSilence("The audio line does not open: " + e);
        }
    }

    private void tryLater() {
        this.tryAt = this.clock.getAsLong() + TimeUnit.SECONDS.toNanos(RETRY_SECONDS);
    }

    private void fail(String why) {
        this.giveUp(why);
        this.tryLater();
    }

    private void giveUp(String why) {
        if (this.hasLine()) {
            this.closeLine(this.tellOfSilence("The audio line is given up: " + why));
        }
    }

    private void closeLine(boolean tellsOfFailure) {
        SoundOutput line = this.current.output;
        this.current = new Current(Doing.CLOSING, this.silence, this.clock.getAsLong());
        close(line, tellsOfFailure);
        this.current = this.silent;
    }

    /**
     * Any thread. What a line throws as it is closed changes nothing: it is given up all the same.
     *
     * @param tellsOfFailure {@code false} where the log was told of this silence already: lines that open and fail at once say
     *                       it once, not at each try
     */
    private static void close(SoundOutput line, boolean tellsOfFailure) {
        try {
            line.close();
        } catch (RuntimeException e) {
            if (tellsOfFailure) {
                LOG.warn("The audio line failed as it was closed", e);
            }
        }
    }

    private void tellOfLine() {
        if (this.said != Said.LINE) {
            LOG.info("The audio line is open");
            this.said = Said.LINE;
        }
    }

    /** Whether that was news. */
    private boolean tellOfSilence(String why) {
        boolean news = this.said != Said.SILENCE;
        if (news) {
            LOG.warn("{}. Nothing is heard until a line opens; one is tried for every {} s", why, RETRY_SECONDS);
            this.said = Said.SILENCE;
        }
        return news;
    }

    private boolean hasLine() {
        return this.current.doing == Doing.PLAYING;
    }

    /**
     * Tells of a call to the audio driver that hangs, and closes the line if one plays. Not the sound thread's. After a
     * standstill of the whole program it judges nothing: every call looks hung then, and the next block tells by itself
     * whether the line is to be opened anew.
     */
    void watch() {
        Current watched = this.current;
        long now = this.clock.getAsLong();
        boolean stoodStill = now - this.lookedAt > STOOD_STILL_NANOS;
        this.lookedAt = now;
        if (stoodStill) {
            return;
        }
        long waited = now - watched.since;
        if (watched.doing != Doing.SILENT && watched != this.told && waited > HUNG_NANOS) {
            this.told = watched;
            // First of all: the close may wait for the very call that hangs.
            LOG.warn("The audio driver hangs, or the machine slept: no answer for {} ms while {}. The game goes on, unheard until it answers",
                    TimeUnit.NANOSECONDS.toMillis(waited), watched.doing);
            if (watched.doing == Doing.PLAYING) {
                close(watched.output, true);
            }
        }
    }

    /** Empty also where the line cannot say, which gives it up. */
    @Override
    public OptionalLong framesPlayed() {
        try {
            OptionalLong ofLine = this.current.output.framesPlayed();
            return ofLine.isPresent() ? OptionalLong.of(this.framesBeforeLine + ofLine.getAsLong()) : ofLine;
        } catch (RuntimeException e) {
            this.fail("it does not say where it is: " + e);
            return OptionalLong.empty();
        }
    }

    @Override
    public void close() {
        if (this.hasLine()) {
            this.closeLine(true);
        }
        this.current = this.silent;
        this.silence.close();
    }
}
