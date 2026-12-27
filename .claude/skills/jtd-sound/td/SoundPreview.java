package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.sun.management.GarbageCollectionNotificationInfo;
import org.slf4j.LoggerFactory;
import td.sound.mix.Sample;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundBank;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundLevels;
import td.sound.mix.SoundLog;
import td.sound.mix.SoundOutput;
import td.sound.mix.SoundRequest;
import td.sound.play.RetryingOutput;
import td.sound.play.SampleLoader;
import td.sound.play.SoundFiles;
import td.sound.play.SoundThread;
import td.sound.scene.Cue;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.util.TickSpeed;

import javax.management.NotificationEmitter;
import javax.management.openmbean.CompositeData;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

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
 * <li>{@code name=<name>} for either: how its files are called;
 * <li>{@code line} for either: it is played in its own time through the game's sound thread to the machine's audio line, at
 * master gain zero, and writes the list alone. It tells of each block that came late and when, how far the line lags behind
 * the mixer, and the longest pause of the garbage collector. The script's first scenes are made before the sound begins; the
 * rest are made on the sound thread, so a real play's blocks have less time than the game's. Where the sound ends before the
 * script does or stands still, or a sound cannot be loaded, the program ends with an error and no list.
 * </ul>
 * With {@code film} a render also writes {@code <name>.film.mp4}, the board as each scene's moment shows it, without sound: its
 * first picture belongs to the first sample of the WAV. A script with no game behind it has none. Needs ffmpeg with libx264.
 * <p>
 * What it prints of time and memory are figures and no gates.
 */
public final class SoundPreview {

    private static final Path FOLDER = Path.of("target", "sound");
    private static final SoundLevels LEVELS = SoundLevels.loudest();
    private static final SoundLevels MUTE = new SoundLevels(true, LEVELS.music(), LEVELS.effects());
    private static final int PULSE_FRAMES = Sample.FRAMES_PER_SECOND / 60;
    /** So many scenes are there before the sound begins: a play's first pulses warm the game up, which is no work of a block. */
    private static final int SCENES_AHEAD = 60;
    /** A script that comes no further for so long never will. */
    private static final int STUCK_SECONDS = 15;
    /** So many blocks without a new sound in the bank: what the first block asked for beside the cues is loaded too. */
    private static final int SETTLED_BLOCKS = 50;

    private final com.sun.management.ThreadMXBean threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private final List<SoundLog.Entry> heard = new ArrayList<>();
    private final List<Long> nanos = new ArrayList<>();
    /** What the blocks allocated in which no sound was listed: the rest pay for their line. The block that loads is among them. */
    private final List<Long> quietBytes = new ArrayList<>();

    /** The frame of the desk at which the script began. */
    private long begun;

