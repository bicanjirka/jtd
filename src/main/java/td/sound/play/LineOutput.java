package td.sound.play;

import td.sound.mix.Sample;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundOutput;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import java.io.IOException;
import java.util.OptionalLong;

/** The machine's audio line. It takes a block as soon as it has room for it, which is the pace of whoever writes. */
final class LineOutput implements SoundOutput {

    /**
     * How much the line holds, and so how far what is heard lags behind what is mixed. It takes what it plays in steps of
     * about a block, so about half of this is left for a block that comes late.
     */
    static final int BUFFER_BLOCKS = 4;

    private static final AudioFormat FORMAT = new AudioFormat(Sample.FRAMES_PER_SECOND, Short.SIZE, 2, true, false);

    private final SourceDataLine line;
    /** The silence it was filled with before the first block. */
    private final int silentFrames;

    private LineOutput(SourceDataLine line, int silentFrames) {
        this.line = line;
        this.silentFrames = silentFrames;
    }

    /**
     * Opens the line the system plays on now, which takes a while.
     *
     * @throws IOException where there is none, or it takes no sound of this kind
     */
    static LineOutput open() throws IOException {
        try {
            return started(AudioSystem.getSourceDataLine(FORMAT));
        } catch (LineUnavailableException | IllegalArgumentException e) {
            // The second is what a machine without any audio device answers.
            throw new IOException("No audio line: " + e.getMessage(), e);
        }
    }

    private static LineOutput started(SourceDataLine line) throws LineUnavailableException {
        try {
            line.open(FORMAT, BUFFER_BLOCKS * SoundDesk.BLOCK_BYTES);
            // Started empty, it would lag by several times its buffer for good.
            byte[] silence = new byte[line.available()];
            int silentBytes = line.write(silence, 0, silence.length);
            line.start();
            return new LineOutput(line, silentBytes / FORMAT.getFrameSize());
        } catch (LineUnavailableException | RuntimeException e) {
            line.close();
            throw e;
        }
    }

    @Override
    public boolean write(byte[] block) {
        return this.line.write(block, 0, block.length) == block.length;
    }

    /** Empty while the silence before the first block still plays: until then the line does not run evenly. */
    @Override
    public OptionalLong framesPlayed() {
        long played = this.line.getLongFramePosition() - this.silentFrames;
        return played > 0 ? OptionalLong.of(played) : OptionalLong.empty();
    }

    /** Any thread: it lets a {@link #write} that waits for room return, but itself waits for one that hangs in the driver. */
    @Override
    public void close() {
        this.line.close();
    }
}
