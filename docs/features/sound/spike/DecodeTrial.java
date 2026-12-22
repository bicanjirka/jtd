import com.sun.management.ThreadMXBean;
import de.jarnbjo.ogg.BasicStream;
import de.jarnbjo.ogg.EndOfOggStreamException;
import de.jarnbjo.ogg.LogicalOggStream;
import de.jarnbjo.vorbis.VorbisStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Part 1: java -cp <classes>;<jar> DecodeTrial <folder of encode.sh>. Leaves each decoded, trimmed file as NAME.java.wav. */
final class DecodeTrial {
    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    /** What the decoder gave, before any trimming, and the length the file itself states. */
    record Decoded(short[] samples, int channels, long stated) {
    }

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args[0]);
        List<String> names;
        try (var files = Files.list(folder)) {
            names = files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".ogg"))
                    .map(n -> n.substring(0, n.length() - 4)).sorted().toList();
        }
        long cold = System.nanoTime();
        vorbis(folder.resolve("ui.build.1.ogg"));
        System.out.printf("first file of the JVM (ui.build.1.ogg): %.1f ms%n", (System.nanoTime() - cold) / 1e6);

        System.out.println("VORBIS name | frames wav | given | stated | shift | max diff to wav | max diff to ffmpeg | step wav | step java | step ffmpeg");
        for (String name : names) {
            Wav wav = Wav.read(folder.resolve(name + ".wav"));
            Wav reference = Wav.read(folder.resolve(name + ".reference.wav"));
            Decoded got = vorbis(folder.resolve(name + ".ogg"));
            int channels = wav.channels();
            System.out.printf("%s | %d | %d | %d | %d | %d | %d | %s | %s | %s%n", name, wav.frames(),
                    got.samples.length / channels, got.stated, shift(wav.samples(), got.samples, channels),
                    largest(wav.samples(), got.samples), largest(reference.samples(), got.samples),
                    join(wav.samples(), channels, wav.frames()), join(got.samples, channels, wav.frames()),
                    join(reference.samples(), channels, wav.frames()));
            short[] cut = Arrays.copyOf(got.samples, wav.samples().length);
            System.out.printf("    error, RMS in 16-bit units: whole file %.1f, 256 frames before the join %.1f, 256 after it %.1f%n",
                    error(wav.samples(), cut, 0, cut.length), error(wav.samples(), cut, cut.length - 256 * channels, cut.length),
                    error(wav.samples(), cut, 0, 256 * channels));
            new Wav(wav.rate(), channels, cut).write(folder.resolve(name + ".java.wav"));
        }
        System.out.println("FLAC name | frames wav | given | samples that differ | step wav | step java");
        for (String name : names) {
            Wav wav = Wav.read(folder.resolve(name + ".wav"));
            Wav got = Flac.read(folder.resolve(name + ".flac"));
            int differ = 0;
            for (int i = 0; i < Math.min(got.samples().length, wav.samples().length); i++) {
                differ += got.samples()[i] == wav.samples()[i] ? 0 : 1;
            }
            System.out.printf("%s | %d | %d | %d | %s | %s%n", name, wav.frames(), got.frames(), differ,
                    join(wav.samples(), wav.channels(), wav.frames()), join(got.samples(), got.channels(), got.frames()));
        }
        speed(folder, names);
        heap(folder);
    }

    static VorbisStream open(byte[] file) throws IOException {
        return new VorbisStream((LogicalOggStream) new BasicStream(new ByteArrayInputStream(file)).getLogicalStreams().iterator().next());
    }

    static Decoded vorbis(Path path) throws IOException {
        byte[] file = Files.readAllBytes(path);
        VorbisStream stream = open(file);
        int channels = stream.getIdentificationHeader().getChannels();
        byte[] all = new byte[1 << 16];
        int size = 0;
        try {
            while (true) {
                if (all.length - size < 8192) {
                    all = Arrays.copyOf(all, all.length * 2);
                }
                int read = stream.readPcm(all, size, 8192);
                if (read <= 0) {
                    break;
                }
                size += read;
            }
        } catch (EndOfOggStreamException end) {
            // This is how the library says that the stream is over.
        }
        short[] samples = new short[size / 2];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (short) (all[2 * i] << 8 | all[2 * i + 1] & 0xff);
        }
        return new Decoded(samples, channels, lastGranule(file));
    }

    /** The position the last Ogg page of the file states: the exact number of frames. */
    static long lastGranule(byte[] file) {
        for (int i = file.length - 27; i >= 0; i--) {
            if (file[i] == 'O' && file[i + 1] == 'g' && file[i + 2] == 'g' && file[i + 3] == 'S') {
                long position = 0;
                for (int k = 7; k >= 0; k--) {
                    position = position << 8 | file[i + 6 + k] & 0xff;
                }
                return position;
            }
        }
        return -1;
    }

    static int largest(short[] a, short[] b) {
        int most = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            most = Math.max(most, Math.abs(a[i] - b[i]));
        }
        return most;
    }

    static double error(short[] a, short[] b, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += (a[i] - b[i]) * (a[i] - b[i]);
        }
        return Math.sqrt(sum / (to - from));
    }

    /** By how many frames `got` lies late against `wav`, by the least squared difference over a second. */
    static int shift(short[] wav, short[] got, int channels) {
        int best = 0;
        double least = Double.MAX_VALUE;
        int frames = Math.min(Math.min(wav.length, got.length) / channels, 44100 + 5000) - 5000;
        for (int late = -2500; late <= 2500; late++) {
            double sum = 0;
            for (int i = 2500; i < 2500 + Math.max(frames, 1000); i++) {
                double d = wav[i * channels] - got[(i + late) * channels];
                sum += d * d;
            }
            if (sum < least) {
                least = sum;
                best = late;
            }
        }
        return best;
    }

    /** The step from the last frame to the first, each channel, in 16-bit units. */
    static String join(short[] x, int channels, int frames) {
        StringBuilder steps = new StringBuilder();
        for (int c = 0; c < channels; c++) {
            int end = (Math.min(frames, x.length / channels) - 1) * channels + c;
            steps.append(c > 0 ? "/" : "").append(x[c] - x[end]);
        }
        return steps.toString();
    }

    private static void speed(Path folder, List<String> names) throws IOException {
        for (int round = 0; round < 3; round++) {
            double seconds = 0;
            long vorbis = 0;
            long flac = 0;
            long allocated = 0;
            for (String name : names) {
                byte[] file = Files.readAllBytes(folder.resolve(name + ".ogg"));
                long before = THREADS.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                VorbisStream stream = open(file);
                byte[] block = new byte[4096];
                long bytes = 0;
                try {
                    for (int read = stream.readPcm(block, 0, block.length); read > 0; read = stream.readPcm(block, 0, block.length)) {
                        bytes += read;
                    }
                } catch (EndOfOggStreamException end) {
                    // The stream is over.
                }
                vorbis += System.nanoTime() - start;
                allocated += THREADS.getCurrentThreadAllocatedBytes() - before;
                seconds += bytes / 2.0 / stream.getIdentificationHeader().getChannels() / 44100;
                start = System.nanoTime();
                Flac.read(folder.resolve(name + ".flac"));
                flac += System.nanoTime() - start;
            }
            System.out.printf("SPEED round %d: %.0f s of audio; Vorbis %.0f ms = %.0f x real time, %.2f MB allocated per second of audio; own FLAC %.0f ms = %.0f x%n",
                    round, seconds, vorbis / 1e6, seconds / (vorbis / 1e9), allocated / seconds / 1e6, flac / 1e6, seconds / (flac / 1e9));
        }
    }

    private static void heap(Path folder) throws IOException {
        byte[] file = Files.readAllBytes(folder.resolve("mus.ridge.B.bed.ogg"));
        long before = used();
        List<VorbisStream> open = new ArrayList<>();
        byte[] block = new byte[4096];
        for (int i = 0; i < 10; i++) {
            VorbisStream stream = open(file);
            for (int k = 0; k < 2000; k++) {
                stream.readPcm(block, 0, block.length);
            }
            open.add(stream);
        }
        System.out.printf("HEAP a decoder open half way through: %.2f MB besides the %.2f MB file (mean of %d)%n",
                (used() - before) / 1e6 / open.size(), file.length / 1e6, open.size());
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            open(file);
        }
        System.out.printf("OPENING a stem: %.2f ms%n", (System.nanoTime() - start) / 20e6);
    }

    private static long used() {
        for (int i = 0; i < 3; i++) {
            System.gc();
        }
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }
}
