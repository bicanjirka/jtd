import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Line;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer.Info;
import javax.sound.sampled.SourceDataLine;

/** Parts 4 and 5: java LineTrial. Writes nothing but zeros to a line. */
final class LineTrial {
    private static volatile boolean burning;

    public static void main(String[] args) throws Exception {
        for (Info info : AudioSystem.getMixerInfo()) {
            var mixer = AudioSystem.getMixer(info);
            System.out.printf("MIXER %s | %s | outputs %d, inputs %d%n", info.getName(), info.getDescription(),
                    mixer.getSourceLineInfo().length, mixer.getTargetLineInfo().length);
        }
        opening();
        if (args.length > 0) {
            for (boolean filled : new boolean[] {true, false, true, false}) {
                System.out.println("STARVE filled before start(): " + filled);
                starve(filled);
            }
            return;
        }
        System.out.println("RUN rate | asked ms | granted frames (ms) | block | load | writes | write ms median/p99/worst | "
                + "available min/median/max frames | found empty | position behind the clock ms at start, end");
        for (int cores : new int[] {0, 1, Runtime.getRuntime().availableProcessors()}) {
            for (int ms : new int[] {5, 10, 20, 40, 100}) {
                run(44100, ms, cores, cores > 1 ? 1500 : 3000);
            }
        }
        run(48000, 20, 0, 3000);
        run(48000, 40, 0, 3000);
        noDevice();
    }

    private static AudioFormat format(int rate) {
        return new AudioFormat(rate, 16, 2, true, false);
    }

    private static void opening() throws LineUnavailableException {
        for (int rate : new int[] {44100, 48000}) {
            for (int ms : new int[] {5, 10, 20, 40, 100}) {
                AudioFormat format = format(rate);
                long start = System.nanoTime();
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                long got = System.nanoTime();
                line.open(format, rate * ms / 1000 * 4);
                // Once closed, a line answers with its default instead.
                int granted = line.getBufferSize() / 4;
                long opened = System.nanoTime();
                line.start();
                long started = System.nanoTime();
                line.write(new byte[Math.min(line.available(), 1024)], 0, Math.min(line.available(), 1024));
                line.stop();
                line.flush();
                long before = System.nanoTime();
                line.close();
                long closed = System.nanoTime();
                System.out.printf("OPEN %d Hz, asked %d ms = %d frames: granted %d frames = %.1f ms; find %.1f ms, open %.1f, start %.1f, close %.1f%n",
                        rate, ms, rate * ms / 1000, granted, granted * 1000.0 / rate,
                        (got - start) / 1e6, (opened - got) / 1e6, (started - opened) / 1e6, (closed - before) / 1e6);
            }
        }
    }

    private static void run(int rate, int ms, int burners, int lasts) throws Exception {
        burning = true;
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < burners; i++) {
            threads.add(Thread.ofPlatform().daemon().start(LineTrial::burn));
        }
        AudioFormat format = format(rate);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, rate * ms / 1000 * 4);
            int buffer = line.getBufferSize();
            int block = Math.min(256, buffer / 8) * 4;
            byte[] zeros = new byte[block];
            List<Long> took = new ArrayList<>();
            List<Integer> free = new ArrayList<>();
            int[] empty = {0};
            double[] behind = {0, 0};
            Thread writer = Thread.ofPlatform().priority(Thread.MAX_PRIORITY).start(() -> {
                while (line.available() >= block) {
                    line.write(zeros, 0, block);
                }
                line.start();
                long began = System.nanoTime();
                long from = 0;
                boolean settled = false;
                while (System.nanoTime() - began < lasts * 1_000_000L) {
                    int available = line.available();
                    long start = System.nanoTime();
                    if (!settled && start - began > 300_000_000L) {
                        settled = true;
                        from = start;
                        behind[0] = behind(line, began, rate);
                    }
                    if (settled) {
                        free.add(available / 4);
                        empty[0] += available >= buffer ? 1 : 0;
                    }
                    line.write(zeros, 0, block);
                    if (settled) {
                        took.add(System.nanoTime() - start);
                    }
                }
                behind[1] = behind(line, began, rate);
            });
            writer.join();
            took.sort(null);
            free.sort(null);
            int n = took.size();
            System.out.printf("RUN %d | %d | %d (%.1f) | %d | %d | %d | %.2f/%.2f/%.2f | %d/%d/%d | %d | %.1f, %.1f%n", rate, ms, buffer / 4,
                    buffer / 4 * 1000.0 / rate, block / 4, burners, n, took.get(n / 2) / 1e6, took.get(n * 99 / 100) / 1e6,
                    took.get(n - 1) / 1e6, free.get(0), free.get(n / 2), free.get(n - 1), empty[0], behind[0], behind[1]);
            line.stop();
            line.flush();
        } finally {
            burning = false;
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    /** What a real gap looks like, so that its absence elsewhere means something: 40 ms held, then 300 ms of nothing. */
    private static void starve(boolean filled) throws Exception {
        AudioFormat format = format(44100);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, 1764 * 4);
            byte[] zeros = new byte[256 * 4];
            while (filled && line.available() >= zeros.length) {
                line.write(zeros, 0, zeros.length);
            }
            line.start();
            long began = System.nanoTime();
            for (int gap = 0; gap < 3; gap++) {
                for (int i = 0; i < 100; i++) {
                    line.write(zeros, 0, zeros.length);
                }
                double before = behind(line, began, 44100);
                Thread.sleep(300);
                System.out.printf("STARVE available before the next write %d of %d frames, active %s, behind the clock %.1f ms before the gap",
                        line.available() / 4, line.getBufferSize() / 4, line.isActive(), before);
                for (int i = 0; i < 40; i++) {
                    line.write(zeros, 0, zeros.length);
                }
                System.out.printf(", %.1f after it%n", behind(line, began, 44100));
            }
            line.stop();
            line.flush();
        }
    }

    private static double behind(SourceDataLine line, long began, int rate) {
        return (System.nanoTime() - began) / 1e6 - line.getLongFramePosition() * 1000.0 / rate;
    }

    private static void burn() {
        double kept = 1;
        while (burning) {
            kept = Math.sin(kept) + 1;
        }
    }

    private static void noDevice() {
        AudioFormat impossible = new AudioFormat(44100, 24, 17, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, impossible);
        System.out.println("NONE isLineSupported: " + AudioSystem.isLineSupported(info));
        attempt("getLine", () -> AudioSystem.getLine(info));
        attempt("getSourceDataLine", () -> AudioSystem.getSourceDataLine(impossible));
        attempt("open with an impossible format", () -> {
            SourceDataLine line = AudioSystem.getSourceDataLine(format(44100));
            try (line) {
                line.open(impossible);
            }
            return line;
        });
        attempt("a Clip line of that format", () -> AudioSystem.getLine(new DataLine.Info(Clip.class, impossible)));
        attempt("a mixer that is gone", () -> {
            Info gone = new Info("no such", "", "", "") {
            };
            return AudioSystem.getMixer(gone).getLine(info);
        });
    }

    private interface Attempt {
        Line get() throws LineUnavailableException;
    }

    private static void attempt(String what, Attempt attempt) {
        try {
            System.out.println("NONE " + what + ": returned " + attempt.get());
        } catch (Exception fault) {
            System.out.println("NONE " + what + ": threw " + fault);
        }
    }
}
