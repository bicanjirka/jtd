package td;

import td.cell.CellGrid;
import td.economy.EconomyDelta;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.tower.MomentMemory;
import td.tower.upgrade.UpgradeTier;
import td.util.RandomSource;
import td.wave.Wave;
import td.world.GameHost;
import td.world.LoadedLevel;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * What the performance harness plays, by those of its arguments that are no flag. First what is on the board:
 * <ul>
 * <li>none: {@link PairedTowers}, with every node the two of a type can have between them;
 * <li>{@code boss=<id>}: the same towers against only the round that sends the enemy of that id as a Boss, with its
 * escort, on the first built-in level that does; a boss no level sends comes alone, as the dev panel's
 * {@code boss <id>} does. The towers are whole up to the lowest tier at which nothing gets past them: a boss that walks
 * off the board never shows its later phases, and one that falls at once shows little of any;
 * <li>{@code zones}, {@code beacons}, {@code hexes}, {@code nukes} and {@code only=<TYPE>}: the {@link CrowdedTowers} of
 * that name;
 * <li>{@code enemies}: the {@link EnemyCrowd} against two of every tower with only their free nodes.
 * </ul>
 * With any of them, {@code pick=<node id>[,<node id>]} has those nodes bought before any other. Every loadout but a
 * boss's plays the last rounds of the built-in level with the most cells to build on, the rounds with the most on the
 * board; {@code rounds=all} plays the whole level, but for a boss and the crowd of enemies.
 *
 * @param plays starts what comes against the towers, once they stand
 */
