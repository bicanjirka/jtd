package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.GameEngine;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.path.ArcLengthPath;
import td.save.GameSave;
import td.util.RandomSource;
import td.world.GameHost;
import td.world.PathRuntime;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The boss check: how much health a boss needs to fall {@value #TARGET} of the way along a level's longest lane in its
 * last round, against the best player's defence with every credit spent ({@link BossTrial}). It measures every level
 * whose play check is stored and holds the level, and the median of those is the boss's health.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossCheck -Dexec.args="--boss yeti"}; {@code --level rift}
 * measures that level alone, {@code --round 8} and {@code --lane 2} send the boss elsewhere, each counted from 1. It
 * stores {@code boss-health.tsv} and {@code boss-health.html}.
 */
public final class BossCheck {

    private static final String SHEET = "boss-health";
    /** The middle of the 70 to 90% of its path a finished defence kills a boss in. */
    private static final double TARGET = 0.8;
    private static final List<String> HEADER = List.of("boss", "level", "round", "lane", "credits", "own health", "gets to",
            "health");
    private static final String NOTE = "<b>round</b>, <b>lane</b>: where the boss was sent, alone, counted from 1. "
            + "<b>credits</b>: what the best player had left before the round, all of it spent on the spot. "
            + "<b>own health</b>: the boss's health as it is authored. <b>gets to</b>: how far along the lane it gets with "
            + "that, 0 to 1; above 1 it leaked, with that share of its health left. <b>health</b>: what it would need to "
            + "fall 0.8 of the way.";

    private BossCheck() {
    }

    /** Measures the boss asked for, prints each level's answer and their median, and stores them. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.ERROR);
        String id = PlayCheck.Options.option(args, "--boss")
                .orElseThrow(() -> new IllegalArgumentException("Which boss? --boss yeti"));
        String named = PlayCheck.Options.option(args, "--level").orElse("").toLowerCase(Locale.ROOT);
        Optional<Integer> round = PlayCheck.Options.option(args, "--round").map(Integer::parseInt);
        Optional<Integer> lane = PlayCheck.Options.option(args, "--lane").map(number -> Integer.parseInt(number) - 1);
        List<List<String>> rows = new ArrayList<>();
        List<Integer> healths = new ArrayList<>();
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            Optional<RankedEnemy> boss = bossIn(level, id);
            if (boss.isEmpty() || !level.name().toLowerCase(Locale.ROOT).contains(named)) {
                continue;
            }
            BossTrial.Place place = new BossTrial.Place(level, round.orElse(level.paths().getFirst().waves().size()),
                    lane.orElseGet(() -> longestLane(level)));
            Optional<GameSave> before = before(place);
            if (before.isEmpty()) {
                ReportPage.say(level.name() + ": no play that holds it is stored; run PlayCheck --level on it first");
                continue;
            }
            BossTrial trial = new BossTrial(place, boss.get(), before);
            int health = trial.healthFor(TARGET);
            healths.add(health);
            rows.add(List.of(id, level.name(), String.valueOf(place.round()), String.valueOf(place.lane() + 1),
                    String.valueOf(before.get().economy().credits()), String.valueOf(trial.authoredHealth()),
                    ReportPage.number(trial.progressOf(trial.authoredHealth())), String.valueOf(health)));
            ReportPage.say(String.join(" | ", rows.getLast()));
        }
        if (healths.isEmpty()) {
            return;
        }
        String median = "Median health of " + id + ": " + median(healths);
        ReportPage.Table table = ReportPage.Table.of(median, HEADER, rows).noted(NOTE);
        ReportPage.say(table);
        ReportPage.store(SHEET, table);
        ReportPage.publish(SHEET, "Boss check", "How much health a boss needs to fall most of the way along its lane.",
                List.of(table));
    }

    /** The enemy {@code id} of {@code level}, if it has a Boss. */
    private static Optional<RankedEnemy> bossIn(LevelDefinition level, String id) {
        EnemyCatalog catalog = loaded(level).getGameWorld().getEnemyCatalog();
        return Optional.of(id).filter(catalog::contains).map(catalog::ranked)
                .filter(enemy -> enemy.effectiveRank(Rank.BOSS) == Rank.BOSS);
    }

    private static int median(List<Integer> healths) {
        List<Integer> sorted = healths.stream().sorted().toList();
        return (sorted.get((sorted.size() - 1) / 2) + sorted.get(sorted.size() / 2)) / 2;
    }

    private static GameEngine loaded(LevelDefinition level) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(0));
        engine.loadLevel(level);
        return engine;
    }

    private static int longestLane(LevelDefinition level) {
        List<PathRuntime> lanes = loaded(level).getGameWorld().level().paths();
        return IntStream.range(0, lanes.size()).boxed().max(Comparator.comparingDouble(
                lane -> ArcLengthPath.of(lanes.get(lane).path()).map(ArcLengthPath::totalLength).orElse(0.0))).orElseThrow();
    }

    /**
     * The game the best player's stored play had before the place's round, round by round as the play check took it;
     * empty where none is stored or it does not hold the level.
     */
    private static Optional<GameSave> before(BossTrial.Place place) {
        LevelDefinition level = place.level();
        String sheet = PlayCheck.scriptSheet(level);
        if (!Files.exists(ReportPage.FOLDER.resolve(sheet + ".tsv"))) {
            return Optional.empty();
        }
        List<PlayRecord.TimedAction> script = ReportPage.load(sheet).stream()
                .filter(row -> row.getFirst().equals(Contestant.BEST))
                .map(row -> PlayRecord.TimedAction.parse(String.join(" ", row.subList(1, row.size())))).toList();
        BoardSurvey survey = BoardSurvey.of(level);
        Optional<GameSave> game = Optional.empty();
        Optional<GameSave> before = Optional.empty();
        int leaks = 0;
        for (int round = 1; round <= level.paths().getFirst().waves().size(); round++) {
            int now = round;
            if (now == place.round()) {
                before = game;
            }
            LevelPlay.Segment played = LevelPlay.playRound(survey, ScriptedPlayer.spec(Contestant.BEST,
                    script.stream().filter(action -> action.round() == now).toList()), 1L, LevelPlay.Pacing.standard(),
                    game, now);
            leaks += played.record().result().leaks();
            game = played.after();
        }
        return leaks < level.startingLives() ? before : Optional.empty();
    }
}
