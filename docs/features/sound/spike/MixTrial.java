import com.sun.management.ThreadMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Part 2: java -cp <classes> MixTrial <script of scene.py> <folder of set1>. Opens no device. */
final class MixTrial {
    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final int RATE = 44100;
    private static final int SECONDS = 60;
    private static final int[] BLOCKS = {256, 512, 1024};

    record Loop(Wav wav, float gain) {
    }

    /** `wav` is null for a ramp of loop `slot`. */
    record Event(int frame, Wav wav, int slot, float gain, int frames, float pan, double rate) {
    }

    public static void main(String[] args) throws IOException {
        Map<String, Wav> files = new HashMap<>();
        List<Loop> loops = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        Path set = Path.of(args[1]);
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] cells = line.split("\t");
            switch (cells[0]) {
                case "loop" -> loops.add(new Loop(wav(files, set, cells[2]), Float.parseFloat(cells[3])));
                case "ramp" -> events.add(new Event(Integer.parseInt(cells[1]), null, Integer.parseInt(cells[2]),
                        Float.parseFloat(cells[3]), Integer.parseInt(cells[4]), 0, 1));
                default -> events.add(new Event(Integer.parseInt(cells[1]), wav(files, set, cells[2]), 0,
                        Float.parseFloat(cells[3]), 0, Float.parseFloat(cells[4]), Double.parseDouble(cells[5])));
            }
        }
        Path out = Path.of(args[0]).getParent();
        write(out.resolve("busy-wave.plain.wav"), render(loops, events, 512, 1, false));
        write(out.resolve("busy-wave.half.wav"), render(loops, events, 512, 0.5f, false));
        write(out.resolve("busy-wave.pitched.wav"), render(loops, events, 512, 0.5f, true));
        System.out.println("blocks of 256 against blocks of 1024: " + differences(render(loops, events, 256, 1, false),
                render(loops, events, 1024, 1, false)));

        // An audio thread would ask for this too.
        Thread.currentThread().setPriority(Thread.MAX_PRIORITY);
        control();

        System.out.println("case | block | voices median/most | median us | p99 us | worst us | bytes allocated a block | % of one core at real time");
        for (boolean dull : new boolean[] {false, true}) {
            for (int block : BLOCKS) {
                wave(loops, events, block, dull);
            }
        }
        for (boolean dull : new boolean[] {false, true}) {
            for (int block : BLOCKS) {
                crowd(new ArrayList<>(files.values()), block, dull);
            }
        }
    }

    private static String differences(byte[] a, byte[] b) {
        int differ = 0;
        int most = 0;
        for (int i = 0; i < a.length; i += 2) {
            int off = Math.abs((short) (a[i] & 0xff | a[i + 1] << 8) - (short) (b[i] & 0xff | b[i + 1] << 8));
            differ += off > 0 ? 1 : 0;
            most = Math.max(most, off);
        }
        return differ + " samples differ, by at most " + most;
    }

    /** The same arithmetic every time and no memory: what is slow here is the machine being busy, not the mixer. */
    private static void control() {
        long[] took = new long[30_000];
        double kept = 0;
        for (int lap = 0; lap < 2; lap++) {
            for (int i = 0; i < took.length; i++) {
                long start = System.nanoTime();
                for (int k = 0; k < 20_000; k++) {
                    kept = kept * 0.999 + k;
                }
                took[i] = System.nanoTime() - start;
            }
        }
        Arrays.sort(took);
        System.out.printf("control, plain arithmetic: median %.1f us, p99 %.1f, worst %.1f (%.0f)%n", took[took.length / 2] / 1e3,
                took[took.length * 99 / 100] / 1e3, took[took.length - 1] / 1e3, Math.signum(kept));
    }

    private static Wav wav(Map<String, Wav> files, Path set, String name) throws IOException {
        Wav known = files.get(name);
        if (known == null) {
            known = Wav.read(set.resolve(name));
            files.put(name, known);
        }
        return known;
    }

    private static byte[] render(List<Loop> loops, List<Event> events, int block, float master, boolean pitched) {
        Mixer mixer = new Mixer(block, 128);
        mixer.master(master);
        for (Loop loop : loops) {
            mixer.loop(loop.wav, loop.gain);
        }
        byte[] one = new byte[block * 4];
        byte[] all = new byte[SECONDS * RATE * 4];
        int next = 0;
        for (int at = 0; at < SECONDS * RATE; at += block) {
            next = due(mixer, events, next, at, block, pitched);
            mixer.mix(one);
            System.arraycopy(one, 0, all, at * 4, Math.min(one.length, all.length - at * 4));
        }
        System.out.printf("render: block %d, master %.2f, pitched %s: peak before the limit of 16 bits %.3f (%+.2f dBFS), %d samples cut of %d%n",
                block, master, pitched, mixer.peak(), 20 * Math.log10(mixer.peak()), mixer.clipped(), all.length / 2);
        return all;
    }

    private static int due(Mixer mixer, List<Event> events, int from, int at, int block, boolean pitched) {
        int next = from;
        while (next < events.size() && events.get(next).frame < at + block) {
            Event event = events.get(next++);
            if (event.wav == null) {
                mixer.ramp(event.slot, event.gain, event.frames);
            } else {
                mixer.once(event.wav, event.frame - at, event.gain, event.pan, pitched ? event.rate : 1);
            }
        }
        return next;
    }

    private static void write(Path path, byte[] bytes) throws IOException {
        short[] samples = new short[bytes.length / 2];
        java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
        new Wav(RATE, 2, samples).write(path);
    }

    private static void wave(List<Loop> loops, List<Event> events, int block, boolean dull) {
        int count = SECONDS * RATE / block;
        long[] took = new long[3 * count];
        int[] voices = new int[3 * count];
        long allocated = 0;
        byte[] out = new byte[block * 4];
        for (int lap = -2; lap < 3; lap++) {
            Mixer mixer = new Mixer(block, 128);
            mixer.master(0.5f);
            if (dull) {
                mixer.dull(500, RATE);
            }
            for (Loop loop : loops) {
                mixer.loop(loop.wav, loop.gain);
            }
            int next = 0;
            long before = THREADS.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < count; i++) {
                long start = System.nanoTime();
                next = due(mixer, events, next, i * block, block, true);
                mixer.mix(out);
                long end = System.nanoTime();
                if (lap >= 0) {
                    took[lap * count + i] = end - start;
                    voices[lap * count + i] = mixer.alive();
                }
            }
            allocated = THREADS.getCurrentThreadAllocatedBytes() - before;
        }
        report("busy wave" + (dull ? ", low-pass" : ""), block, took, voices, allocated / (double) count);
    }

    /** 64 sounds alive at every block, all at another speed than their own, over 8 loops. */
    private static void crowd(List<Wav> files, int block, boolean dull) {
        List<Wav> loops = files.stream().filter(w -> w.frames() > 15 * RATE && w.channels() == 2).limit(8).toList();
        List<Wav> shots = files.stream().filter(w -> w.frames() < 2 * RATE).toList();
        int count = SECONDS * RATE / block;
        long[] took = new long[count];
        int[] voices = new int[count];
        byte[] out = new byte[block * 4];
        long allocated = 0;
        for (int lap = 0; lap < 2; lap++) {
            Mixer mixer = new Mixer(block, 128);
            mixer.master(0.1f);
            if (dull) {
                mixer.dull(500, RATE);
            }
            for (int i = 0; i < 8; i++) {
                mixer.loop(loops.get(i % loops.size()), 0.5f);
            }
            int next = 0;
            long before = THREADS.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < count; i++) {
                long start = System.nanoTime();
                while (mixer.alive() < 72) {
                    mixer.once(shots.get(next % shots.size()), 0, 0.5f, next % 9 / 4f - 1, 0.97 + next % 7 * 0.011);
                    next++;
                }
                mixer.mix(out);
                took[i] = System.nanoTime() - start;
                voices[i] = 72;
            }
            allocated = THREADS.getCurrentThreadAllocatedBytes() - before;
        }
        report("64 over 8 loops" + (dull ? ", low-pass" : ""), block, took, voices, allocated / (double) count);
    }

    private static void report(String name, int block, long[] took, int[] voices, double allocated) {
        long sum = Arrays.stream(took).sum();
        Arrays.sort(took);
        Arrays.sort(voices);
        System.out.printf("%s | %d | %d/%d | %.1f | %.1f | %.1f | %.2f | %.2f%n", name, block, voices[voices.length / 2],
                voices[voices.length - 1], took[took.length / 2] / 1e3, took[took.length * 99 / 100] / 1e3,
                took[took.length - 1] / 1e3, allocated, 100.0 * sum / took.length / (block * 1e9 / RATE));
    }
}
