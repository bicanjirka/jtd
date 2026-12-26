package td.sound.play;

import de.jarnbjo.ogg.BasicStream;
import de.jarnbjo.ogg.EndOfOggStreamException;
import de.jarnbjo.ogg.LogicalOggStream;
import de.jarnbjo.vorbis.VorbisStream;
import td.sound.mix.Sample;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Reads an Ogg Vorbis file. The decoder fills its last packet up and so gives more frames than there are; what is beyond
 * the length the file states is dropped, or a loop would stumble at its join.
 */
final class VorbisFile {

    private static final int PIECE_BYTES = 1 << 14;
    /** So much of a long file is decoded between two times that it is handed over. */
    private static final int STAGE_FRAMES = 3 * Sample.FRAMES_PER_SECOND;

    /** Where the header of an Ogg page holds what. */
    private static final int PAGE_HEADER = 27;
    private static final int POSITION_AT = 6;
    private static final int SEGMENTS_AT = 26;
    private static final byte[] PAGE_MARK = {'O', 'g', 'g', 'S'};

    private VorbisFile() {
    }

    /**
     * @param begun handed the sample again and again while it is decoded, each time with more of its frames in it, from its
     *              beginning on; never where it is short
     * @throws IOException where {@code file} is anything else, or gives fewer frames than it states
     */
    static Sample read(byte[] file, Consumer<Sample> begun) throws IOException {
        VorbisStream stream = new VorbisStream(onlyStreamOf(file));
        int channels = stream.getIdentificationHeader().getChannels();
        int rate = stream.getIdentificationHeader().getSampleRate();
        if (channels > 2 || rate != Sample.FRAMES_PER_SECOND) {
            throw new IOException("It is not mono or stereo at " + Sample.FRAMES_PER_SECOND + " frames a second, but of " + channels
                    + " channels at " + rate);
        }
        short[] frames = new short[Math.toIntExact(statedLength(file) * channels)];
        if (frames.length == 0) {
            throw new IOException("It states no frames");
        }
        Sample sample = new Sample(frames, channels);
        int filled = fill(sample, stream, begun);
        if (filled < frames.length) {
            throw new IOException("It states " + frames.length / channels + " frames and gives " + filled / channels);
        }
        return sample;
    }

    private static LogicalOggStream onlyStreamOf(byte[] file) throws IOException {
        for (Object stream : new BasicStream(new ByteArrayInputStream(file)).getLogicalStreams()) {
            return (LogicalOggStream) stream;
        }
        throw new IOException("It holds no stream");
    }

    /** Decodes piece by piece into {@code sample} until it is full or the stream is over; how many samples came. */
    private static int fill(Sample sample, VorbisStream stream, Consumer<Sample> begun) throws IOException {
        short[] frames = sample.frames();
        int stage = STAGE_FRAMES * sample.channels();
        int due = stage;
        byte[] piece = new byte[PIECE_BYTES];
        int filled = 0;
        try {
            while (filled < frames.length) {
                int read = stream.readPcm(piece, 0, piece.length);
                if (read <= 0) {
                    return filled;
                }
                for (int at = 0; at + 1 < read && filled < frames.length; at += Short.BYTES) {
                    frames[filled++] = (short) (piece[at] << Byte.SIZE | Byte.toUnsignedInt(piece[at + 1]));
                }
                if (filled >= due) {
                    due += stage;
                    begun.accept(sample);
                }
            }
            return filled;
        } catch (EndOfOggStreamException e) {
            // This is how the decoder says that the stream is over.
            return filled;
        }
    }

    /** How many frames the file says it has: the position its last page ends at. */
    static long statedLength(byte[] file) throws IOException {
        long position = 0;
        int page = 0;
        while (page < file.length) {
            if (page + PAGE_HEADER > file.length || !isPage(file, page)) {
                throw new IOException("No Ogg page at its byte " + page);
            }
            position = 0;
            for (int i = Long.BYTES - 1; i >= 0; i--) {
                position = position << Byte.SIZE | Byte.toUnsignedLong(file[page + POSITION_AT + i]);
            }
            int segments = Byte.toUnsignedInt(file[page + SEGMENTS_AT]);
            int next = page + PAGE_HEADER + segments;
            for (int i = 0; i < segments && page + PAGE_HEADER + i < file.length; i++) {
                next += Byte.toUnsignedInt(file[page + PAGE_HEADER + i]);
            }
            if (next > file.length) {
                throw new IOException("Its last page is cut short");
            }
            page = next;
        }
        return position;
    }

    private static boolean isPage(byte[] file, int at) {
        for (int i = 0; i < PAGE_MARK.length; i++) {
            if (file[at + i] != PAGE_MARK[i]) {
                return false;
            }
        }
        return true;
    }
}
