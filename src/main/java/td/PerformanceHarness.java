package td;

import td.effect.EffectCategory;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyObservation;
import td.tower.Tower;
import td.ui.board.BoardRenderer;
import td.ui.enemy.TurnLengths;
import td.ui.hud.BoardZoom;
import td.ui.hud.DrawKindPaintClock;
import td.ui.hud.DrawKindReport;
import td.ui.hud.FamilyPaintClock;
import td.ui.hud.FramePaintTimer;
import td.ui.number.DamageNumberMode;
import td.ui.render.PaintFamily;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Headless performance run: fills every buildable cell of a level with towers, plays what {@link HarnessLoadout} says
 * of it several times over, and reports tick time, frame-build time and allocation per frame, and paints every
 * twentieth frame it builds at 1x and again at 2x on the event dispatch thread, as the live board would, to time the
 * paint. Each measured pass plays the same seeded game, so its passes differ only by what else the machine does: a
 * figure is judged by the median of the passes' p99, printed with their spread. A tool run on demand, not a test.
 * <p>
 * A play that ends early, as a boss's fight does, is played again while another fits in the pass, so its figures too
 * rest on many frames. While a boss's turn holds the game still, its frames are built as the live loop builds them and
 * reported on rows of their own ("Held") against the same budget: they come at the pace of the screen and not of the
 * ticks, and would outweigh the play's beside them. Nothing is measured before the towers have landed. The report ends
 * with the {@link GameProof} of what was played.
 * <p>
 * Flags, with any loadout: {@code observe=one} keeps one enemy observed and {@code observe=all} every enemy, each writing
 * its trace to the log as the dev panel's Observe does. Only unobserved play must keep the budget: an observed run shows
 * what a trace costs. {@code --jfr} records the measured passes with Flight Recorder and prints where the time and
 * allocations go. {@code numbers=auto} or {@code numbers=all} loads the board with damage numbers in that mode, and the
 * report gives the most that were on screen at once.
 * <p>
 * {@code --shares} paints each painted frame a third time at 2x, timed family by family, and reports each family's p99
 * against its share of the 2x budget. The gated paints are not timed inside, so the third pass's clock costs them
 * nothing. {@code --gate-shares} does the same and fails the run on a family over its share. {@code --draws} paints each
 * painted frame once more at 2x, timed by the kind of draw, and prints where an ordinary frame and the slowest ones went.
 * <p>
 * Before the passes and after them it times {@link MachineSpeedProbe}'s loop; a machine reading slow refuses a verdict
 * and exits with {@value #EXIT_MACHINE_SLOW} rather than {@value #EXIT_OVER_BUDGET}, so a slow run is run again, not
 * judged. The gates are never scaled by the reading. An argument it does not know stops it before anything is measured.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class PerformanceHarness {

    static final int TICKS_PER_PASS = 20_000;
    // The first pass runs mostly interpreted; it would measure the JIT, not the game.
    private static final int WARM_UP_PASSES = 1;
    private static final int MEASURED_PASSES = 5;
    private static final double NANOS_PER_MILLI = 1_000_000.0;
    private static final int BYTES_PER_KB = 1024;
    // A tick decides the game and comes every 3 ms at super-fast speed. The game-loop thread builds one frame in each
    // 60 fps frame beside those ticks, and the build budget keeps it under half busy.
    private static final double TICK_P99_BUDGET_MILLIS = 1.0;
    private static final double FRAME_P99_BUDGET_MILLIS = 2.0;
    // Still young garbage at 60 frames a second.
    private static final long FRAME_ALLOC_P99_BUDGET_KB = 1024;
    // At 1x the paint leaves the rest of a 60 fps frame to Swing and the panels; at 2x, what a large window shows, it
    // fits in one 60 fps frame.
    private static final double PAINT_P99_BUDGET_MILLIS = 12.0;
    private static final BoardZoom LARGE_WINDOW_ZOOM = new BoardZoom(2);
    private static final double LARGE_WINDOW_PAINT_P99_BUDGET_MILLIS = 16.0;
    // Painting is slower than building, and the run's length is the paint's; a pass's p99 still rests on several of its
    // slowest painted frames.
    private static final int PAINT_EVERY = 20;
    private static final double SECONDS_PER_HELD_FRAME = 1.0 / 60;
    // Every held frame is painted, for a turn shows each thing once; as many a pass as a full pass paints of the play.
    private static final int HELD_FRAMES_PER_PASS = TICKS_PER_PASS / PAINT_EVERY;
    private static final int EXIT_OVER_BUDGET = 1;
    private static final int EXIT_MACHINE_SLOW = 2;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    // Each painter keeps its pictures from pass to pass, as the game's one painter keeps them through a session.
    private final FramePaintTimer painter = FramePaintTimer.whole(BoardZoom.natural());
    private final FramePaintTimer largeWindowPainter = FramePaintTimer.whole(LARGE_WINDOW_ZOOM);
    private final FamilyPaintClock families = new FamilyPaintClock();
    private final FramePaintTimer familyPainter = FramePaintTimer.telling(LARGE_WINDOW_ZOOM, this.families);
    private final DrawKindPaintClock drawKinds = new DrawKindPaintClock();
    private final FramePaintTimer drawKindPainter = FramePaintTimer.telling(LARGE_WINDOW_ZOOM, this.drawKinds);
    private final HarnessLoadout loadout;
    private final Flags flags;

    private PerformanceHarness(HarnessLoadout loadout, Flags flags) {
        this.loadout = loadout;
        this.flags = flags;
    }

    public static void main(String[] args) {
        Flags flags = Flags.of(List.of(args));
        if (flags.observed() != Observed.NONE) {
            // Before anything touches SLF4J, so the traces go to a log of their own rather than a session's.
            System.setProperty("jtd.logTimestamp", "harness");
        }
        HarnessLoadout loadout = HarnessLoadout.of(Arrays.stream(args).filter(arg -> !Flags.holds(arg)).toList());
        if (machineReadsSlow("before")) {
            refuseVerdict();
        }
        boolean ok = new PerformanceHarness(loadout, flags).run();
        if (machineReadsSlow("after")) {
            refuseVerdict();
        }
        if (!ok) {
            System.exit(EXIT_OVER_BUDGET);
        }
    }

    /** Times the machine and prints the reading; whether it reads too slow to judge a budget on. */
    private static boolean machineReadsSlow(String when) {
        MachineSpeedProbe.Reading reading = MachineSpeedProbe.measure();
        System.out.println("Machine speed " + when + ": " + reading.describe());
        return reading.tooSlow();
    }

    private static void refuseVerdict() {
        System.out.println("NO VERDICT: the machine reads slow; run again when it is not: see docs/TOOLING.md, \"Check the"
                + " hardware before a run you judge\" (after a change of machine, delete " + MachineSpeedProbe.bestFile() + ")");
        System.exit(EXIT_MACHINE_SLOW);
    }

    /** Plays the passes, prints the report and returns whether every p99 is within budget. */
    private boolean run() {
        Measured measured = new Measured();
        Optional<ProfileRecording> recording = FramePaintTimer.keepingTheEventThread(() -> this.playPasses(measured));
        boolean ok = this.report(measured);
        recording.ifPresent(ProfileRecording::stopAndReport);
        return ok;
    }

    /** Plays the warm-up and the measured passes; the recording of the measured ones, if profiled. */
    private Optional<ProfileRecording> playPasses(Measured measured) {
        Measured warmUp = new Measured();
        for (int pass = 0; pass < WARM_UP_PASSES; pass++) {
            this.playPass(warmUp);
        }
        Optional<ProfileRecording> recording = this.flags.profiled() ? Optional.of(ProfileRecording.started()) : Optional.empty();
        for (int pass = 0; pass < MEASURED_PASSES; pass++) {
            this.playPass(measured);
        }
        return recording;
    }

    /** Plays the loadout, and again for as long as another play of that length fits in the pass. */
    private void playPass(Measured measured) {
        int played = 0;
        int last;
        do {
            last = this.play(played, measured);
            played += last;
            measured.plays++;
        } while (last > 0 && played + last <= TICKS_PER_PASS);
        measured.endPass();
    }

    /** Plays the loadout once, {@code before} ticks into the pass; how many ticks it took. */
    private int play(int before, Measured measured) {
        GameEngine engine = HarnessLoadout.newGame();
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, List::of, engine::getCurrentWaveIndex);
        renderer.damageNumbers().setMode(this.flags.numbers());
        HarnessPlay play = this.loadout.begin(engine);
        Tower inspected = engine.getTowers().getFirst();
        engine.mouseClicked(inspected.getX(), inspected.getY());
        measured.towers = engine.getTowers().size();

        Standstill standstill = new Standstill(engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
        double clock = 0;
        int tick = 0;
        while (tick < TICKS_PER_PASS && !play.isOver()) {
            play.send();
            this.watch(engine);
            tick++;
            int time = HarnessLoadout.LANDED_AT + tick;
            clock += 1.0 / TickRate.TICKS_PER_SECOND;
            long start = System.nanoTime();
            engine.doTick(time);
            measured.ticks.add(System.nanoTime() - start);
            standstill.advance(clock);
            RenderFrame frame = this.build(renderer, engine, time, clock, measured.played);
            if ((before + tick) % PAINT_EVERY == 0) {
                this.paint(frame, tick, measured.plays, measured.played);
            }
            measured.notePeaks(engine, renderer);
            while (standstill.isOn() && measured.mayHoldMore()) {
                clock += SECONDS_PER_HELD_FRAME;
                standstill.advance(clock);
                this.paint(this.build(renderer, engine, time, clock, measured.held), tick, measured.plays, measured.held);
            }
        }
        measured.game.endPlay(engine, tick);
        return tick;
    }

    private RenderFrame build(BoardRenderer renderer, GameEngine engine, int time, double clock, FrameSamples into) {
        long bytesBefore = this.threads.getCurrentThreadAllocatedBytes();
        long start = System.nanoTime();
        RenderFrame frame = renderer.buildFrame(time, 0.5, clock, engine.inspectSelectedEnemy());
        into.builds.add(System.nanoTime() - start);
        into.bytes.add(this.threads.getCurrentThreadAllocatedBytes() - bytesBefore);
        return frame;
    }

    /** Paints {@code frame}, built at {@code tick} of a play that follows {@code playsBefore} others. */
    private void paint(RenderFrame frame, int tick, int playsBefore, FrameSamples into) {
        into.paints.add(this.painter.paint(frame));
        into.largeWindowPaints.add(this.largeWindowPainter.paint(frame));
        if (this.flags.shares() != Shares.UNTIMED) {
            this.familyPainter.paint(frame);
            this.families.take().forEach((family, nanos) -> into.families.get(family).add(nanos));
        }
        if (this.flags.byDrawKind()) {
            long nanos = this.drawKindPainter.paint(frame);
            into.drawKinds.add(DrawKindReport.Frame.of(playsBefore + 1, tick, nanos, this.drawKindPainter.lastFirstSightNanos(),
                    this.drawKinds.take()));
        }
    }

    /** Keeps an enemy selected, and starts observing what the flags ask for that isn't yet. */
    private void watch(GameEngine engine) {
        if (engine.inspectSelectedEnemy().isEmpty()) {
            Arrays.stream(engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::validTarget).findFirst()
                    .ifPresent(enemy -> engine.requestEnemySelectionAt((int) enemy.getX(), (int) enemy.getY()));
        }
        if (this.flags.observed() == Observed.NONE) {
            return;
        }
        EnemyObservation observation = engine.getGameWorld().enemyObservation();
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            if (this.flags.observed() == Observed.ONE && observation.anyObserved()) {
                return;
            }
            DefinedEnemyMob defined = mob.accept(enemy -> enemy);
            if (!defined.isDead() && !defined.isObserved()) {
                observation.observe(defined, "harness");
            }
        }
    }

    /** Prints the report; whether every p99 is within its budget, and within its share if the shares are gated. */
    private boolean report(Measured measured) {
        System.out.println("=== Performance report: " + this.loadout.level().name() + " ===");
        System.out.println("Loadout: " + this.loadout.name() + ", towers: " + measured.towers + ", peak alive enemies: "
                + measured.peakEnemies + ", peak zones: " + measured.peakZones + ", peak hexed: " + measured.peakHexed
                + ", measured ticks: " + measured.ticks.count() + ", plays: " + measured.plays + ", held frames: "
                + measured.held.builds.count() + ", observed: " + this.flags.observed().name().toLowerCase(Locale.ROOT)
                + ", numbers: " + this.flags.numbers().word() + ", peak numbers: " + measured.peakNumbers);
        boolean ok = printMillis("Tick", measured.ticks, TICK_P99_BUDGET_MILLIS);
        ok &= this.reportFrames(List.of("Frame build", "Frame alloc", "Paint (1x)", "Paint (2x)"), measured.played);
        if (measured.held.builds.count() > 0) {
            ok &= this.reportFrames(List.of("Held build", "Held alloc", "Held (1x)", "Held (2x)"), measured.held);
        }
        measured.played.drawKinds.lines("Paint (2x)").forEach(System.out::println);
        measured.held.drawKinds.lines("Held (2x)").forEach(System.out::println);
        System.out.println(measured.game.describe());
        return ok;
    }

    private boolean reportFrames(List<String> rows, FrameSamples frames) {
        boolean ok = printMillis(rows.get(0), frames.builds, FRAME_P99_BUDGET_MILLIS);
        ok &= printKilobytes(rows.get(1), frames.bytes);
        ok &= printMillis(rows.get(2), frames.paints, PAINT_P99_BUDGET_MILLIS);
        ok &= printMillis(rows.get(3), frames.largeWindowPaints, LARGE_WINDOW_PAINT_P99_BUDGET_MILLIS);
        if (this.flags.shares() == Shares.UNTIMED) {
            return ok;
        }
        boolean withinShares = printFamilies(rows.get(3), frames.families);
        return ok && (withinShares || this.flags.shares() != Shares.GATED);
    }

    /** Prints the p50 and max of every sample, and the median of the passes' p99 with their spread. */
    private static boolean printMillis(String row, PassSamples samples, double budgetMillis) {
        PassSamples.Summary nanos = samples.summary();
        boolean ok = nanos.p99() <= budgetMillis * NANOS_PER_MILLI;
        System.out.printf(Locale.ROOT, "%-13s p50 %6.3f ms  p99 %6.3f ms (passes %.3f-%.3f)  max %6.3f ms  budget p99 %.1f ms %s%n",
                row, nanos.p50() / NANOS_PER_MILLI, nanos.p99() / NANOS_PER_MILLI,
                nanos.passP99s().getFirst() / NANOS_PER_MILLI, nanos.passP99s().getLast() / NANOS_PER_MILLI, nanos.max() / NANOS_PER_MILLI, budgetMillis, verdict(ok));
        return ok;
    }

    private static boolean printKilobytes(String row, PassSamples samples) {
        PassSamples.Summary bytes = samples.summary();
        boolean ok = bytes.p99() / BYTES_PER_KB <= FRAME_ALLOC_P99_BUDGET_KB;
        System.out.printf(Locale.ROOT, "%-13s p50 %6d KB  p99 %6d KB (passes %d-%d)  max %6d KB  budget p99 %d KB %s%n",
                row, bytes.p50() / BYTES_PER_KB, bytes.p99() / BYTES_PER_KB, bytes.passP99s().getFirst() / BYTES_PER_KB,
                bytes.passP99s().getLast() / BYTES_PER_KB, bytes.max() / BYTES_PER_KB, FRAME_ALLOC_P99_BUDGET_KB, verdict(ok));
        return ok;
    }

    /** Prints each family's p99 of the paint {@code row} names against its share; whether every one is within it. */
    private static boolean printFamilies(String row, Map<PaintFamily, PassSamples> families) {
        boolean ok = true;
        StringBuilder line = new StringBuilder(row).append(" by family");
        for (PaintFamily family : PaintFamily.values()) {
            double p99Millis = families.get(family).summary().p99() / NANOS_PER_MILLI;
            boolean within = p99Millis <= shareMillis(family);
            ok &= within;
            line.append(family.ordinal() == 0 ? "  " : " | ").append(String.format(Locale.ROOT, "%s %.2f/%.1f %s",
                    label(family), p99Millis, shareMillis(family), within ? "OK" : "OVER"));
        }
        System.out.println(line);
        return ok;
    }

    /** The share of the 2x paint budget {@code family} may take. */
    private static double shareMillis(PaintFamily family) {
        return switch (family) {
            case GROUND_AND_FIELDS -> 2.0;
            case ON_ZONES -> 1.5;
            case TOWERS, ENEMIES -> 4.0;
            case SHOTS_IMPACTS_FIRE -> 3.5;
            case SIGNALS -> 1.0;
        };
    }

    private static String label(PaintFamily family) {
        return switch (family) {
            case GROUND_AND_FIELDS -> "ground+fields";
            case ON_ZONES -> "on zones";
            case TOWERS -> "towers";
            case ENEMIES -> "enemies";
            case SHOTS_IMPACTS_FIRE -> "shots";
            case SIGNALS -> "signals";
        };
    }

    private static String verdict(boolean ok) {
        return ok ? "OK" : "OVER BUDGET";
    }

    private enum Observed {
        NONE, ONE, ALL
    }

    /** Whether the paint is also timed family by family, and whether a family over its share fails the run. */
    private enum Shares {
        UNTIMED, REPORTED, GATED
    }

    /** What a run measures beside its loadout. */
    private record Flags(Observed observed, boolean profiled, Shares shares, boolean byDrawKind, DamageNumberMode numbers) {

        private static final String PROFILED = "--jfr";
        private static final String BY_DRAW_KIND = "--draws";
        private static final String NUMBERS = "numbers=";
        private static final Map<String, Observed> OBSERVED = Map.of("observe=one", Observed.ONE, "observe=all", Observed.ALL);
        private static final Map<String, Shares> SHARES = Map.of("--shares", Shares.REPORTED, "--gate-shares", Shares.GATED);

        static Flags of(List<String> given) {
            return new Flags(strongest(given, OBSERVED, Observed.NONE), given.contains(PROFILED),
                    strongest(given, SHARES, Shares.UNTIMED), given.contains(BY_DRAW_KIND), numbersOf(given));
        }

        /** Whether {@code argument} is one of them, rather than the loadout's. */
        static boolean holds(String argument) {
            return argument.equals(PROFILED) || argument.equals(BY_DRAW_KIND) || argument.startsWith(NUMBERS)
                    || OBSERVED.containsKey(argument) || SHARES.containsKey(argument);
        }

        private static <E extends Enum<E>> E strongest(List<String> given, Map<String, E> named, E none) {
            return given.stream().filter(named::containsKey).map(named::get).reduce(none,
                    (one, other) -> one.compareTo(other) >= 0 ? one : other);
        }

        /** The damage numbers' mode the board is loaded with: Off unless {@code numbers=} names another. */
        private static DamageNumberMode numbersOf(List<String> given) {
            return given.stream().filter(arg -> arg.startsWith(NUMBERS)).findFirst()
                    .map(arg -> DamageNumberMode.named(arg.substring(NUMBERS.length()))
                            .orElseThrow(() -> new IllegalArgumentException("No damage number mode " + arg
                                    + "; one of " + Arrays.toString(DamageNumberMode.values()))))
                    .orElse(DamageNumberMode.OFF);
        }
    }

    /** What the frames of one kind took: to build, and those painted to paint. */
    private static final class FrameSamples {

        private final PassSamples builds = new PassSamples();
        private final PassSamples bytes = new PassSamples();
        private final PassSamples paints = new PassSamples();
        private final PassSamples largeWindowPaints = new PassSamples();
        private final Map<PaintFamily, PassSamples> families = Arrays.stream(PaintFamily.values()).collect(Collectors
                .toMap(Function.identity(), _ -> new PassSamples(), (one, _) -> one, () -> new EnumMap<>(PaintFamily.class)));
        private final DrawKindReport drawKinds = new DrawKindReport();

        private void endPass() {
            List.of(this.builds, this.bytes, this.paints, this.largeWindowPaints).forEach(PassSamples::endPass);
            this.families.values().forEach(PassSamples::endPass);
        }
    }

    /** What the passes of a run came to. */
    private static final class Measured {

        private final PassSamples ticks = new PassSamples();
        private final FrameSamples played = new FrameSamples();
        /** The frames of the game held still by a boss's turn. */
        private final FrameSamples held = new FrameSamples();
        private final GameProof game = new GameProof();
        private int heldBeforePass;
        private int plays;
        private int towers;
        private int peakEnemies;
        private int peakZones;
        private int peakHexed;
        private int peakNumbers;

        private boolean mayHoldMore() {
            return this.held.builds.count() - this.heldBeforePass < HELD_FRAMES_PER_PASS;
        }

        private void notePeaks(GameEngine engine, BoardRenderer renderer) {
            this.peakEnemies = Math.max(this.peakEnemies, engine.getGameWorld().enemies().aliveCount());
            this.peakNumbers = Math.max(this.peakNumbers, renderer.damageNumbers().onScreen());
            this.peakZones = Math.max(this.peakZones, engine.getGameWorld().zones().zones().size());
            this.peakHexed = Math.max(this.peakHexed, (int) Arrays.stream(engine.getGameWorld().enemies().getEnemies())
                    .filter(enemy -> enemy.activeEffectKinds().stream()
                            .anyMatch(kind -> kind.category() == EffectCategory.HEX))
                    .count());
        }

        private void endPass() {
            this.ticks.endPass();
            this.played.endPass();
            this.held.endPass();
            this.game.endPass();
            this.heldBeforePass = this.held.builds.count();
        }
    }
}
