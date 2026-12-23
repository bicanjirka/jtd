package td.sound.play;

import td.sound.mix.Sample;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads a WAV file of 16 bits. The JDK's own reader is reached through a registry in which the Vorbis decoder has put
 * itself first: it eats the start of every WAV it is asked about, and no other reader knows the file after that.
 */
final class WavFile {

    private static final int RIFF = 0x46464952;
    private static final int WAVE = 0x45564157;
    private static final int FORMAT = 0x20746d66;
    private static final int DATA = 0x61746164;
    private static final short PCM = 1;
    /** What a RIFF file begins with: its mark, its size, and what it is. */
    private static final int HEADER_BYTES = 12;
    private static final int CHUNK_HEADER_BYTES = 8;
    private static final int FORMAT_BYTES = 16;

    private WavFile() {
    }

    /** @throws IOException where {@code file} is anything else, or ends before the length it states */
    static Sample read(byte[] file) throws IOException {
        ByteBuffer wav = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        if (file.length < HEADER_BYTES || wav.getInt(0) != RIFF || wav.getInt(CHUNK_HEADER_BYTES) != WAVE) {
            throw new IOException("It is no WAV file");
        }
        ByteBuffer format = chunk(FORMAT, wav);
        ByteBuffer data = chunk(DATA, wav);
        if (format.remaining() < FORMAT_BYTES) {
            throw new IOException("Its format is cut short");
        }
        int encoding = format.getShort();
        int channels = format.getShort();
        int rate = format.getInt();
        int bits = format.getShort(format.position() + Integer.BYTES + Short.BYTES);
        if (encoding != PCM || bits != Short.SIZE || channels < 1 || channels > 2 || rate != Sample.FRAMES_PER_SECOND) {
            throw new IOException("It is not plain mono or stereo of 16 bits at " + Sample.FRAMES_PER_SECOND + " frames a second, but encoding "
                    + encoding + ", " + channels + " channels of " + bits + " bits at " + rate);
        }
        if (data.remaining() == 0 || data.remaining() % (channels * Short.BYTES) != 0) {
            throw new IOException("It holds " + data.remaining() + " bytes, which are no whole frames");
        }
        short[] frames = new short[data.remaining() / Short.BYTES];
        data.asShortBuffer().get(frames);
        return new Sample(frames, channels);
    }

    /** What the first chunk marked {@code mark} holds. */
    private static ByteBuffer chunk(int mark, ByteBuffer wav) throws IOException {
        long at = HEADER_BYTES;
        while (at + CHUNK_HEADER_BYTES <= wav.capacity()) {
            int start = (int) at + CHUNK_HEADER_BYTES;
            long size = Integer.toUnsignedLong(wav.getInt((int) at + Integer.BYTES));
            if (start + size > wav.capacity()) {
                throw new IOException("It is cut short: a part of " + size + " bytes begins at its byte " + start);
            }
            if (wav.getInt((int) at) == mark) {
                return wav.slice(start, (int) size).order(ByteOrder.LITTLE_ENDIAN);
            }
            // A part of an odd size is filled up to an even one.
            at = start + size + size % 2;
        }
        throw new IOException("It lacks its format or its samples");
    }
}
