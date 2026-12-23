package td;

import td.sound.mix.Sample;
import td.sound.mix.SoundOutput;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalLong;

/** Writes the blocks to a WAV file, 16-bit stereo. It keeps no pace, and nobody hears it. */
final class WavOutput implements SoundOutput {

    private static final int HEADER_BYTES = 44;
    private static final short CHANNELS = 2;
    private static final short FRAME_BYTES = CHANNELS * Short.BYTES;

    private final RandomAccessFile file;

    WavOutput(Path path) throws IOException {
        Files.deleteIfExists(path);
        this.file = new RandomAccessFile(path.toFile(), "rw");
        this.file.write(new byte[HEADER_BYTES]);
    }

    @Override
    public boolean write(byte[] block) {
        try {
            this.file.write(block);
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public OptionalLong framesPlayed() {
        return OptionalLong.empty();
    }

    /** Writes the header, which states the length. */
    @Override
    public void close() {
        try (RandomAccessFile closing = this.file) {
            int bytes = Math.toIntExact(closing.length() - HEADER_BYTES);
            ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
            header.put(ascii("RIFF")).putInt(HEADER_BYTES - 8 + bytes).put(ascii("WAVE"));
            header.put(ascii("fmt ")).putInt(16).putShort((short) 1).putShort(CHANNELS).putInt(Sample.FRAMES_PER_SECOND)
                    .putInt(Sample.FRAMES_PER_SECOND * FRAME_BYTES).putShort(FRAME_BYTES).putShort((short) Short.SIZE);
            header.put(ascii("data")).putInt(bytes);
            closing.seek(0);
            closing.write(header.array());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}