record HarnessLoadout(String name, LevelDefinition level, HarnessBoard board, HarnessSpan span, Judged judged,
                      Function<GameEngine, HarnessPlay> plays) {

    /** Which of a run's figures have a limit. */
    enum Judged {
        ALL,
        /** Not the typical frame: among a whole level's light rounds it says little of the rounds that matter. */
        WORST_ONLY,
        NONE
    }

    /** The tick a play starts after: by then no tower shows any more that it was just placed and upgraded. */
    static final int LANDED_AT = MomentMemory.TICKS;
    private static final long RANDOM_SEED = 20260917L;
    private static final int GRANTED_CREDITS = 10_000_000;
    private static final int LAST_ROUNDS = 6;
    private static final String ONLY = "only=";
    private static final String BOSS = "boss=";
    private static final String ENEMIES = "enemies";
    private static final String PICK = "pick=";
    private static final String ALL_ROUNDS = "rounds=all";
    private static final int TOP_TIER = UpgradeTier.standard().size() - 1;
    private static final String PAIRED = "two of every tower";
    private static final String USAGE = "; give at most one of boss=<id>, enemies, only=<TYPE>, zones, beacons, hexes and nukes,"
            + " with pick=<node id>[,<node id>] and, but for a boss and enemies, rounds=all; flags: --full, --store, --shares, --draws, --jfr,"
            + " numbers=auto, numbers=all, observe=one and observe=all";

    /** The loadout {@code asked} names: every argument of the run but its flags. */
    static HarnessLoadout of(List<String> asked) {
        Set<String> picks = asked.stream().filter(arg -> arg.startsWith(PICK))
                .flatMap(arg -> Arrays.stream(arg.substring(PICK.length()).split(",")))
                .collect(Collectors.toCollection(TreeSet::new));
        boolean whole = asked.contains(ALL_ROUNDS);
        List<String> boards = asked.stream().filter(arg -> !arg.startsWith(PICK) && !arg.equals(ALL_ROUNDS)).toList();
        if (boards.size() > 1 || whole && boards.stream().anyMatch(board -> board.startsWith(BOSS) || board.equals(ENEMIES))) {
            throw new IllegalArgumentException("Not one loadout: " + String.join(" ", asked) + USAGE);
        }
        HarnessLoadout loadout = boards.stream().findFirst().map(board -> named(board, picks, whole))
                .orElseGet(() -> paired(picks, whole));
        return picks.isEmpty() ? loadout : loadout.renamed(loadout.name + ", picking " + String.join(" and ", picks));
    }

    /** An engine for {@link #begin}, rolling the same dice every time. */
    static GameEngine newGame() {
        return GameEngine.housePlayed(GameHost.noOp(), RandomSource.seeded(RANDOM_SEED));
    }

    /**
     * Loads the level on {@code engine}, builds its board, lets it stand until {@link #LANDED_AT} and starts the play,
     * whose ticks come after that one. A player places one tower at a time, so a frame in which the whole board lands is
     * none the game has to paint.
     */
    HarnessPlay begin(GameEngine engine) {
        fund(engine, this.level);
        this.board.build(engine);
        IntStream.range(0, LANDED_AT).forEach(engine::doTick);
        return this.plays.apply(engine);
    }

    private HarnessLoadout renamed(String other) {
        return new HarnessLoadout(other, this.level, this.board, this.span, this.judged, this.plays);
    }

    private static HarnessLoadout named(String asked, Set<String> picks, boolean whole) {
        if (asked.startsWith(BOSS)) {
            return boss(asked.substring(BOSS.length()), picks);
        }
        if (asked.equals(ENEMIES)) {
            return enemies(picks);
        }
        CrowdedTowers towers = asked.startsWith(ONLY) ? CrowdedTowers.only(asked.substring(ONLY.length())) : switch (asked) {
            case "zones" -> CrowdedTowers.zones();
            case "beacons" -> CrowdedTowers.beacons();
            case "hexes" -> CrowdedTowers.hexes();
            case "nukes" -> CrowdedTowers.nukes();
            default -> throw new IllegalArgumentException("Nothing is called " + asked + USAGE);
        };
        return onMostBuildable("a crowd of " + asked, towers.withPicks(picks), Judged.NONE, whole);
    }

    private static HarnessLoadout paired(Set<String> picks, boolean whole) {
        return onMostBuildable(PAIRED, PairedTowers.of(funded(mostBuildable()), TOP_TIER, picks),
                whole ? Judged.WORST_ONLY : Judged.ALL, whole);
    }

    private static HarnessLoadout onMostBuildable(String name, HarnessBoard board, Judged judged, boolean whole) {
        LevelDefinition level = mostBuildable();
        int first = whole ? 0 : level.rounds().size() - LAST_ROUNDS;
        return new HarnessLoadout(name + (whole ? ", every round" : ", the last " + LAST_ROUNDS + " rounds"), level, board,
                whole ? HarnessSpan.WHOLE_LEVEL : HarnessSpan.LAST_ROUNDS, judged, engine -> HarnessPlay.from(engine, first));
    }

    private static HarnessLoadout enemies(Set<String> picks) {
        LevelDefinition level = mostBuildable();
        EnemyCrowd crowd = EnemyCrowd.of(new BuiltInLevelCatalog().levels().stream()
                .map(each -> loaded(each).getGameWorld().getEnemyCatalog()).toList());
        return new HarnessLoadout("a crowd of enemies", level, PairedTowers.of(funded(level), 0, picks), HarnessSpan.FIGHT,
                Judged.NONE, crowd::sent);
    }

    private static HarnessLoadout boss(String id, Set<String> picks) {
        return new BuiltInLevelCatalog().levels().stream().flatMap(level -> inItsRound(id, picks, level).stream()).findFirst()
                .orElseGet(() -> alone(id, picks));
    }

    /** The fight of the first round of {@code level} whose script sends the enemy {@code id} as a Boss. */
    private static Optional<HarnessLoadout> inItsRound(String id, Set<String> picks, LevelDefinition level) {
        LoadedLevel loaded = loaded(level).getGameWorld().level();
        return IntStream.range(0, loaded.waveCount())
                .filter(round -> loaded.wavesAt(round).stream().anyMatch(wave -> sendsBoss(wave, id))).boxed().findFirst()
                .map(round -> fought("boss " + id + " in round " + (round + 1), level, picks,
                        engine -> HarnessPlay.round(engine, round)));
    }

    private static boolean sendsBoss(Wave wave, String id) {
        return wave.enemySet().stream()
                .anyMatch(definition -> definition.id().equals(id) && wave.rankFor(definition) == Rank.BOSS);
    }

    private static HarnessLoadout alone(String id, Set<String> picks) {
        LevelDefinition level = mostBuildable();
        EnemyCatalog catalog = loaded(level).getGameWorld().getEnemyCatalog();
        if (!catalog.contains(id) || catalog.ranked(id).effectiveRank(Rank.BOSS) != Rank.BOSS) {
            throw new IllegalArgumentException("No boss is called " + id + USAGE);
        }
        return fought("boss " + id + " sent alone", level, picks, engine -> HarnessPlay.alone(engine, id));
    }

    /** {@code plays} on {@code level} against the weakest board that holds it, or the strongest where none does. */
    private static HarnessLoadout fought(String fight, LevelDefinition level, Set<String> picks,
                                         Function<GameEngine, HarnessPlay> plays) {
        PairedTowers whole = PairedTowers.of(funded(level), TOP_TIER, picks);
        IntFunction<HarnessLoadout> upTo = tier -> new HarnessLoadout(whole.named() + " to " + UpgradeTier.nameOf(tier) + ", " + fight,
                level, whole.to(tier), HarnessSpan.FIGHT, Judged.ALL, plays);
        return IntStream.range(0, TOP_TIER).mapToObj(upTo).filter(HarnessLoadout::letsNothingBy).findFirst()
                .orElseGet(() -> upTo.apply(TOP_TIER));
    }

    /** Whether the play comes to its end within a pass, every enemy of it killed. */
    private boolean letsNothingBy() {
        GameEngine engine = newGame();
        HarnessPlay play = this.begin(engine);
        for (int tick = 1; tick <= HarnessSpan.TICKS_PER_PLAY && !play.isOver(); tick++) {
            play.send();
            engine.doTick(LANDED_AT + tick);
        }
        return play.isOver() && engine.getGameWorld().enemies().leaks() == 0;
    }

    private static LevelDefinition mostBuildable() {
        return new BuiltInLevelCatalog().levels().stream().max(Comparator.comparingInt(HarnessLoadout::buildableCells))
                .orElseThrow();
    }

    /** How many of {@code level}'s cells a tower may stand on before anything is built. */
    private static int buildableCells(LevelDefinition level) {
        CellGrid grid = loaded(level).cells();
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

    /** A new game of {@code level} in which every tower and node can be bought and no leak ends it. */
    private static GameEngine funded(LevelDefinition level) {
        GameEngine engine = newGame();
        fund(engine, level);
        return engine;
    }

    private static void fund(GameEngine engine, LevelDefinition level) {
        engine.loadLevel(level);
        engine.getGameWorld().economy().apply(EconomyDelta.credits(GRANTED_CREDITS));
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        // A Boss that gets through ends the level, so a play that lost lives would stop short of the late rounds.
        engine.getGameWorld().playtestRules().setLivesUnlimited(true);
    }

    private static GameEngine loaded(LevelDefinition level) {
        GameEngine engine = newGame();
        engine.loadLevel(level);
        return engine;
    }
}
