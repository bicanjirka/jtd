package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.Sample;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundLevels;
import td.sound.mix.SoundLog;
import td.sound.play.SampleLoader;
import td.sound.play.SoundFiles;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.util.TickSpeed;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Renders what the game would play, to a file and never to a speaker: the scenes of a script go through the game's own
 * desk, loader and log. It writes {@code target/sound/<name>.wav} and {@code <name>.cues.tsv}, a line for each sound with
 * its time, its source and what came of it, both the same bytes in every run. A loop has a line as it begins and as it
 * ends, and its start and its end have their own. It loads on the thread that asks, so a sample is there in the same block
 * each time.
 * <ul>
 * <li>{@code scene=<Name>}: the script of that name in the folder {@code scripts};
 * <li>{@code play}: a real play, with {@code round=<n>} (1), {@code rounds=<n>} (2), {@code speed=normal|fast|superfast} or a
 * number of times normal speed, {@code tier=<n>} (the highest) and {@code pick=<node id>[,<node id>]};
 * <li>{@code name=<name>} for either: how its files are called.
 * </ul>
 * What it prints of time and memory are figures and no gates.
 */
public final class SoundPreview {

    private static final Path FOLDER = Path.of("target", "sound");
    private static final SoundLevels LEVELS = SoundLevels.loudest();
    private static final int PULSE_FRAMES = Sample.FRAMES_PER_SECOND / 60;

    private final com.sun.management.ThreadMXBean threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private final List<SoundLog.Entry> heard = new ArrayList<>();
    private final List<Long> nanos = new ArrayList<>();
    /** What the blocks allocated in which no sound was listed: the rest pay for their line. The block that loads is among them. */
    private final List<Long> quietBytes = new ArrayList<>();

    private SoundPreview() {
    }

    public static void main(String[] args) throws IOException {
        // Before anything touches SLF4J, so that the log is none of the game's.
        System.setProperty("jtd.logTimestamp", "sound-preview");
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        ((Logger) LoggerFactory.getLogger(SampleLoader.class)).setLevel(Level.INFO);
        List<String> asked = List.of(args);
        Optional<String> scene = word(asked, "scene");
        if (scene.isPresent() == asked.contains("play")) {
            throw new IllegalArgumentException("Give either scene=<Name> or play");
        }
        SceneScripts.Script script = scene.map(SceneScripts::named).orElseGet(() -> play(asked));
        String name = word(asked, "name").or(() -> scene)
                .orElseGet(() -> String.join("-", asked).replaceAll("[^A-Za-z0-9.-]+", ""));
        new SoundPreview().render(script, name);
        System.exit(0);
    }

    private static SceneScripts.Script play(List<String> asked) {
        return new PlayScripts(word(asked, "round").map(Integer::parseInt).orElse(1),
                word(asked, "rounds").map(Integer::parseInt).orElse(2), word(asked, "speed").map(SoundPreview::speed).orElse(TickSpeed.NORMAL),
                word(asked, "tier").map(Integer::parseInt).orElse(PlayScripts.TOP_TIER),
                word(asked, "pick").map(picks -> Set.copyOf(Arrays.asList(picks.split(",")))).orElse(Set.of()));
    }

    private static TickSpeed speed(String word) {
        return switch (word) {
            case "normal" -> TickSpeed.NORMAL;
            case "fast" -> TickSpeed.FAST;
            case "superfast" -> TickSpeed.SUPER_FAST;
            default -> new TickSpeed(Double.parseDouble(word));
        };
    }

    private static Optional<String> word(List<String> asked, String key) {
        return asked.stream().filter(arg -> arg.startsWith(key + "=")).map(arg -> arg.substring(key.length() + 1)).findFirst();
    }

