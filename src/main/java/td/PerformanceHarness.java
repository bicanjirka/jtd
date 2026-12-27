package td;

import ch.qos.logback.classic.Level;
import td.effect.EffectCategory;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyObservation;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.ui.board.BoardRenderer;
import td.ui.enemy.TurnLengths;
import td.ui.hud.BoardZoom;
import td.ui.hud.DrawKindPaintClock;
import td.ui.hud.DrawKindReport;
import td.ui.hud.FamilyPaintClock;
import td.ui.hud.FramePaintTimer;
import td.ui.hud.PanelPulseReport;
import td.ui.hud.PanelPulseTimer;
import td.ui.number.DamageNumberMode;
import td.ui.render.PaintFamily;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Headless performance run: builds the board {@link HarnessLoadout} names, plays what it says against it several times
 * over, and reports tick time, frame-build time and allocation per frame, and paints every twentieth frame it builds on
 * the event dispatch thread, as the live board would, to time the paint. Each measured pass plays the same seeded game,
 * so its passes differ only by what else the machine does: a figure is judged by the median of the passes' p99, printed
 * with their spread. A tool run on demand, not a test. A frame build is timed as the whole {@link RenderPulse} it is part
 * of, the sound scene with it; of a frame in play the scene is then built once more, for rows of its own.
 * <p>
 * Every few ticks, about as often as the live game's render pulse comes at super-fast speed, it times a pulse of the side
 * panels on the event dispatch thread and the paint of them ({@link PanelPulseTimer}), with a tower of each type and
 * then an enemy selected in turn. A pass holds too few of their slowest for its own p99, so theirs is that of every
 * pulse of the run. {@code --pulses} prints their time by how each showed the Info pane's sheet, and the slowest.
 * <p>
 * A plain run is brief: it paints at 2x only, and its {@link HarnessVerdict} sends what comes near a limit to
 * {@code --full}, which plays the same board and rounds for longer and paints at 1x too. {@code --store} keeps a run as
 * the {@link HarnessBase} that later runs of the same loadout are read beside.
 * <p>
 * While a boss's turn holds the game still, its frames are built as the live loop builds them and reported on rows of
 * their own ("Held") against the same budget: they come at the pace of the screen and not of the ticks, and would
 * outweigh the play's beside them. Nothing is measured before the towers have landed. The report names the nodes no
 * tower of the board has, of whose looks the run says nothing, the {@link GameProof} of what was played, and what the
 * judged painters keep of the enemies' bodies: how many pictures and pixels, how many they dropped, how often a stand-in
 * answered for one not kept yet.
 * <p>
 * Further flags, with any loadout: {@code observe=one} keeps one enemy observed and {@code observe=all} every enemy, each
 * writing its trace to the log as the dev panel's Observe does. Only unobserved play must keep the budget: an observed
 * run shows what a trace costs. {@code --jfr} records the measured passes with Flight Recorder and prints where the time
 * and allocations go. {@code numbers=auto} or {@code numbers=all} loads the board with damage numbers in that mode, and
 * the report gives the most that were on screen at once. {@code --shares} paints each painted frame once more at 2x,
 * timed family by family, and {@code --draws} once more, timed by the kind of draw, and prints where an ordinary frame
 * and the slowest ones went. The judged paints are not timed inside, so these clocks cost them nothing.
 * <p>
 * It exits with {@value #EXIT_OVER_BUDGET} when the code is over its budget or slower than the base, and with
 * {@value #EXIT_MACHINE_SLOW} and no verdict when the machine reads slow before the passes or after them. The limits are
 * never scaled by the reading. An argument it does not know stops it before anything is measured.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class PerformanceHarness {

    private static final double NANOS_PER_MILLI = 1_000_000.0;
    private static final int BYTES_PER_KB = 1024;
    private static final double PERCENT = 100.0;
    // A tick decides the game and comes every 3 ms at super-fast speed. The game-loop thread builds one frame in each
    // 60 fps frame beside those ticks, and the build budget keeps it under half busy.
    private static final double TICK_P99_BUDGET_MILLIS = 1.0;
    private static final double FRAME_P99_BUDGET_MILLIS = 2.0;
    // Still young garbage at 60 frames a second.
    private static final long FRAME_ALLOC_P99_BUDGET_KB = 1024;
    // At 1x the paint leaves the rest of a 60 fps frame to Swing and the panels.
    private static final double PAINT_P99_BUDGET_MILLIS = 12.0;
    // At 2x, what a large window shows, the typical frame leaves half of a 60 fps frame free, and the worst fits in two:
    // in a live window the typical paint takes as long as here, the slowest up to a third longer.
    private static final BoardZoom LARGE_WINDOW_ZOOM = new BoardZoom(2);
    private static final double LARGE_WINDOW_PAINT_P50_BUDGET_MILLIS = 8.0;
    private static final double LARGE_WINDOW_PAINT_P99_BUDGET_MILLIS = 24.0;
    // The event thread has both to do beside the board's paint, so together they fit in what a typical one leaves free.
    private static final double PANEL_REFRESH_P99_BUDGET_MILLIS = 2.0;
    private static final double PANEL_PAINT_P99_BUDGET_MILLIS = 6.0;
    // Painting is slower than building, and the run's length is the paint's; a pass's p99 still rests on several of its
    // slowest painted frames.
    private static final int PAINT_EVERY = 20;
    // A render pulse sees as much of the game change as the ticks of one 60 fps frame at super-fast speed.
    private static final int PULSE_EVERY = 6;
    // Each selection stays for several painted frames, and a play comes to every tower type and the enemy.
    private static final int TICKS_PER_SELECTION = 10 * PAINT_EVERY;
    private static final List<OptionalDouble> NO_LIMITS = List.of(OptionalDouble.empty(), OptionalDouble.empty());
    private static final double SECONDS_PER_HELD_FRAME = 1.0 / 60;
    // Every held frame is painted, for a turn shows each thing once; but a turn as long as a play is no turn.
    private static final int HELD_FRAMES_PER_PASS = HarnessSpan.TICKS_PER_PLAY / PAINT_EVERY;
    // What a pulse is told of the game it shows.
    private static final int GAME = 0;
    private static final double NORMAL_SPEED = 1;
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
    private final PanelPulseTimer panels = new PanelPulseTimer();
    private final HarnessLoadout loadout;
    private final Flags flags;
    private final Measured measured = new Measured();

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
        MachineSpeedProbe.Reading before = MeasuringRun.settled(
                MeasuringRun.begin(PerformanceHarness.class, Level.WARN, System.out::println), System.out::println);
        if (before.tooSlow()) {
            System.out.println(HarnessVerdict.noneAt(before));
            System.exit(EXIT_MACHINE_SLOW);
        }
        HarnessLoadout loadout = HarnessLoadout.of(Arrays.stream(args).filter(arg -> !Flags.holds(arg)).toList());
        PerformanceHarness harness = new PerformanceHarness(loadout, flags);
        Optional<ProfileRecording> recording = FramePaintTimer.keepingTheEventThread(harness::playPasses);
        MachineSpeedProbe.Reading after = MeasuringRun.readSpeed("after", System.out::println);
        MachineSpeedProbe.Reading slowest = after.nanos() > before.nanos() ? after : before;
        HarnessVerdict.Outcome outcome = harness.report(slowest);
        recording.ifPresent(ProfileRecording::stopAndReport);
        switch (outcome) {
            case WITHIN, CLOSE -> {
                // Nothing for a script to stop at.
            }
            case SLOWER, OVER -> System.exit(EXIT_OVER_BUDGET);
            case NO_VERDICT -> System.exit(EXIT_MACHINE_SLOW);
        }
    }

    /** Plays the warm-up and the measured passes; the recording of the measured ones, if profiled. */
    private Optional<ProfileRecording> playPasses() {
        this.playPass(this.loadout.span().warmUpPlays(), new Measured());
        Optional<ProfileRecording> recording = this.flags.profiled() ? Optional.of(ProfileRecording.started()) : Optional.empty();
        for (int pass = 0; pass < HarnessSpan.passes(this.flags.full()); pass++) {
            this.playPass(this.loadout.span().playsPerPass(this.flags.full()), this.measured);
        }
        return recording;
    }

    private void playPass(int plays, Measured into) {
        int played = 0;
        for (int play = 0; play < plays; play++) {
            played += this.play(played, into);
            into.plays++;
        }
        into.endPass();
    }

    /** Plays the loadout once, {@code before} ticks into the pass; how many ticks it took. */
    private int play(int before, Measured measured) {
        GameEngine engine = HarnessLoadout.newGame();
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, Optional::empty, List::of, engine::getCurrentWaveIndex);
        renderer.damageNumbers().setMode(this.flags.numbers());
        RenderPulse<RenderFrame> pulse = new RenderPulse<>(engine, renderer::buildFrame, RenderFrame::boardShow, TurnLengths::seconds);
        HarnessPlay play = this.loadout.begin(engine);
        this.panels.begin(engine.getGameWorld());
        measured.towers = engine.getTowers().size();
        measured.lacking = HarnessBoard.nodesLacking(engine);

        Standstill standstill = new Standstill(engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
        double clock = 0;
        int tick = 0;
        while (tick < HarnessSpan.TICKS_PER_PLAY && !play.isOver()) {
            play.send();
            this.watch(engine);
            boolean another = tick % TICKS_PER_SELECTION == 0;
            Optional<Tower> selected = another ? selectNext(engine, tick / TICKS_PER_SELECTION) : Optional.empty();
            tick++;
            int time = HarnessLoadout.LANDED_AT + tick;
            clock += 1.0 / TickRate.TICKS_PER_SECOND;
            long start = System.nanoTime();
            engine.doTick(time);
            measured.ticks.add(System.nanoTime() - start);
            standstill.advance(clock);
            RenderFrame frame = this.build(pulse, time, clock, measured.played);
            this.buildSceneAgain(pulse, frame, time, measured);
            if (another) {
                this.panels.select(selected, frame);
            }
            if ((before + tick) % PAINT_EVERY == 0) {
                this.paint(frame, tick, measured.plays, measured.played);
            }
            if ((before + tick) % PULSE_EVERY == 0) {
                PanelPulseTimer.Taken taken = this.panels.pulse(frame);
                measured.panelRefreshes.add(taken.refresh());
                measured.panelPaints.add(taken.paint());
                measured.pulses.add(measured.plays + 1, tick, taken);
            }
            measured.notePeaks(engine, renderer);
            while (standstill.isOn() && measured.mayHoldMore()) {
                clock += SECONDS_PER_HELD_FRAME;
                standstill.advance(clock);
                this.paint(this.build(pulse, time, clock, measured.held), tick, measured.plays, measured.held);
            }
        }
        measured.game.endPlay(engine, tick);
        return tick;
    }

    /** Selects the first tower of each type in turn, then none, which leaves the info pane to the selected enemy. */
    private static Optional<Tower> selectNext(GameEngine engine, int turn) {
        Map<TowerFactory.Type, Tower> firsts = new LinkedHashMap<>();
        engine.getTowers().forEach(tower -> firsts.putIfAbsent(tower.getType(), tower));
        Optional<Tower> next = firsts.values().stream().skip(turn % (firsts.size() + 1)).findFirst();
        engine.unSelectTower();
        next.ifPresent(tower -> engine.mouseClicked(tower.getX(), tower.getY()));
        return next;
    }

    /** The frame of a whole render pulse, timed with all else a pulse does. */
    private RenderFrame build(RenderPulse<RenderFrame> pulse, int time, double clock, FrameSamples into) {
        long bytesBefore = this.threads.getCurrentThreadAllocatedBytes();
        long start = System.nanoTime();
        RenderFrame frame = pulse.run(GAME, time, 0.5, clock, NORMAL_SPEED).frame();
        into.builds.add(System.nanoTime() - start);
        into.bytes.add(this.threads.getCurrentThreadAllocatedBytes() - bytesBefore);
        return frame;
    }

    /** Times the sound scene of {@code frame} apart from the pulse that built both, which it leaves as it was. */
    private void buildSceneAgain(RenderPulse<RenderFrame> pulse, RenderFrame frame, int time, Measured into) {
        long bytesBefore = this.threads.getCurrentThreadAllocatedBytes();
        long start = System.nanoTime();
        pulse.sceneOf(frame, GAME, time, NORMAL_SPEED);
        into.scenes.add(System.nanoTime() - start);
        into.sceneBytes.add(this.threads.getCurrentThreadAllocatedBytes() - bytesBefore);
    }

    /** Paints {@code frame}, built at {@code tick} of a play that follows {@code playsBefore} others. */
    private void paint(RenderFrame frame, int tick, int playsBefore, FrameSamples into) {
        if (this.flags.full()) {
            into.paints.add(this.painter.paint(frame));
        }
        into.largeWindowPaints.add(this.largeWindowPainter.paint(frame));
        if (this.flags.byFamily()) {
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

    /** Prints the report and what it comes to. */
    private HarnessVerdict.Outcome report(MachineSpeedProbe.Reading machine) {
        String kind = this.loadout.name() + (this.flags.full() ? ", full" : "")
                + (this.flags.numbers() == DamageNumberMode.OFF ? "" : ", numbers " + this.flags.numbers().word());
        Optional<HarnessBase> base = this.flags.stored() ? Optional.empty() : HarnessBase.stored(kind);
        System.out.println("=== Performance: " + this.loadout.level().name() + ", " + kind + " ===");
        System.out.println("Towers: " + this.measured.towers + ", peak alive enemies: " + this.measured.peakEnemies + ", peak zones: "
                + this.measured.peakZones + ", peak hexed: " + this.measured.peakHexed + ", measured ticks: "
                + this.measured.ticks.count() + ", plays: " + this.measured.plays + ", painted: "
                + this.measured.played.largeWindowPaints.count() + ", held frames: " + this.measured.held.builds.count() + ", observed: "
                + this.flags.observed().name().toLowerCase(Locale.ROOT) + ", peak numbers: " + this.measured.peakNumbers);
        List<HarnessFigure> figures = new ArrayList<>();
        this.row("Tick", HarnessFigure.Kind.CODE, this.measured.ticks, List.of(OptionalDouble.empty(), OptionalDouble.of(TICK_P99_BUDGET_MILLIS)),
                base).ifPresent(figures::addAll);
        figures.addAll(this.rows(List.of("Frame build", "Frame alloc", "Paint (1x)", "Paint (2x)"), this.measured.played, base));
        this.row("Sound scene", HarnessFigure.Kind.CODE, this.measured.scenes, NO_LIMITS, base).ifPresent(figures::addAll);
        this.row("Scene alloc", HarnessFigure.Kind.MEMORY, this.measured.sceneBytes, NO_LIMITS, base).ifPresent(figures::addAll);
        figures.addAll(this.rows(List.of("Held build", "Held alloc", "Held (1x)", "Held (2x)"), this.measured.held, base));
        this.row("Panel pulse", HarnessFigure.Kind.CODE, this.measured.panelRefreshes,
                List.of(OptionalDouble.empty(), OptionalDouble.of(PANEL_REFRESH_P99_BUDGET_MILLIS)), base).ifPresent(figures::addAll);
        this.row("Panel paint", HarnessFigure.Kind.PAINT, this.measured.panelPaints,
                List.of(OptionalDouble.empty(), OptionalDouble.of(PANEL_PAINT_P99_BUDGET_MILLIS)), base).ifPresent(figures::addAll);
        this.measured.played.drawKinds.lines("Paint (2x)").forEach(System.out::println);
        this.measured.held.drawKinds.lines("Held (2x)").forEach(System.out::println);
        if (this.flags.byPulse()) {
            this.measured.pulses.lines().forEach(System.out::println);
        }
        System.out.println("Enemy bodies kept (2x), since the run began: " + this.largeWindowPainter.enemyBodiesKept().describe());
        if (this.flags.full()) {
            System.out.println("Enemy bodies kept (1x), since the run began: " + this.painter.enemyBodiesKept().describe());
        }
        System.out.println(this.measured.game.describe() + base.map(earlier -> earlier.game().equals(this.measured.game.describe())
                ? ", as the base" : "; the base played another (" + earlier.game() + "), so what differs may be the game").orElse(""));
        if (!this.measured.lacking.isEmpty()) {
            System.out.println("Not on this board, so this says nothing of how they look: " + String.join(", ", this.measured.lacking)
                    + " (pick=<node id> puts one there)");
        }
        HarnessVerdict verdict = HarnessVerdict.of(figures, new HarnessVerdict.Conditions(this.flags.full(), machine), base);
        if (this.flags.stored()) {
            System.out.println(machine.steady() ? "Stored as the base: " + HarnessBase.of(machine.nanos(),
                    this.measured.game.describe(), figures).storeFor(kind) : "Not stored: what a slow machine measured is no base.");
        }
        verdict.lines().forEach(System.out::println);
        return verdict.outcome();
    }

    private List<HarnessFigure> rows(List<String> names, FrameSamples frames, Optional<HarnessBase> base) {
        List<HarnessFigure> figures = new ArrayList<>();
        OptionalDouble none = OptionalDouble.empty();
        this.row(names.get(0), HarnessFigure.Kind.CODE, frames.builds, List.of(none, OptionalDouble.of(FRAME_P99_BUDGET_MILLIS)), base)
                .ifPresent(figures::addAll);
        this.row(names.get(1), HarnessFigure.Kind.MEMORY, frames.bytes, List.of(none, OptionalDouble.of(FRAME_ALLOC_P99_BUDGET_KB)), base)
                .ifPresent(figures::addAll);
        this.row(names.get(2), HarnessFigure.Kind.PAINT, frames.paints, List.of(none, OptionalDouble.of(PAINT_P99_BUDGET_MILLIS)), base)
                .ifPresent(figures::addAll);
        this.row(names.get(3), HarnessFigure.Kind.PAINT, frames.largeWindowPaints,
                List.of(OptionalDouble.of(LARGE_WINDOW_PAINT_P50_BUDGET_MILLIS), OptionalDouble.of(LARGE_WINDOW_PAINT_P99_BUDGET_MILLIS)),
                base).ifPresent(figures::addAll);
        if (this.flags.byFamily() && frames.builds.count() > 0) {
            System.out.println(names.get(3) + " by family, p50 and p99 in ms: " + frames.families.entrySet().stream()
                    .map(entry -> String.format(Locale.ROOT, "%s %.2f %.2f", label(entry.getKey()),
                            entry.getValue().summary().p50() / NANOS_PER_MILLI, entry.getValue().summary().p99() / NANOS_PER_MILLI))
                    .collect(Collectors.joining(" | ")));
        }
        return figures;
    }

    /**
     * Prints what {@code samples} come to and gives the p50 of every sample and the median of the passes' p99, with
     * {@code limits} in that order; nothing if none was taken.
     */
    private Optional<List<HarnessFigure>> row(String name, HarnessFigure.Kind kind, PassSamples samples, List<OptionalDouble> limits,
                                              Optional<HarnessBase> base) {
        if (samples.count() == 0) {
            return Optional.empty();
        }
        PassSamples.Summary taken = samples.summary();
        double unit = kind == HarnessFigure.Kind.MEMORY ? BYTES_PER_KB : NANOS_PER_MILLI;
        String word = kind == HarnessFigure.Kind.MEMORY ? "KB" : "ms";
        HarnessFigure typical = HarnessFigure.of(name, HarnessFigure.Statistic.P50, kind, taken, unit)
                .within(this.loadout.judged() == HarnessLoadout.Judged.ALL ? limits.get(0) : OptionalDouble.empty());
        HarnessFigure worst = HarnessFigure.of(name, HarnessFigure.Statistic.P99, kind, taken, unit)
                .within(this.loadout.judged() == HarnessLoadout.Judged.NONE ? OptionalDouble.empty() : limits.get(1));
        System.out.printf(Locale.ROOT, "%-12s p50 %8.3f %s%s  p99 %8.3f %s%s (passes %.3f-%.3f)  max %8.3f %s%n", name,
                typical.value(), word, beside(typical, base), worst.value(), word, beside(worst, base),
                taken.passes().p99s().getFirst() / unit, taken.passes().p99s().getLast() / unit, taken.max() / unit, word);
        return Optional.of(List.of(typical, worst));
    }

    /** How {@code figure} stands to its limit and to the base, as far as it has them. */
    private static String beside(HarnessFigure figure, Optional<HarnessBase> base) {
        List<String> notes = new ArrayList<>();
        figure.limit().ifPresent(limit -> notes.add(String.format(Locale.ROOT, "%.0f %% of %.0f", PERCENT * figure.ofLimit(), limit)));
        base.ifPresent(earlier -> earlier.timesOf(figure)
                .ifPresentOrElse(times -> notes.add(String.format(Locale.ROOT, "%+.0f %% on the base", PERCENT * (times - 1))),
                        () -> notes.add("the base has no such figure")));
        return notes.isEmpty() ? "" : " (" + String.join(", ", notes) + ")";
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

    private enum Observed {
        NONE, ONE, ALL
    }

    /** What a run measures beside its loadout, for how long, and whether it is kept as the base. */
    private record Flags(Set<String> switches, Observed observed, DamageNumberMode numbers) {

        private static final String FULL = "--full";
        private static final String STORED = "--store";
        private static final String PROFILED = "--jfr";
        private static final String BY_FAMILY = "--shares";
        private static final String BY_DRAW_KIND = "--draws";
        private static final String BY_PULSE = "--pulses";
        private static final Set<String> SWITCHES = Set.of(FULL, STORED, PROFILED, BY_FAMILY, BY_DRAW_KIND, BY_PULSE);
        private static final String NUMBERS = "numbers=";
        private static final Map<String, Observed> OBSERVED = Map.of("observe=one", Observed.ONE, "observe=all", Observed.ALL);

        static Flags of(List<String> given) {
            return new Flags(given.stream().filter(SWITCHES::contains).collect(Collectors.toUnmodifiableSet()),
                    given.stream().filter(OBSERVED::containsKey).map(OBSERVED::get).max(Comparator.naturalOrder())
                            .orElse(Observed.NONE), numbersOf(given));
        }

        /** Whether {@code argument} is one of them, rather than the loadout's. */
        static boolean holds(String argument) {
            return SWITCHES.contains(argument) || argument.startsWith(NUMBERS) || OBSERVED.containsKey(argument);
        }

        boolean full() {
            return this.switches.contains(FULL);
        }

        boolean stored() {
            return this.switches.contains(STORED);
        }

        boolean profiled() {
            return this.switches.contains(PROFILED);
        }

        boolean byFamily() {
            return this.switches.contains(BY_FAMILY);
        }

        boolean byDrawKind() {
            return this.switches.contains(BY_DRAW_KIND);
        }

        boolean byPulse() {
            return this.switches.contains(BY_PULSE);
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

        private final PassSamples builds = PassSamples.byPass();
        private final PassSamples bytes = PassSamples.byPass();
        private final PassSamples paints = PassSamples.byPass();
        private final PassSamples largeWindowPaints = PassSamples.byPass();
        private final Map<PaintFamily, PassSamples> families = Arrays.stream(PaintFamily.values()).collect(Collectors
                .toMap(Function.identity(), _ -> PassSamples.byPass(), (one, _) -> one, () -> new EnumMap<>(PaintFamily.class)));
        private final DrawKindReport drawKinds = new DrawKindReport();

        private void endPass() {
            List.of(this.builds, this.bytes, this.paints, this.largeWindowPaints).forEach(PassSamples::endPass);
            this.families.values().forEach(PassSamples::endPass);
        }
    }

    /** What the passes of a run came to. */
    private static final class Measured {

        private final PassSamples ticks = PassSamples.byPass();
        private final FrameSamples played = new FrameSamples();
        /** The sound scenes of the played frames, each built once more. */
        private final PassSamples scenes = PassSamples.byPass();
        private final PassSamples sceneBytes = PassSamples.byPass();
        /** The frames of the game held still by a boss's turn. */
        private final FrameSamples held = new FrameSamples();
        // A pass holds too few of their slowest pulses for its own p99 to stand still from run to run.
        private final PassSamples panelRefreshes = PassSamples.pooled();
        private final PassSamples panelPaints = PassSamples.pooled();
        private final PanelPulseReport pulses = new PanelPulseReport();
        private final GameProof game = new GameProof();
        private int heldBeforePass;
        private int plays;
        private int towers;
        private List<String> lacking = List.of();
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
            this.scenes.endPass();
            this.sceneBytes.endPass();
            this.panelRefreshes.endPass();
            this.panelPaints.endPass();
            this.played.endPass();
            this.held.endPass();
            this.game.endPass();
            this.heldBeforePass = this.held.builds.count();
        }
    }
}
