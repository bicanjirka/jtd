package td;

import td.cell.CellGrid;
import td.dev.DevControls;
import td.economy.EconomyDelta;
import td.effect.EffectCategory;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.EnemyObservation;
import td.enemy.Rank;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.ui.board.BoardRenderer;
import td.ui.hud.BoardZoom;
import td.ui.hud.FramePaintTimer;
import td.ui.number.DamageNumberMode;
import td.ui.render.PaintFamily;
import td.ui.render.RenderFrame;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.wave.Wave;
import td.world.GameHost;
import td.world.LoadedLevel;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Headless performance run: fills every buildable cell of the built-in level with the most of them with towers,
 * plays it to the end several times, and reports tick time, frame-build time and allocation per
 * frame, and paints every twentieth frame it builds at 1x and again at 2x on the event dispatch thread, as the live board
 * would, to time the paint. Each measured pass plays the same seeded game, so its passes differ only by what else the machine does:
 * a figure is judged by the median of the passes' p99, printed with their spread. A tool run on demand, not a test. The argument {@code zones} fills the board with only the
 * towers that leave ground zones, each with the upgrades that make the most of them; {@code beacons} fills it with
 * Beacons among the towers they light, each Beacon with every node; {@code hexes} fills it with Hexers casting every
 * hex among towers that burn and shoot; {@code only=<TYPE>} fills it with one tower type, each with every node;
 * {@code boss=<id>} plays, on the first built-in level whose script sends the enemy of that id as a Boss, only its round
 * against one of every tower on every buildable cell, so each pass is that boss's fight with its round's escort; a boss
 * no level sends comes alone on the level with the most buildable cells, sent as the dev panel's {@code boss <id>} is;
 * {@code nukes} fills it with Mortars that fire Barrages and fuse Heavies into Nukes; {@code observe=one}
 * keeps one enemy observed and {@code observe=all} every enemy, each writing its trace to the log as the
 * dev panel's Observe does. Only unobserved play must keep the budget: an observed run shows what a trace costs.
 * {@code --jfr} records the measured passes with Flight Recorder and prints where the time and allocations go.
 * <p>
 * {@code numbers=auto} or {@code numbers=all} loads the board with damage numbers in that mode, and the report gives the
 * most that were on screen at once.
 * <p>
 * {@code --shares} paints each painted frame a third time at 2x, timed family by family, and reports each family's p99
 * against its share of the 2x budget. The gated paints are not timed inside, so the third pass's clock costs them
 * nothing. {@code --gate-shares} does the same and fails the run on a family over its share.
 * <p>
 * Before the passes and after them it times {@link MachineSpeedProbe}'s loop; a machine reading slow refuses a verdict
 * and exits with {@value #EXIT_MACHINE_SLOW} rather than {@value #EXIT_OVER_BUDGET}, so a slow run is run again, not
 * judged. The gates are never scaled by the reading.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class PerformanceHarness {

    private static final long RANDOM_SEED = 20260917L;
    private static final int TICKS_PER_PASS = 20_000;
    // The first pass runs mostly interpreted; it would measure the JIT, not the game.
    private static final int WARM_UP_PASSES = 1;
    private static final int MEASURED_PASSES = 5;
    private static final int GRANTED_CREDITS = 10_000_000;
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
    // Painting is slower than building, and the run's length is the paint's; a pass's p99 still rests on its ten
    // slowest painted frames.
    private static final int PAINT_EVERY = 20;
    private static final int EXIT_OVER_BUDGET = 1;
    private static final int EXIT_MACHINE_SLOW = 2;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    // Each painter keeps its pictures from pass to pass, as the game's one painter keeps them through a session.
    private final FramePaintTimer painter = FramePaintTimer.whole(BoardZoom.natural());
    private final FramePaintTimer largeWindowPainter = FramePaintTimer.whole(LARGE_WINDOW_ZOOM);
    private final FramePaintTimer familyPainter = FramePaintTimer.byFamily(LARGE_WINDOW_ZOOM);
    private final long[] tickNanos = new long[TICKS_PER_PASS * MEASURED_PASSES];
    private final long[] frameNanos = new long[TICKS_PER_PASS * MEASURED_PASSES];
    private final long[] frameBytes = new long[TICKS_PER_PASS * MEASURED_PASSES];
    private final long[] paintNanos = new long[TICKS_PER_PASS * MEASURED_PASSES / PAINT_EVERY];
    private final long[] largeWindowPaintNanos = new long[TICKS_PER_PASS * MEASURED_PASSES / PAINT_EVERY];
    private final Map<PaintFamily, long[]> familyPaintNanos = Arrays.stream(PaintFamily.values())
            .collect(Collectors.toMap(family -> family, _ -> new long[TICKS_PER_PASS * MEASURED_PASSES / PAINT_EVERY],
                    (first, _) -> first, () -> new EnumMap<>(PaintFamily.class)));
    private final int[] measuredEnds = new int[MEASURED_PASSES];
    private final int[] paintedEnds = new int[MEASURED_PASSES];
    private int painted = 0;
    private int measured = 0;
    private int passesMeasured = 0;
    private final Loadout loadout;
    private final Optional<BossRound> boss;
    private final Observed observed;
    private final boolean profiled;
    private final Shares shares;
    private final DamageNumberMode numbers;
    private int peakEnemies = 0;
    private int peakZones = 0;
    private int peakHexed = 0;
    private int towerCount = 0;
    private int peakNumbers = 0;

    private static final List<TowerFactory.Type> ZONE_TOWERS = List.of(TowerFactory.Type.MORTAR);
    private static final List<TowerFactory.Type> BEACON_TOWERS = List.of(TowerFactory.Type.BEACON, TowerFactory.Type.SNIPER,
            TowerFactory.Type.BURST, TowerFactory.Type.MORTAR);
    private static final List<TowerFactory.Type> HEX_TOWERS = List.of(TowerFactory.Type.BURST, TowerFactory.Type.SCORCHER,
            TowerFactory.Type.BURST, TowerFactory.Type.SNIPER, TowerFactory.Type.BURST, TowerFactory.Type.MORTAR);
    // Barrage, Napalm and Flare for the Mortar.
    private static final Set<String> ZONE_UPGRADES = Set.of("mortar.barrage", "mortar.napalm", "mortar.flare");
    // Every hex, two at a cast, and jumping on as their carriers die.
    private static final Set<String> HEX_UPGRADES = Set.of("burst.hex_of_doom", "burst.hex_of_blight",
            "burst.hex_of_backlash", "burst.twin_hex", "burst.contagion");
    // Barrages of shells, Heavies drawn often, and Heavies fused into Nukes.
    private static final Set<String> NUKE_UPGRADES = Set.of("mortar.barrage", "mortar.big_bore", "mortar.heavy_rack",
            "mortar.fusion");
    private static final String ONLY = "only=";
    private static final String BOSS = "boss=";
    private static final String NUMBERS = "numbers=";

    private PerformanceHarness(Loadout loadout, Optional<BossRound> boss, Observed observed, boolean profiled, Shares shares,
            DamageNumberMode numbers) {
        this.loadout = loadout;
        this.boss = boss;
        this.observed = observed;
        this.profiled = profiled;
        this.shares = shares;
        this.numbers = numbers;
    }

    public static void main(String[] args) {
        List<String> given = List.of(args);
        Observed observed = given.contains("observe=all") ? Observed.ALL
                : given.contains("observe=one") ? Observed.ONE : Observed.NONE;
        if (observed != Observed.NONE) {
            // Before anything touches SLF4J, so the traces go to a log of their own rather than a session's.
            System.setProperty("jtd.logTimestamp", "harness");
        }
        if (machineReadsSlow("before")) {
            refuseVerdict();
        }
        Optional<BossRound> boss = BossRound.of(given);
        LevelDefinition level = boss.isPresent() ? boss.get().level() : mostBuildable();
        Loadout loadout = boss.isPresent() ? Loadout.everyTower() : Loadout.of(given);
        boolean ok = new PerformanceHarness(loadout, boss, observed, given.contains("--jfr"), Shares.of(given),
                numbersOf(given)).run(level);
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
        System.out.println("NO VERDICT: the machine reads slow; run again when it is not (after a change of machine,"
                + " delete " + MachineSpeedProbe.bestFile() + ")");
        System.exit(EXIT_MACHINE_SLOW);
    }

    /** Plays the passes, prints the report and returns whether every p99 is within budget. */
    public boolean run(LevelDefinition level) {
        Optional<ProfileRecording> recording = FramePaintTimer.keepingTheEventThread(() -> this.playPasses(level));

        System.out.println("=== Performance report: " + level.name() + " ===");
        String fight = this.boss.map(asked -> ", boss " + asked.id() + asked.round().stream()
                .mapToObj(round -> " in round " + (round + 1)).findFirst().orElse(" sent alone")).orElse("");
        System.out.println("Loadout: " + this.loadout.name() + fight + ", towers: " + this.towerCount + ", peak alive enemies: " + this.peakEnemies
                + ", peak zones: " + this.peakZones + ", peak hexed: " + this.peakHexed + ", measured ticks: " + this.measured + ", observed: "
                + this.observed.name().toLowerCase(Locale.ROOT) + ", numbers: " + this.numbers.word() + ", peak numbers: "
                + this.peakNumbers);
        boolean tickOk = printMillis("Tick", this.tickNanos, this.measuredEnds, TICK_P99_BUDGET_MILLIS);
        boolean frameOk = printMillis("Frame build", this.frameNanos, this.measuredEnds, FRAME_P99_BUDGET_MILLIS);
        long[] passKb = Arrays.stream(passP99s(this.frameBytes, this.measuredEnds)).map(b -> b / BYTES_PER_KB).toArray();
        long[] bytes = Arrays.copyOf(this.frameBytes, this.measured);
        Arrays.sort(bytes);
        long allocP99Kb = median(passKb);
        boolean allocOk = allocP99Kb <= FRAME_ALLOC_P99_BUDGET_KB;
        System.out.printf(Locale.ROOT, "%-13s p50 %6d KB  p99 %6d KB (passes %d-%d)  max %6d KB  budget p99 %d KB %s%n",
                "Frame alloc", percentile(bytes, 0.50) / BYTES_PER_KB, allocP99Kb, passKb[0], passKb[passKb.length - 1],
                bytes[bytes.length - 1] / BYTES_PER_KB, FRAME_ALLOC_P99_BUDGET_KB, verdict(allocOk));
        boolean paintOk = printMillis("Paint (1x)", this.paintNanos, this.paintedEnds, PAINT_P99_BUDGET_MILLIS);
        boolean largeWindowPaintOk = printMillis("Paint (2x)", this.largeWindowPaintNanos, this.paintedEnds,
                LARGE_WINDOW_PAINT_P99_BUDGET_MILLIS);
        boolean sharesOk = this.shares == Shares.UNTIMED || this.printFamilies();
        recording.ifPresent(ProfileRecording::stopAndReport);
        return tickOk && frameOk && allocOk && paintOk && largeWindowPaintOk && (sharesOk || this.shares != Shares.GATED);
    }

    /** Plays the warm-up and the measured passes; the recording of the measured ones, if profiled. */
    private Optional<ProfileRecording> playPasses(LevelDefinition level) {
        for (int pass = 0; pass < WARM_UP_PASSES; pass++) {
            this.playPass(level, false);
        }
        Optional<ProfileRecording> recording = this.profiled ? Optional.of(ProfileRecording.started()) : Optional.empty();
        for (int pass = 0; pass < MEASURED_PASSES; pass++) {
            this.playPass(level, true);
        }
        return recording;
    }

    private void playPass(LevelDefinition level, boolean record) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(RANDOM_SEED));
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, List::of, engine::getCurrentWaveIndex);
        renderer.damageNumbers().setMode(this.numbers);
        engine.loadLevel(level);
        engine.getGameWorld().economy().apply(EconomyDelta.credits(GRANTED_CREDITS));
        this.towerCount = fillBoard(engine, this.loadout.towers());
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        // A Boss that gets through ends the level, so a pass that lost lives would stop short of the late rounds.
        engine.getGameWorld().playtestRules().setLivesUnlimited(true);
        engine.getTowers().forEach(this.loadout.upgrades());

        Tower inspected = engine.getTowers().getFirst();
        List<UpgradeNode> offered = inspected.offeredUpgrades();
        while (!offered.isEmpty() && inspected.buyUpgrade(offered.getFirst())) {
            offered = inspected.offeredUpgrades();
        }
        engine.mouseClicked(inspected.getX(), inspected.getY());
        this.boss.ifPresent(fight -> fight.round().ifPresentOrElse(round -> {
            engine.requestJumpToWave(round + 1);
            engine.doTick(0);
        }, () -> {
            DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight);
            String script = Rank.BOSS.name().toLowerCase(Locale.ROOT) + " " + fight.id();
            dev.checkWaveScript(script, Rank.BOSS, 0).wave().orElseThrow(() -> new IllegalArgumentException("Cannot send " + script));
            dev.spawnWave(script, Rank.BOSS, 0);
            dev.runPending();
        }));

        boolean alone = this.boss.filter(fight -> fight.round().isEmpty()).isPresent();
        boolean sent = alone;
        // A boss sent alone comes in no round, so its fight is over when nothing it brought is alive.
        boolean fought = false;
        for (int t = 1; t <= TICKS_PER_PASS && !engine.outcome().isOver(); t++) {
            if (this.boss.isEmpty()) {
                engine.nextWave();
            } else if (!sent) {
                sent = engine.nextWave();
            } else if (engine.isWaveReady() && (!alone || fought && engine.getGameWorld().enemies().aliveCount() == 0)) {
                break;
            }
            fought |= engine.getGameWorld().enemies().aliveCount() > 0;
            if (engine.inspectSelectedEnemy().isEmpty()) {
                firstAlive(engine).ifPresent(enemy -> engine.requestEnemySelectionAt((int) enemy.getX(), (int) enemy.getY()));
            }
            this.observe(engine);
            long tickStart = System.nanoTime();
            engine.doTick(t);
            long tickEnd = System.nanoTime();
            long bytesBefore = this.threads.getCurrentThreadAllocatedBytes();
            long frameStart = System.nanoTime();
            RenderFrame frame = renderer.buildFrame(t, 0.5, t / (double) TickRate.TICKS_PER_SECOND,
                    engine.inspectSelectedEnemy());
            long frameEnd = System.nanoTime();
            long bytesAfter = this.threads.getCurrentThreadAllocatedBytes();
            if (t % PAINT_EVERY == 0) {
                long paintNanos = this.painter.paint(frame);
                long largeWindowPaintNanos = this.largeWindowPainter.paint(frame);
                if (this.shares != Shares.UNTIMED) {
                    this.familyPainter.paint(frame);
                }
                if (record && this.painted < this.paintNanos.length) {
                    this.paintNanos[this.painted] = paintNanos;
                    this.largeWindowPaintNanos[this.painted] = largeWindowPaintNanos;
                    for (PaintFamily family : PaintFamily.values()) {
                        this.familyPaintNanos.get(family)[this.painted] = this.familyPainter.lastNanos(family);
                    }
                    this.painted++;
                }
            }
            if (record) {
                this.tickNanos[this.measured] = tickEnd - tickStart;
                this.frameNanos[this.measured] = frameEnd - frameStart;
                this.frameBytes[this.measured] = bytesAfter - bytesBefore;
                this.measured++;
                this.peakEnemies = Math.max(this.peakEnemies, engine.getGameWorld().enemies().aliveCount());
                this.peakNumbers = Math.max(this.peakNumbers, renderer.damageNumbers().onScreen());
                this.peakZones = Math.max(this.peakZones, engine.getGameWorld().zones().zones().size());
                this.peakHexed = Math.max(this.peakHexed, (int) Arrays.stream(engine.getGameWorld().enemies().getEnemies())
                        .filter(enemy -> enemy.activeEffectKinds().stream()
                                .anyMatch(kind -> kind.category() == EffectCategory.HEX))
                        .count());
            }
        }
        if (record) {
            this.measuredEnds[this.passesMeasured] = this.measured;
            this.paintedEnds[this.passesMeasured] = this.painted;
            this.passesMeasured++;
        }
    }

    /** Starts observing what {@link #observed} asks for that isn't yet: one enemy at a time, or every one. */
    private void observe(GameEngine engine) {
        if (this.observed == Observed.NONE) {
            return;
        }
        EnemyObservation observation = engine.getGameWorld().enemyObservation();
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            if (this.observed == Observed.ONE && observation.anyObserved()) {
                return;
            }
            DefinedEnemyMob defined = mob.accept(enemy -> enemy);
            if (!defined.isDead() && !defined.isObserved()) {
                observation.observe(defined, "harness");
            }
        }
    }

    /** The damage numbers' mode the board is loaded with: Off unless {@code numbers=} names another. */
    private static DamageNumberMode numbersOf(List<String> given) {
        return given.stream().filter(arg -> arg.startsWith(NUMBERS)).findFirst()
                .map(arg -> DamageNumberMode.named(arg.substring(NUMBERS.length()))
                        .orElseThrow(() -> new IllegalArgumentException("No damage number mode " + arg
                                + "; one of " + Arrays.toString(DamageNumberMode.values()))))
                .orElse(DamageNumberMode.OFF);
    }

    private enum Observed {
        NONE, ONE, ALL
    }

    /** Whether the paint is also timed family by family, and whether a family over its share fails the run. */
    private enum Shares {
        UNTIMED, REPORTED, GATED;

        static Shares of(List<String> given) {
            return given.contains("--gate-shares") ? GATED : given.contains("--shares") ? REPORTED : UNTIMED;
        }
    }

    /**
     * The round of {@code level}, the first being 0, whose script sends the enemy {@code id} as a Boss; none for a boss
     * no level sends, which comes alone on {@code level} between its rounds.
     */
    private record BossRound(String id, LevelDefinition level, OptionalInt round) {

        /**
         * The fight {@code boss=<id>} asks for, if it asks for one; the first built-in level that sends that boss, else
         * the level with the most buildable cells.
         */
        static Optional<BossRound> of(List<String> given) {
            Optional<String> asked = given.stream().filter(arg -> arg.startsWith(BOSS)).findFirst()
                    .map(arg -> arg.substring(BOSS.length()));
            if (asked.isEmpty()) {
                return Optional.empty();
            }
            for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
                OptionalInt round = roundOf(asked.get(), level);
                if (round.isPresent()) {
                    return Optional.of(new BossRound(asked.get(), level, round));
                }
            }
            return Optional.of(new BossRound(asked.get(), mostBuildable(), OptionalInt.empty()));
        }

        private static OptionalInt roundOf(String id, LevelDefinition level) {
            GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(RANDOM_SEED));
            engine.loadLevel(level);
            LoadedLevel loaded = engine.getGameWorld().level();
            for (int round = 0; round < loaded.waveCount(); round++) {
                for (Wave wave : loaded.wavesAt(round)) {
                    for (EnemyDefinition definition : wave.enemySet()) {
                        if (definition.id().equals(id) && wave.rankFor(definition) == Rank.BOSS) {
                            return OptionalInt.of(round);
                        }
                    }
                }
            }
            return OptionalInt.empty();
        }
    }

    /**
     * What fills the board, cycling through {@code towers}, and what each tower buys once placed: one of every tower, or
     * a set that stresses one kind of visual.
     */
    private record Loadout(String name, List<TowerFactory.Type> towers, Consumer<Tower> upgrades) {

        static Loadout of(List<String> given) {
            return given.stream().filter(arg -> arg.startsWith(ONLY)).findFirst()
                    .map(arg -> only(towerType(arg.substring(ONLY.length()))))
                    .orElseGet(() -> given.contains("zones") ? zones() : given.contains("beacons") ? beacons()
                            : given.contains("hexes") ? hexes() : given.contains("nukes") ? nukes() : everyTower());
        }

        static Loadout everyTower() {
            return new Loadout("every tower", List.of(TowerFactory.Type.values()), _ -> {
            });
        }

        static Loadout zones() {
            return new Loadout("zones", ZONE_TOWERS, tower -> buyUpgrades(tower, ZONE_UPGRADES));
        }

        static Loadout beacons() {
            return new Loadout("beacons", BEACON_TOWERS, tower -> {
                if (tower.getType() == TowerFactory.Type.BEACON) {
                    buyEverything(tower);
                }
            });
        }

        static Loadout hexes() {
            return new Loadout("hexes", HEX_TOWERS, tower -> {
                if (tower.getType() == TowerFactory.Type.BURST) {
                    buyUpgrades(tower, HEX_UPGRADES);
                }
            });
        }

        static Loadout only(TowerFactory.Type type) {
            return new Loadout(ONLY + type.name(), List.of(type), PerformanceHarness::buyEverything);
        }

        static Loadout nukes() {
            return new Loadout("nukes", List.of(TowerFactory.Type.MORTAR), tower -> buyUpgrades(tower, NUKE_UPGRADES));
        }

        private static TowerFactory.Type towerType(String name) {
            return Arrays.stream(TowerFactory.Type.values()).filter(type -> type.name().equalsIgnoreCase(name))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("No tower type " + name + "; one of "
                            + Arrays.toString(TowerFactory.Type.values())));
        }
    }

    /** The first enemy still alive, which a click would select. */
    private static Optional<EnemyMob> firstAlive(GameEngine engine) {
        return Arrays.stream(engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::validTarget).findFirst();
    }

    private static void buyEverything(Tower tower) {
        List<UpgradeNode> offered = tower.offeredUpgrades();
        while (!offered.isEmpty() && tower.buyUpgrade(offered.getFirst())) {
            offered = tower.offeredUpgrades();
        }
    }

    /** Buys each of {@code ids} the tower has, with the nodes on the way to it. */
    private static void buyUpgrades(Tower tower, Set<String> ids) {
        for (UpgradeNode node : tower.upgradeTree().nodes()) {
            if (ids.contains(node.id())) {
                tower.upgradeTree().pathTo(node).forEach(tower::buyUpgrade);
            }
        }
    }

    /** The built-in level with the most cells a tower may stand on. */
    private static LevelDefinition mostBuildable() {
        return new BuiltInLevelCatalog().levels().stream().max(Comparator.comparingInt(PerformanceHarness::buildableCells))
                .orElseThrow();
    }

    /** How many of {@code level}'s cells a tower may stand on before anything is built. */
    private static int buildableCells(LevelDefinition level) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(RANDOM_SEED));
        engine.loadLevel(level);
        CellGrid grid = engine.cells();
        int buildable = 0;
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (grid.at(x, y).buildable()) {
                    buildable++;
                }
            }
        }
        return buildable;
    }

    /** Places towers on every buildable cell, cycling through {@code types}. */
    private static int fillBoard(GameEngine engine, List<TowerFactory.Type> types) {
        CellGrid grid = engine.cells();
        int scale = engine.getGameWorld().getBoard().scale();
        int placed = 0;
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (!grid.at(x, y).buildable()) {
                    continue;
                }
                engine.startPlacing(types.get(placed % types.size()), 0f);
                engine.mouseClicked(x * scale + scale / 2, y * scale + scale / 2);
                if (grid.at(x, y).hasTower()) {
                    placed++;
                }
            }
        }
        return placed;
    }

    /** Prints each family's p99 of the 2x paint against its share, and returns whether every one is within it. */
    private boolean printFamilies() {
        StringBuilder line = new StringBuilder("Paint 2x by family ");
        boolean ok = true;
        for (PaintFamily family : PaintFamily.values()) {
            double p99Millis = median(passP99s(this.familyPaintNanos.get(family), this.paintedEnds)) / NANOS_PER_MILLI;
            boolean within = p99Millis <= shareMillis(family);
            ok &= within;
            line.append(family.ordinal() == 0 ? " " : " | ").append(String.format(Locale.ROOT, "%s %.2f/%.1f %s",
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

    /** Prints the p50 and max of every measured sample, and the median of the passes' p99 with their spread. */
    private static boolean printMillis(String label, long[] samples, int[] ends, double p99BudgetMillis) {
        long[] passes = passP99s(samples, ends);
        long[] nanos = Arrays.copyOf(samples, ends[ends.length - 1]);
        Arrays.sort(nanos);
        double p99Millis = median(passes) / NANOS_PER_MILLI;
        boolean ok = p99Millis <= p99BudgetMillis;
        System.out.printf(Locale.ROOT, "%-13s p50 %6.3f ms  p99 %6.3f ms (passes %.3f-%.3f)  max %6.3f ms  budget p99 %.1f ms %s%n",
                label, percentile(nanos, 0.50) / NANOS_PER_MILLI, p99Millis, passes[0] / NANOS_PER_MILLI,
                passes[passes.length - 1] / NANOS_PER_MILLI, nanos[nanos.length - 1] / NANOS_PER_MILLI,
                p99BudgetMillis, verdict(ok));
        return ok;
    }

    /** The p99 of each measured pass, lowest first; pass {@code i}'s samples end where {@code ends[i]} says. */
    private static long[] passP99s(long[] samples, int[] ends) {
        long[] p99s = new long[ends.length];
        int start = 0;
        for (int pass = 0; pass < ends.length; pass++) {
            long[] one = Arrays.copyOfRange(samples, start, ends[pass]);
            Arrays.sort(one);
            p99s[pass] = percentile(one, 0.99);
            start = ends[pass];
        }
        Arrays.sort(p99s);
        return p99s;
    }

    private static long median(long[] sorted) {
        return sorted[sorted.length / 2];
    }

    private static String verdict(boolean ok) {
        return ok ? "OK" : "OVER BUDGET";
    }

    private static long percentile(long[] sorted, double p) {
        return sorted[(int) Math.min(sorted.length - 1, Math.round(p * (sorted.length - 1)))];
    }
}
