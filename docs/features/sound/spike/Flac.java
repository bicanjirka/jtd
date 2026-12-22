import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** A whole FLAC file to 16-bit PCM, written from the format's description (RFC 9639). Checksums are not verified. */
final class Flac {
    private static final int[] SIZES = {0, 192, 576, 1152, 2304, 4608, 0, 0, 256, 512, 1024, 2048, 4096, 8192, 16384, 32768};
    private static final int[][] FIXED = {{}, {1}, {2, -1}, {3, -3, 1}, {4, -6, 4, -1}};

    private final byte[] data;
    private int at;
    private long held;
    private int holds;

    private Flac(byte[] data) {
        this.data = data;
    }

    static Wav read(Path path) throws IOException {
        return new Flac(Files.readAllBytes(path)).decode();
    }

    private Wav decode() throws IOException {
        if (bits(32) != 0x664c6143) {
            throw new IOException("not FLAC");
        }
        int rate = 0;
        int channels = 0;
        int depth = 0;
        long frames = 0;
        boolean last = false;
        while (!last) {
            last = bits(1) == 1;
            int type = bits(7);
            int end = bits(24) + at - holds / 8;
            if (type == 0) {
                bits(32);
                bits(32);
                bits(16);
                rate = bits(20);
                channels = bits(3) + 1;
                depth = bits(5) + 1;
                frames = (long) bits(4) << 32 | bits(32) & 0xffffffffL;
            }
            at = end;
            held = 0;
            holds = 0;
        }
        if (depth != 16) {
            throw new IOException(depth + " bits");
        }
        short[] out = new short[Math.toIntExact(frames * channels)];
        int[][] block = new int[channels][65536];
        int done = 0;
        while (done < frames) {
            int size = frame(block, channels, depth);
            for (int c = 0; c < channels; c++) {
                for (int i = 0; i < size; i++) {
                    out[(done + i) * channels + c] = (short) block[c][i];
                }
            }
            done += size;
        }
        return new Wav(rate, channels, out);
    }

    private int frame(int[][] block, int channels, int depth) throws IOException {
        if (bits(15) != 0x7ffc) {
            throw new IOException("lost the frame at byte " + at);
        }
        bits(1);
        int sizeCode = bits(4);
        int rateCode = bits(4);
        int assignment = bits(4);
        bits(4);
        int lead = bits(8);
        for (int more = Integer.numberOfLeadingZeros(~(lead << 24)); more > 1; more--) {
            bits(8);
        }
        int size = sizeCode == 6 ? bits(8) + 1 : sizeCode == 7 ? bits(16) + 1 : SIZES[sizeCode];
        bits(rateCode == 12 ? 8 : rateCode > 12 ? 16 : 0);
        bits(8);
        for (int c = 0; c < channels; c++) {
            boolean side = assignment == 8 && c == 1 || assignment == 9 && c == 0 || assignment == 10 && c == 1;
            subframe(block[c], size, side ? depth + 1 : depth);
        }
        bits(holds % 8);
        bits(16);
        for (int i = 0; assignment >= 8 && i < size; i++) {
            int a = block[0][i];
            int b = block[1][i];
            if (assignment == 8) {
                block[1][i] = a - b;
            } else if (assignment == 9) {
                block[0][i] = a + b;
            } else {
                int middle = a << 1 | b & 1;
                block[0][i] = middle + b >> 1;
                block[1][i] = middle - b >> 1;
            }
        }
        return size;
    }

    private void subframe(int[] x, int size, int depth) throws IOException {
        bits(1);
        int type = bits(6);
        int wasted = bits(1) == 1 ? zeros() + 1 : 0;
        int width = depth - wasted;
        if (type == 0) {
            java.util.Arrays.fill(x, 0, size, signed(width));
        } else if (type == 1) {
            for (int i = 0; i < size; i++) {
                x[i] = signed(width);
            }
        } else {
            int order = type >= 32 ? type - 31 : type - 8;
            for (int i = 0; i < order; i++) {
                x[i] = signed(width);
            }
            int[] weights = type >= 32 ? new int[order] : FIXED[order];
            int shift = 0;
            if (type >= 32) {
                int precision = bits(4) + 1;
                shift = signed(5);
                for (int i = 0; i < order; i++) {
                    weights[i] = signed(precision);
                }
            }
            residual(x, order, size);
            for (int i = order; i < size; i++) {
                long sum = 0;
                for (int k = 0; k < order; k++) {
                    sum += (long) weights[k] * x[i - 1 - k];
                }
                x[i] += (int) (sum >> shift);
            }
        }
        for (int i = 0; wasted > 0 && i < size; i++) {
            x[i] <<= wasted;
        }
    }

    private void residual(int[] x, int order, int size) throws IOException {
        int width = bits(2) == 0 ? 4 : 5;
        int parts = 1 << bits(4);
        int i = order;
        for (int part = 1; part <= parts; part++) {
            int rice = bits(width);
            int end = size / parts * part;
            if (rice == (1 << width) - 1) {
                int raw = bits(5);
                for (; i < end; i++) {
                    x[i] = raw == 0 ? 0 : signed(raw);
                }
            } else {
                for (; i < end; i++) {
                    int folded = zeros() << rice | bits(rice);
                    x[i] = folded >>> 1 ^ -(folded & 1);
                }
            }
        }
    }

    private int zeros() {
        int count = 0;
        while (bits(1) == 0) {
            count++;
        }
        return count;
    }

    private int signed(int width) {
        return bits(width) << 32 - width >> 32 - width;
    }

    private int bits(int count) {
        while (holds < count) {
            held = held << 8 | data[at++] & 0xff;
            holds += 8;
        }
        holds -= count;
        return (int) (held >>> holds & (1L << count) - 1);
    }
}
