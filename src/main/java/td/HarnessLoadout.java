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

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * What the performance harness plays, by its one argument that is no flag:
 * <ul>
 * <li>none: one of every tower;
 * <li>{@code zones}, {@code beacons}, {@code hexes}, {@code nukes}, {@code few-mortars}: the towers of that name in {@link HarnessTowers};
 * <li>{@code only=<TYPE>}: one tower type, each with every node;
 * <li>{@code board=<tier>}: one of every tower, each with every node up to that tier: the towers a boss's fight meets,
 * against the whole level;
 * <li>{@code boss=<id>}: one of every tower against only the round that sends the enemy of that id as a Boss, with its
 * escort, on the first built-in level that does; a boss no level sends comes alone, as the dev panel's
 * {@code boss <id>} does. The towers are whole up to the lowest tier at which nothing gets past them: a boss that walks
 * off the board never shows its later phases, and one that falls at once shows little of any.
 * </ul>
 * All but the level's own boss fights play on the built-in level with the most cells to build on.
 *
 * @param plays starts what comes against the towers, once they stand
 */
record HarnessLoadout(String name, LevelDefinition level, HarnessTowers towers, Function<GameEngine, HarnessPlay> plays) {

    /** The tick a play starts after: by then no tower shows any more that it was just placed and upgraded. */
    static final int LANDED_AT = MomentMemory.TICKS;
    private static final long RANDOM_SEED = 20260917L;
    private static final int GRANTED_CREDITS = 10_000_000;
    private static final String ONLY = "only=";
    private static final String BOARD = "board=";
    private static final String BOSS = "boss=";
    private static final int TOP_TIER = UpgradeTier.standard().size() - 1;
    private static final String EVERY_TOWER = "every tower";
    private static final String USAGE = "; give at most one of zones, beacons, hexes, nukes, few-mortars, only=<TYPE>,"
            + " board=<tier> and boss=<id>, and any of the flags --shares, --gate-shares, --draws, --jfr, numbers=auto, numbers=all, observe=one and observe=all";

    /** The loadout {@code asked} names: every argument of the run but its flags. */
    static HarnessLoadout of(List<String> asked) {
        if (asked.size() > 1) {
            throw new IllegalArgumentException("Not one loadout: " + String.join(" ", asked) + USAGE);
        }
        return asked.stream().findFirst().map(HarnessLoadout::named)
                .orElseGet(() -> wholeLevel(EVERY_TOWER, HarnessTowers.everyType()));
    }

    /** An engine for {@link #begin}, rolling the same dice every time. */
    static GameEngine newGame() {
        return new GameEngine(GameHost.noOp(), RandomSource.seeded(RANDOM_SEED));
    }

    /**
     * Loads the level on {@code engine}, builds its board, lets it stand until {@link #LANDED_AT} and starts the play,
     * whose ticks come after that one. A player places one tower at a time, so a frame in which the whole board lands is
     * none the game has to paint.
     */
    HarnessPlay begin(GameEngine engine) {
        engine.loadLevel(this.level);
        engine.getGameWorld().economy().apply(EconomyDelta.credits(GRANTED_CREDITS));
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        // A Boss that gets through ends the level, so a play that lost lives would stop short of the late rounds.
        engine.getGameWorld().playtestRules().setLivesUnlimited(true);
        this.towers.fill(engine);
        IntStream.range(0, LANDED_AT).forEach(engine::doTick);
        return this.plays.apply(engine);
    }

    private static HarnessLoadout named(String asked) {
        if (asked.startsWith(BOSS)) {
            return boss(asked.substring(BOSS.length()));
        }
        if (asked.startsWith(ONLY)) {
            return wholeLevel(asked, HarnessTowers.only(asked.substring(ONLY.length())));
        }
        if (asked.startsWith(BOARD)) {
            return wholeLevel(asked, HarnessTowers.everyTypeTo(tierOf(asked.substring(BOARD.length()))));
        }
        return wholeLevel(asked, switch (asked) {
            case "zones" -> HarnessTowers.zones();
            case "beacons" -> HarnessTowers.beacons();
            case "hexes" -> HarnessTowers.hexes();
            case "nukes" -> HarnessTowers.nukes();
            case "few-mortars" -> HarnessTowers.fewMortars();
            default -> throw new IllegalArgumentException("Nothing is called " + asked + USAGE);
        });
    }

    private static int tierOf(String asked) {
        return IntStream.rangeClosed(1, TOP_TIER).filter(tier -> asked.equals(String.valueOf(tier))).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No tier " + asked + "; from 1 to " + TOP_TIER));
    }

    private static HarnessLoadout wholeLevel(String name, HarnessTowers towers) {
        return new HarnessLoadout(name, mostBuildable(), towers, HarnessPlay::wholeLevel);
    }

    private static HarnessLoadout boss(String id) {
        return new BuiltInLevelCatalog().levels().stream().flatMap(level -> inItsRound(id, level).stream()).findFirst()
                .orElseGet(() -> alone(id));
    }

    /** The fight of the first round of {@code level} whose script sends the enemy {@code id} as a Boss. */
    private static Optional<HarnessLoadout> inItsRound(String id, LevelDefinition level) {
        LoadedLevel loaded = loaded(level).getGameWorld().level();
        return IntStream.range(0, loaded.waveCount())
                .filter(round -> loaded.wavesAt(round).stream().anyMatch(wave -> sendsBoss(wave, id))).boxed().findFirst()
                .map(round -> fought("boss " + id + " in round " + (round + 1), level,
                        engine -> HarnessPlay.round(engine, round)));
    }

    private static boolean sendsBoss(Wave wave, String id) {
        return wave.enemySet().stream()
                .anyMatch(definition -> definition.id().equals(id) && wave.rankFor(definition) == Rank.BOSS);
    }

    private static HarnessLoadout alone(String id) {
        LevelDefinition level = mostBuildable();
        EnemyCatalog catalog = loaded(level).getGameWorld().getEnemyCatalog();
        if (!catalog.contains(id) || catalog.ranked(id).effectiveRank(Rank.BOSS) != Rank.BOSS) {
            throw new IllegalArgumentException("No boss is called " + id + USAGE);
        }
        return fought("boss " + id + " sent alone", level, engine -> HarnessPlay.alone(engine, id));
    }

    /** {@code plays} on {@code level} against the weakest board that holds it, or the strongest where none does. */
    private static HarnessLoadout fought(String fight, LevelDefinition level, Function<GameEngine, HarnessPlay> plays) {
        IntFunction<HarnessLoadout> upTo = tier -> new HarnessLoadout(
                EVERY_TOWER + " to " + UpgradeTier.nameOf(tier) + ", " + fight, level, HarnessTowers.everyTypeTo(tier), plays);
        return IntStream.range(0, TOP_TIER).mapToObj(upTo).filter(HarnessLoadout::letsNothingBy).findFirst()
                .orElseGet(() -> upTo.apply(TOP_TIER));
    }

    /** Whether the play comes to its end within a pass, every enemy of it killed. */
    private boolean letsNothingBy() {
        GameEngine engine = newGame();
        HarnessPlay play = this.begin(engine);
        for (int tick = 1; tick <= PerformanceHarness.TICKS_PER_PASS && !play.isOver(); tick++) {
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

    private static GameEngine loaded(LevelDefinition level) {
        GameEngine engine = newGame();
        engine.loadLevel(level);
        return engine;
    }
}