    private void render(SceneScripts.Script script, String name) throws IOException {
        Files.createDirectories(FOLDER);
        SampleSource samples = script.samplesOf(new SampleLoader(SoundFiles.inGame(), Runnable::run));
        SoundLog log = new SoundLog();
        log.setWatched(true);
        SoundDesk desk = new SoundDesk(samples, log);
        WavOutput output = new WavOutput(FOLDER.resolve(name + ".wav"));
        byte[] block = new byte[SoundDesk.BLOCK_BYTES];
        SoundScene scene = SoundScene.silent(0);
        long nextPulse = 0;
        long frame = 0;
        for (; !script.isOver(frame); frame += SoundDesk.BLOCK_FRAMES) {
            if (frame >= nextPulse) {
                scene = script.sceneAt(frame);
                nextPulse += PULSE_FRAMES;
            }
            script.requestsAt(frame).forEach(desk::take);
            this.time(desk, scene, block, log, frame);
            output.write(block);
        }
        output.close();
        this.writeCues(FOLDER.resolve(name + ".cues.tsv"));
        this.report(name, frame, desk, samples);
    }

    private void time(SoundDesk desk, SoundScene scene, byte[] block, SoundLog log, long frame) {
        long bytesBefore = this.threads.getCurrentThreadAllocatedBytes();
        long start = System.nanoTime();
        desk.next(scene, LEVELS, block);
        long taken = System.nanoTime() - start;
        long bytes = this.threads.getCurrentThreadAllocatedBytes() - bytesBefore;
        this.nanos.add(taken);
        List<SoundLog.Entry> now = log.entries().stream().filter(entry -> entry.frame() >= frame).toList();
        this.heard.addAll(now);
        if (now.isEmpty()) {
            this.quietBytes.add(bytes);
        }
    }

    private void writeCues(Path path) throws IOException {
        try (PrintWriter lines = new PrintWriter(Files.newBufferedWriter(path))) {
            lines.print("seconds\tframe\tsound\tsource\tcame to\n");
            for (SoundLog.Entry entry : this.heard) {
                lines.print(String.format(Locale.ROOT, "%.2f\t%d\t%s\t%s\t%s\n", entry.frame() / (double) Sample.FRAMES_PER_SECOND,
                        entry.frame(), entry.name(), described(entry.source()), entry.outcome().words()));
            }
        }
    }

    private static String described(SoundSource source) {
        return switch (source) {
            case SoundSource.Enemy enemy -> "enemy " + enemy.id();
            case SoundSource.TowerCell cell -> "tower " + cell.x() + "," + cell.y();
            case SoundSource.Slot slot -> "slot " + slot.key();
            case SoundSource.Game _ -> "game";
        };
    }

    private void report(String name, long frames, SoundDesk desk, SampleSource samples) {
        Map<SoundLog.Outcome, Integer> outcomes = new EnumMap<>(SoundLog.Outcome.class);
        this.heard.forEach(entry -> outcomes.merge(entry.outcome(), 1, Integer::sum));
        System.out.printf(Locale.ROOT, "%s: %.2f s, %d lines %s%n", FOLDER.resolve(name + ".wav"),
                frames / (double) Sample.FRAMES_PER_SECOND, this.heard.size(), outcomes);
        System.out.printf(Locale.ROOT, "Samples the soft clip bent: %d. Decoded in memory: %.1f MB%n", desk.bentSamples(),
                samples.bank().bytes() / 1e6);
        List<Long> times = this.nanos.stream().sorted().toList();
        System.out.printf(Locale.ROOT, "A block: median %.0f us, p99 %.0f us, longest %.0f us (the first loads the samples)%n",
                times.get(times.size() / 2) / 1e3, times.get(times.size() * 99 / 100) / 1e3, times.getLast() / 1e3);
        System.out.printf(Locale.ROOT, "Blocks in which nothing was listed: %d, of which allocated anything: %d, the last of them the %dth; most %d bytes%n",
                this.quietBytes.size(), this.quietBytes.stream().filter(bytes -> bytes > 0).count(),
                this.quietBytes.stream().map(bytes -> bytes > 0).toList().lastIndexOf(true) + 1,
                this.quietBytes.stream().mapToLong(bytes -> bytes).max().orElse(0));
    }
}