    private SoundPreview() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        // Before anything touches SLF4J, so that the log is none of the game's.
        System.setProperty("jtd.logTimestamp", "sound-preview");
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        ((Logger) LoggerFactory.getLogger(SampleLoader.class)).setLevel(Level.DEBUG);
        List<String> asked = List.of(args);
        Optional<String> scene = word(asked, "scene");
        if (scene.isPresent() == asked.contains("play")) {
            throw new IllegalArgumentException("Give either scene=<Name> or play");
        }
        SceneScripts.Script script = scene.map(SceneScripts::named).orElseGet(() -> play(asked));
        String name = word(asked, "name").or(() -> scene)
                .orElseGet(() -> String.join("-", asked).replaceAll("[^A-Za-z0-9.-]+", ""));
        if (asked.contains("line")) {
            new SoundPreview().playToLine(script, name);
        } else {
            new SoundPreview().render(script, name, asked.contains("film"));
        }
        System.exit(0);
    }

    private static SceneScripts.Script play(List<String> asked) {
        return new PlayScripts(word(asked, "level").map(PlayScripts::level).orElseGet(PlayScripts::level), word(asked, "round").map(Integer::parseInt).orElse(1),
                word(asked, "rounds").map(Integer::parseInt).orElse(2), word(asked, "speed").map(SoundPreview::speed).orElse(TickSpeed.NORMAL),
                word(asked, "tier").map(Integer::parseInt).orElse(PlayScripts.TOP_TIER),
                word(asked, "pick").map(picks -> Set.copyOf(Arrays.asList(picks.split(",")))).orElse(Set.of()),
                word(asked, "calm").map(Double::parseDouble).orElse(PlayScripts.PAUSE));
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

    private void render(SceneScripts.Script script, String name, boolean filmed) throws IOException, InterruptedException {
        Files.createDirectories(FOLDER);
        SampleSource samples = script.samplesOf(new SampleLoader(SoundFiles.inGame(), Runnable::run));
        SoundLog log = new SoundLog();
        log.setWatched(true);
        SoundDesk desk = new SoundDesk(samples, log);
        WavOutput output = new WavOutput(FOLDER.resolve(name + ".wav"));
        byte[] block = new byte[SoundDesk.BLOCK_BYTES];
        Pulses pulses = new Pulses(script);
        BoardFilm film = new BoardFilm(FOLDER.resolve(name + ".film.mp4"));
        long frame = 0;
        for (; !script.isOver(frame); frame += SoundDesk.BLOCK_FRAMES) {
            SoundScene scene = pulses.sceneAt(frame);
            if (filmed) {
                film.showUntil(frame, script.seen());
            }
            script.requestsAt(frame).forEach(desk::take);
            this.time(desk, scene, block, log, frame);
            output.write(block);
        }
        output.close();
        film.close();
        this.writeCues(FOLDER.resolve(name + ".cues.tsv"));
        this.report(name, frame, desk, samples);
    }

    private void playToLine(SceneScripts.Script script, String name) throws IOException, InterruptedException {
        Files.createDirectories(FOLDER);
        AtomicLong longestPause = watchedPauses();
        Pulses pulses = new Pulses(script);
        pulses.makeAhead(SCENES_AHEAD);
        SampleLoader samples = SampleLoader.onItsOwnThread(SoundFiles.inGame());
        SoundLog log = new SoundLog();
        log.setWatched(true);
        LinePlay play = new LinePlay(script, pulses, samples, log, RetryingOutput.onThisMachine());
        SoundThread thread = new SoundThread(new SoundDesk(script.samplesOf(samples), log), log, play, play::nextScene, () -> MUTE,
                play.requests);
        thread.start();
        play.awaitEnd();
        if (!play.finished) {
            System.err.printf(Locale.ROOT, "%s: the sound ended or stood still after %d blocks, or a sound was not loaded, before the script was over. No list is written%n",
                    name, play.frame / SoundDesk.BLOCK_FRAMES);
            System.exit(1);
        }
        thread.stop();
        this.writeCues(FOLDER.resolve(name + ".cues.tsv"));
        List<Long> behind = play.behind.stream().sorted().toList();
        System.out.printf(Locale.ROOT, "%s, played at master gain zero: %d blocks, %d of them to a line; %d lines%n", name, play.frame / SoundDesk.BLOCK_FRAMES,
                behind.size(), this.heard.size());
        System.out.printf(Locale.ROOT, "Blocks that came after the line had run dry: %d. The longest a block was in the making: %.1f ms%n", log.lateBlocks(),
                play.longestMaking / 1e6);
        play.late.forEach(each -> System.out.printf(Locale.ROOT, "  late: the block at frame %d of the script, %.2f s; %.1f ms in the making%n",
                each.frame() - this.begun, (each.frame() - this.begun) / (double) Sample.FRAMES_PER_SECOND, each.making() / 1e6));
        if (!behind.isEmpty()) {
            System.out.printf(Locale.ROOT, "Frames written less frames played: median %.1f ms, most %.1f ms%n",
                    behind.get(behind.size() / 2) * 1e3 / Sample.FRAMES_PER_SECOND, behind.getLast() * 1e3 / Sample.FRAMES_PER_SECOND);
        }
        System.out.printf(Locale.ROOT, "Longest pause of the garbage collector: %d ms%n", longestPause.get());
    }

    /** The longest pause from now on, in milliseconds. */
    private static AtomicLong watchedPauses() {
        AtomicLong longest = new AtomicLong();
        ManagementFactory.getGarbageCollectorMXBeans().forEach(collector -> ((NotificationEmitter) collector).addNotificationListener(
                (told, _) -> longest.accumulateAndGet(GarbageCollectionNotificationInfo.from((CompositeData) told.getUserData())
                        .getGcInfo().getDuration(), Math::max), null, null));
        return longest;
    }

    /** The scenes of a script, one a pulse. */
    private static final class Pulses {

        private final SceneScripts.Script script;
        private final Queue<SoundScene> ahead = new ArrayDeque<>();
        private SoundScene scene = SoundScene.silent(0);
        private long next;

        private Pulses(SceneScripts.Script script) {
            this.script = script;
        }

        /** Makes the first {@code count} scenes now, each for the block it is asked for later. */
        private void makeAhead(int count) {
            long due = 0;
            for (long frame = 0; this.ahead.size() < count; frame += SoundDesk.BLOCK_FRAMES) {
                if (frame >= due) {
                    this.ahead.add(this.script.sceneAt(frame));
                    due += PULSE_FRAMES;
                }
            }
        }

        private SoundScene sceneAt(long frame) {
            if (frame >= this.next) {
                this.scene = this.ahead.isEmpty() ? this.script.sceneAt(frame) : this.ahead.remove();
                this.next += PULSE_FRAMES;
            }
            return this.scene;
        }
    }

    /**
     * Plays a script on the sound thread, in the frames that thread has made, and measures the output it stands before. The
     * script begins once every cue is loaded and the bank has stood still for a moment, so that what the first block asks for
     * beside the cues (a loop's start and end) is there too and the list hangs on no other thread. Music is asked for as its
     * place is seen, and joins when it is loaded.
     */
    private final class LinePlay implements SoundOutput {

        private final SceneScripts.Script script;
        private final Pulses pulses;
        private final SampleLoader samples;
        private final SoundLog log;
        private final SoundOutput output;
        private final Queue<SoundRequest> requests = new ConcurrentLinkedQueue<>();
        private final CountDownLatch over = new CountDownLatch(1);
        private final List<Long> behind = new ArrayList<>();
        private final List<Late> late = new ArrayList<>();
        private long loadedBytes;
        private int settled;
        private boolean playing;
        /** Whether the script came to its end; set before {@code over} is. */
        private boolean finished;
        /** Of the desk. The main thread reads it as a sign of life. */
        private volatile long frame;
        private long writtenAt = System.nanoTime();
        private long making;
        private long longestMaking;

        /** A block that came late: its first frame, and the nanoseconds since the block before was taken. */
        private record Late(long frame, long making) {
        }

        private LinePlay(SceneScripts.Script script, Pulses pulses, SampleLoader samples, SoundLog log, SoundOutput output) {
            this.script = script;
            this.pulses = pulses;
            this.samples = samples;
            this.log = log;
            this.output = output;
        }

        /** Returns once the script is over, the output was closed, or neither a sound nor, once all are there, a block came for a while. */
        private void awaitEnd() throws InterruptedException {
            long before;
            do {
                before = this.progress();
            } while (!this.over.await(STUCK_SECONDS, TimeUnit.SECONDS) && this.progress() != before);
        }

        private long progress() {
            long missing = this.missing();
            return missing > 0 ? -missing : this.frame;
        }

        /** Asked once a block. */
        private boolean isLoaded() {
            long bytes = this.samples.bank().bytes();
            this.settled = bytes == this.loadedBytes ? this.settled + 1 : 0;
            this.loadedBytes = bytes;
            return this.settled >= SETTLED_BLOCKS && this.missing() == 0;
        }

        /** How many cues are not loaded. Any thread. */
        private long missing() {
            SoundBank bank = this.samples.bank();
            return Arrays.stream(Cue.values()).filter(cue -> bank.takes(cue.id()).isEmpty()).count();
        }

        /** The block before was found late, if it was, after it was written. */
        private void noteLate() {
            if (this.log.lateBlocks() > this.late.size()) {
                this.late.add(new Late(this.frame - SoundDesk.BLOCK_FRAMES, this.making));
            }
        }

        private SoundScene nextScene() {
            this.noteLate();
            if (this.frame == 0) {
                Arrays.stream(Cue.values()).map(Cue::id).forEach(this.samples::want);
            }
            return this.playing ? this.pulses.sceneAt(this.frame - SoundPreview.this.begun) : SoundScene.silent(0);
        }

        @Override
        public boolean write(byte[] block) {
            for (byte each : block) {
                if (each != 0) {
                    throw new IllegalStateException("This block would be heard");
                }
            }
            this.making = System.nanoTime() - this.writtenAt;
            this.longestMaking = Math.max(this.longestMaking, this.making);
            boolean taken = this.output.write(block);
            this.writtenAt = System.nanoTime();
            if (this.playing) {
                this.log.entries().stream().filter(entry -> entry.frame() >= this.frame).forEach(SoundPreview.this.heard::add);
            }
            this.frame += SoundDesk.BLOCK_FRAMES;
            OptionalLong played = this.framesPlayed();
            if (played.isPresent()) {
                this.behind.add(this.frame - played.getAsLong());
            }
            this.prepareNext();
            return taken;
        }

        private void prepareNext() {
            if (!this.playing && this.over.getCount() > 0 && this.isLoaded()) {
                this.playing = true;
                SoundPreview.this.begun = this.frame;
            }
            if (this.playing && this.script.isOver(this.frame - SoundPreview.this.begun)) {
                this.playing = false;
                this.finished = true;
                this.over.countDown();
            }
            if (this.playing) {
                this.requests.addAll(this.script.requestsAt(this.frame - SoundPreview.this.begun));
            }
        }

        @Override
        public OptionalLong framesPlayed() {
            return this.output.framesPlayed();
        }

        /** The sound thread is over: nobody waits for a script that did not come to its end. */
        @Override
        public void close() {
            this.noteLate();
            this.over.countDown();
            this.output.close();
        }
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
                long frame = entry.frame() - this.begun;
                lines.print(String.format(Locale.ROOT, "%.2f\t%d\t%s\t%s\t%s\n", frame / (double) Sample.FRAMES_PER_SECOND,
                        frame, entry.name(), described(entry.source()), entry.outcome().words()));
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
