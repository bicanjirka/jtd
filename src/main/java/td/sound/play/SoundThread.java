package td.sound.play;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.Sample;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundLevels;
import td.sound.mix.SoundLog;
import td.sound.mix.SoundOutput;
import td.sound.mix.SoundRequest;
import td.sound.scene.SoundScene;
import td.util.ThreadConfined;
import td.util.Threads;

import java.util.Arrays;
import java.util.OptionalLong;
import java.util.Queue;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Has the desk make block after block and hands them to the output, on a thread of its own and at the output's pace. It
 * reads the newest scene and levels for each block and shares nothing else. When anything fails there, sound is over for
 * the run and the game goes on.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
public final class SoundThread {

    private static final Logger LOG = LoggerFactory.getLogger(SoundThread.class);

    private static final int FADE_BLOCKS = 2;
    private static final int FADE_BYTES = FADE_BLOCKS * SoundDesk.BLOCK_BYTES;
    private static final long STOP_MILLIS = 200;
    /** The line plays in steps of about a block, so less than this is no gap. */
    private static final long GAP_NANOS = TimeUnit.MILLISECONDS.toNanos(20);
    /** By how much the line's clock may run slow against ours, for each block. */
    private static final long DRIFT_NANOS = TimeUnit.MICROSECONDS.toNanos(10);

    private final SoundDesk desk;
    private final SoundLog log;
    private final SoundOutput output;
    private final Supplier<SoundScene> scenes;
    private final Supplier<SoundLevels> levels;
    private final Queue<SoundRequest> requests;
    private final Thread thread = new Thread(this::run, Threads.SOUND);
    private volatile boolean stopping;

    private final byte[] block = new byte[SoundDesk.BLOCK_BYTES];
    /** Whether the last block went to a line that says where it is. */
    private boolean heard;
    /** How far that line is behind the clock at the least, from a moment of its own on. */
    private long behind;

    /**
     * @param output   where the blocks go; closed as the thread ends
     * @param scenes   the newest scene; asked for each block
     * @param levels   how loud the player has it now; asked for each block
     * @param requests what is asked for beside the scene; emptied for each block
     */
    public SoundThread(SoundDesk desk, SoundLog log, SoundOutput output, Supplier<SoundScene> scenes, Supplier<SoundLevels> levels,
            Queue<SoundRequest> requests) {
        this.desk = desk;
        this.log = log;
        this.output = output;
        this.scenes = scenes;
        this.levels = levels;
        this.requests = requests;
        this.thread.setDaemon(true);
        this.thread.setPriority(Thread.MAX_PRIORITY);
        this.thread.setUncaughtExceptionHandler((_, failure) -> this.fail(failure));
    }

    /** Once. */
    public void start() {
        this.thread.start();
    }

    /**
     * Fades the sound out and closes the output. It waits for that, but not for long: an audio driver that hangs must not
     * hold up the program's exit, and nothing reads this thread's state any more.
     */
    public void stop() {
        this.stopping = true;
        try {
            this.thread.join(STOP_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.warn("Interrupted while waiting for the sound thread to stop");
        }
    }

    private void run() {
        boolean taken = true;
        while (taken && !this.stopping) {
            this.makeBlock();
            taken = this.write();
        }
        if (taken) {
            this.fadeOut();
        } else {
            LOG.error("The output takes no more blocks, so sound is over for this run");
        }
        this.logLateBlocks();
        this.output.close();
    }

    /** The thread's last act after anything thrown, an {@code Error} too. The log first, since the close may hang. */
    private void fail(Throwable failure) {
        LOG.error("The sound thread failed, so sound is over for this run", failure);
        this.logLateBlocks();
        this.output.close();
    }

    private void logLateBlocks() {
        if (this.log.lateBlocks() > 0) {
            LOG.info("Blocks of sound that came too late in this run, each a gap one could hear: {}", this.log.lateBlocks());
        }
    }

    private void makeBlock() {
        for (SoundRequest request = this.requests.poll(); request != null; request = this.requests.poll()) {
            this.desk.take(request);
        }
        this.desk.next(this.scenes.get(), this.levels.get(), this.block);
    }

    /** Whether the output took the block. */
    private boolean write() {
        boolean taken = this.output.write(this.block);
        this.noteGap();
        return taken;
    }

    /**
     * Tells of a block that came too late. The line stands still then, so it is further behind the clock than before; that
     * it has run dry it does not say reliably. The clock is read on both sides of the position, so that a moment in which
     * this thread does not run, between the two, is taken for no gap.
     */
    private void noteGap() {
        long before = System.nanoTime();
        OptionalLong played = this.output.framesPlayed();
        long after = System.nanoTime();
        if (played.isEmpty()) {
            this.heard = false;
            return;
        }
        long playedNanos = TimeUnit.SECONDS.toNanos(played.getAsLong()) / Sample.FRAMES_PER_SECOND;
        boolean late = this.heard && before - playedNanos > this.behind + GAP_NANOS;
        if (late) {
            this.tellLate();
        }
        this.behind = this.heard && !late ? Math.min(this.behind + DRIFT_NANOS, after - playedNanos) : after - playedNanos;
        this.heard = true;
    }

    /** Only the first is logged as it comes: a line for each would hold up the thread that is late already. */
    private void tellLate() {
        if (this.log.lateBlocks() == 0) {
            LOG.warn("A block of sound came too late, a gap one could hear; how many did is logged as the sound ends");
        }
        this.log.tellLate();
    }

    /** Lowers the last blocks to nothing, and has them played out before the output is closed. */
    private void fadeOut() {
        for (int done = 0; done < FADE_BYTES; done += SoundDesk.BLOCK_BYTES) {
            this.makeBlock();
            for (int at = 0; at < this.block.length; at += Short.BYTES) {
                int sample = this.block[at + 1] << Byte.SIZE | Byte.toUnsignedInt(this.block[at]);
                int lowered = sample * (FADE_BYTES - done - at) / FADE_BYTES;
                this.block[at] = (byte) lowered;
                this.block[at + 1] = (byte) (lowered >> Byte.SIZE);
            }
            this.write();
        }
        Arrays.fill(this.block, (byte) 0);
        for (int i = 0; i < LineOutput.BUFFER_BLOCKS; i++) {
            this.write();
        }
    }
}
