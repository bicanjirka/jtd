package td;

import td.balance.BoardSurvey;
import td.path.Point;
import td.save.GameSaveText;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Plays rough games in search of defects: {@code hunt <profile> <first seed> <plays> <threads> <folder>} plays them,
 * each from its seed, and writes every kind of failure found with the shortest play that still shows it;
 * {@code replay <file>} plays one of those again and says what happens.
 */
public final class BugHunt {

    private static final int MOST_STEPS = 9000;
    private static final int SHOWN = 4;

    private final Path folder;
    private final HuntSetup.Profile profile;
    private final Map<String, AtomicInteger> found = new ConcurrentHashMap<>();
    private final AtomicInteger played = new AtomicInteger();
    private final AtomicInteger waves = new AtomicInteger();
    private final AtomicLong steps = new AtomicLong();
    private final Map<String, AtomicInteger> endings = new ConcurrentHashMap<>();

    private BugHunt(Path folder, HuntSetup.Profile profile) {
        this.folder = folder;
        this.profile = profile;
    }

    /** A play as it went: what was done at each step, and how it ended. */
    record Taken(HuntPlay play, TreeMap<Integer, List<String>> commands, Optional<HuntFailure> failure) {
    }

    public static void main(String[] args) throws Exception {
        HuntLog.listen();
        if (args[0].equals("replay")) {
            replay(Path.of(args[1]));
            return;
        }
        BugHunt hunt = new BugHunt(Path.of(args[4]), HuntSetup.Profile.valueOf(args[0]));
        hunt.run(Long.parseLong(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
        System.exit(0);
    }

    private void run(long first, int plays, int threads) throws Exception {
        Files.createDirectories(this.folder);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        long start = System.nanoTime();
        for (long seed = first; seed < first + plays; seed++) {
            long now = seed;
            pool.execute(() -> {
                try {
                    this.playSeed(now);
                } catch (Throwable e) {
                    System.out.println("The hunt itself failed on seed " + now);
                    e.printStackTrace(System.out);
                }
            });
        }
        pool.shutdown();
        while (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
            this.watch();
            System.out.printf("%d s: %d plays, %d waves, %d steps, %d kinds of failure%n",
                    (System.nanoTime() - start) / 1_000_000_000L, this.played.get(), this.waves.get(), this.steps.get(), this.found.size());
        }
        System.out.printf("DONE %d plays, %d waves, %d steps in %d s; endings %s%n", this.played.get(), this.waves.get(),
                this.steps.get(), (System.nanoTime() - start) / 1_000_000_000L, new TreeMap<>(this.endings));
        new TreeMap<>(this.found).forEach((kind, times) -> System.out.println(times + " x " + kind));
    }

    private void playSeed(long seed) throws IOException {
        HuntSetup setup = HuntSetup.of(seed, this.profile);
        Taken taken;
        try {
            taken = play(setup);
        } finally {
            UNDER_WAY.remove(Thread.currentThread());
        }
        this.played.incrementAndGet();
        this.waves.addAndGet(taken.play().wavesSent);
        this.steps.addAndGet(taken.play().step());
        this.endings.computeIfAbsent(taken.failure().isPresent() ? "failed" : taken.play().engine.round().phase().name(),
                _ -> new AtomicInteger()).incrementAndGet();
        if (taken.failure().isPresent()) {
            this.keep(setup, taken.commands(), taken.failure().get(), "", steps -> replayed(setup, steps));
            return;
        }
        this.compare(setup, taken);
    }

    // ------------------------------------------------------------- plays

    private static final Map<Thread, HuntPlay> UNDER_WAY = new ConcurrentHashMap<>();
    private static final Map<Thread, long[]> LAST_STEP = new ConcurrentHashMap<>();

    /** Tells of a worker whose play has made no step for long: a tick that never returns. */
    private void watch() {
        UNDER_WAY.forEach((worker, play) -> {
            long[] seen = LAST_STEP.computeIfAbsent(worker, _ -> new long[] {-1, 0, 0});
            int step = play.step();
            if (step != seen[0] || play.hashCode() != seen[2]) {
                seen[0] = step;
                seen[1] = System.nanoTime();
                seen[2] = play.hashCode();
            } else if (System.nanoTime() - seen[1] > 100_000_000_000L) {
                System.out.println("HUNG " + play.setup + " at step " + step);
                Arrays.stream(worker.getStackTrace()).limit(40).forEach(frame -> System.out.println("    " + frame));
                seen[1] = System.nanoTime();
            }
        });
    }

    static Taken play(HuntSetup setup) {
        HuntPlay play = new HuntPlay(setup, 0);
        UNDER_WAY.put(Thread.currentThread(), play);
        List<Point> cells = BoardSurvey.of(setup.definition()).buildable();
        HuntPlayer player = new HuntPlayer(play, cells);
        TreeMap<Integer, List<String>> commands = new TreeMap<>();
        int over = 0;
        try {
            while (play.step() < MOST_STEPS && over < HuntPlay.AFTERMATH_STEPS) {
                List<String> now = player.next();
                if (!now.isEmpty()) {
                    commands.put(play.step(), now);
                }
                play.run(now);
                over = play.engine.outcome().isOver() ? over + 1 : 0;
            }
        } catch (HuntFailure e) {
            return new Taken(play, commands, Optional.of(e));
        }
        return new Taken(play, commands, Optional.empty());
    }

    /** The same commands played again, to {@code last}; what failed, if anything. */
    private static HuntPlay replayTo(HuntSetup setup, TreeMap<Integer, List<String>> commands, int last) {
        HuntPlay play = new HuntPlay(setup, 0);
        while (play.step() <= last) {
            play.run(commands.getOrDefault(play.step(), List.of()));
        }
        return play;
    }

    private static Optional<HuntFailure> replayed(HuntSetup setup, TreeMap<Integer, List<String>> commands) {
        try {
            replayTo(setup, commands, commands.isEmpty() ? 200 : Math.min(MOST_STEPS + 200, commands.lastKey() + 3000));
            return Optional.empty();
        } catch (HuntFailure e) {
            return Optional.of(e);
        }
    }

    // ------------------------------------------------------------- the same game twice

    private void compare(HuntSetup setup, Taken taken) throws IOException {
        TreeMap<Integer, List<String>> commands = taken.commands();
        int last = taken.play().step() - 1;
        Optional<HuntFailure> again = differs(setup, setup.withoutFrames(), commands, last, "frames change the game");
        if (again.isPresent()) {
            this.keep(setup, commands, again.get(), "", steps -> differs(setup, setup.withoutFrames(), steps, last, "frames change the game"));
            return;
        }
        Optional<HuntFailure> other = restoredDiffers(setup, commands, last);
        if (other.isPresent()) {
            this.keep(setup, commands, other.get(), "restored", steps -> restoredDiffers(setup, steps, last));
        }
    }

    /** Plays the same commands under two setups that must make one game. */
    private static Optional<HuntFailure> differs(HuntSetup one, HuntSetup two, TreeMap<Integer, List<String>> commands,
                                                 int last, String kind) {
        HuntPlay a = new HuntPlay(one, 0);
        HuntPlay b = new HuntPlay(two, 0);
        try {
            while (a.step() <= last) {
                List<String> now = commands.getOrDefault(a.step(), List.of());
                a.run(now);
                b.run(now);
                if (!a.digests.getLast().equals(b.digests.getLast())) {
                    return Optional.of(new HuntFailure(kind, "at step " + (a.step() - 1) + "\n" + firstDifference(a, b)));
                }
            }
        } catch (HuntFailure e) {
            return Optional.of(e);
        }
        return Optional.empty();
    }

    /**
     * As each wave is sent, loads the game saved then into a game of its own and plays the wave in both: what a wave does
     * may not depend on anything a save leaves out.
     */
    private static Optional<HuntFailure> restoredDiffers(HuntSetup setup, TreeMap<Integer, List<String>> commands, int last) {
        HuntPlay a = new HuntPlay(setup.withoutFrames(), 0);
        Optional<HuntPlay> loaded = Optional.empty();
        int steps = 0;
        try {
            while (a.step() <= last) {
                List<String> now = commands.getOrDefault(a.step(), List.of());
                // What the dev panel adds by itself is no part of a save, so a wave it touched is not compared.
                boolean rebuilds = now.stream().map(command -> command.split(" ")[0]).anyMatch(List.of("restart", "load", "reload",
                        "spawn", "effect", "grant", "skip", "jump")::contains);
                if (rebuilds || a.engine.outcome().isOver() || a.engine.isWaveReady()) {
                    loaded = Optional.empty();
                }
                a.run(now);
                if (loaded.isPresent()) {
                    loaded.get().run(now);
                    steps++;
                } else if (a.waveStartedAt >= 0 && a.engine.checkpoint().isPresent()) {
                    HuntPlay b = new HuntPlay(setup.withoutFrames(), 0);
                    if (a.wavesSent % 2 == 1) {
                        b.soil(BoardSurvey.of(setup.definition()).buildable());
                    }
                    b.begin(GameSaveText.write(a.engine.checkpoint().get()), a);
                    loaded = Optional.of(b);
                    steps = 0;
                }
                if (loaded.isPresent() && !a.digests.getLast().equals(loaded.get().digests.getLast())) {
                    return Optional.of(new HuntFailure("a loaded wave plays otherwise", steps + " steps into wave "
                            + a.engine.getCurrentWaveIndex() + " at step " + (a.step() - 1) + "\n" + a.digests.getLast() + "\n" + loaded.get().digests.getLast() + "\n" + firstDifference(a, loaded.get())));
                }
            }
        } catch (HuntFailure e) {
            return Optional.of(e);
        }
        return Optional.empty();
    }

    private static String firstDifference(HuntPlay a, HuntPlay b) {
        String[] one = HuntDigest.detail(a.engine).split("\n");
        String[] two = HuntDigest.detail(b.engine).split("\n");
        StringBuilder text = new StringBuilder();
        for (int line = 0, shown = 0; line < Math.max(one.length, two.length) && shown < SHOWN; line++) {
            String first = line < one.length ? one[line] : "-";
            String second = line < two.length ? two[line] : "-";
            if (!first.equals(second)) {
                text.append("A ").append(first).append("\nB ").append(second).append('\n');
                shown++;
            }
        }
        return text.toString();
    }

    // ------------------------------------------------------------- keeping what was found

    private interface Trial {
        Optional<HuntFailure> play(TreeMap<Integer, List<String>> commands);
    }

    private void keep(HuntSetup setup, TreeMap<Integer, List<String>> commands, HuntFailure failure, String note, Trial trial)
            throws IOException {
        String kind = failure.signature();
        int times = this.found.computeIfAbsent(kind, _ -> new AtomicInteger()).incrementAndGet();
        if (times > 3) {
            return;
        }
        System.out.println("seed " + setup.seed() + ": " + failure.getMessage().lines().limit(6).reduce((a, b) -> a + "\n    " + b).orElse(""));
        TreeMap<Integer, List<String>> shortest = times > 1 ? commands : shrunk(commands, kind, trial);
        HuntFailure told = trial.play(shortest).orElse(failure);
        StringBuilder text = new StringBuilder();
        text.append("profile ").append(this.profile).append("\nseed ").append(setup.seed()).append("\nnote ").append(note).append('\n');
        shortest.forEach((step, now) -> now.forEach(command -> text.append(step).append(' ').append(command).append('\n')));
        text.append("---\n").append(setup).append('\n').append(setup.definition().rounds()).append("\n\n");
        StringWriter trace = new StringWriter();
        told.printStackTrace(new PrintWriter(trace));
        text.append(trace);
        String name = kind.replaceAll("[^A-Za-z0-9]+", "-");
        Files.writeString(this.folder.resolve(name.substring(0, Math.min(100, name.length())) + "." + setup.seed() + ".txt"), text);
    }

    /** Drops commands while the failure stays, halves first, then ever smaller parts, for as long as its time lasts. */
    private static TreeMap<Integer, List<String>> shrunk(TreeMap<Integer, List<String>> commands, String kind, Trial trial) {
        record One(int step, String command) {
        }
        List<One> kept = new ArrayList<>();
        commands.forEach((step, now) -> now.forEach(command -> kept.add(new One(step, command))));
        long until = System.nanoTime() + 240_000_000_000L;
        int part = Math.max(1, kept.size() / 2);
        while (System.nanoTime() < until) {
            boolean dropped = false;
            for (int from = 0; from < kept.size() && System.nanoTime() < until; ) {
                List<One> without = new ArrayList<>(kept.subList(0, from));
                without.addAll(kept.subList(Math.min(kept.size(), from + part), kept.size()));
                TreeMap<Integer, List<String>> tried = new TreeMap<>();
                without.forEach(one -> tried.computeIfAbsent(one.step(), _ -> new ArrayList<>()).add(one.command()));
                if (trial.play(tried).filter(found -> found.signature().equals(kind)).isPresent()) {
                    kept.clear();
                    kept.addAll(without);
                    dropped = true;
                } else {
                    from += part;
                }
            }
            if (part == 1 && !dropped) {
                break;
            }
            part = Math.max(1, part / 2);
        }
        TreeMap<Integer, List<String>> shortest = new TreeMap<>();
        kept.forEach(one -> shortest.computeIfAbsent(one.step(), _ -> new ArrayList<>()).add(one.command()));
        return shortest;
    }

    private static void replay(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file);
        HuntSetup setup = HuntSetup.of(Long.parseLong(lines.get(1).split(" ")[1]), HuntSetup.Profile.valueOf(lines.get(0).split(" ")[1]));
        String note = lines.get(2).substring(5);
        TreeMap<Integer, List<String>> commands = new TreeMap<>();
        for (String line : lines.subList(3, lines.indexOf("---"))) {
            String[] parts = line.split(" ", 2);
            commands.computeIfAbsent(Integer.parseInt(parts[0]), _ -> new ArrayList<>()).add(parts[1]);
        }
        System.out.println(setup);
        Optional<HuntFailure> failure = replayed(setup, commands);
        int last = MOST_STEPS;
        if (failure.isEmpty()) {
            failure = differs(setup, setup.withoutFrames(), commands, last, "frames change the game");
        }
        if (failure.isEmpty() && note.startsWith("restored")) {
            failure = restoredDiffers(setup, commands, last);
        }
        failure.ifPresentOrElse(e -> e.printStackTrace(System.out), () -> System.out.println("NOTHING FAILS"));
    }
}
