package td.sound.play;

import td.sound.mix.Sample;
import td.sound.mix.SoundOutput;
import td.util.ThreadConfined;

import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;

/**
 * Takes the blocks where nobody can hear them, in the time they would last: whoever makes them has no other pace.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
public final class NullOutput implements SoundOutput {

    private static final int BYTES_A_FRAME = 2 * Short.BYTES;

    /** When the last block was over, or was to be. */
    private long overAt = System.nanoTime();

    /** {@code false} only where the thread is asked to end: it could keep no pace any more. */
    @Override
    public boolean write(byte[] block) {
        long now = System.nanoTime();
        long lasts = TimeUnit.SECONDS.toNanos(block.length / BYTES_A_FRAME) / Sample.FRAMES_PER_SECOND;
        this.overAt += lasts;
        if (now - this.overAt > 0) {
            // It was away for longer than a block, and does not hurry to make up for it.
            this.overAt = now + lasts;
        }
        try {
            TimeUnit.NANOSECONDS.sleep(this.overAt - now);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public OptionalLong framesPlayed() {
        return OptionalLong.empty();
    }

    @Override
    public void close() {
        // It holds nothing.
    }
}
