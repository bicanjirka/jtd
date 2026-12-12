package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.GameEngine;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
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
 * The placement measure (the feature request's "Boss power"): a type boss in one round of one level, as the narrator
 * tunes it. The boss stands where the lane's script writes it, or is added at its end, with its company, the other lanes
 * and the game the best player's stored play had as the round began, all its credits spent on the spot
 * ({@link BossTrial}). It reports what that game had, the lives the round costs at the power written, and the most power
 * at which the round still costs no life: the power the narrator reads.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossCheck -Dexec.args="--level hive --boss yeti"};
 * {@code --round 8} and {@code --lane 2}, each counted from 1, send it elsewhere than the longest lane of the last
 * round. It needs the level's stored play script ({@code PlayCheck --level hive}) and adds its row to
 * {@code boss-placement.tsv} and {@code boss-placement.html}, in place of an earlier one of the same place.
 */
public final class BossCheck {

    private static final String SHEET = "boss-placement";
    private static final List<String> HEADER = List.of("boss", "level", "round", "lane", "credits", "lives", "written",
            "lost", "gets to", "limit");
    private static final String NOTE = "<b>round</b>, <b>lane</b>: where the boss was sent, counted from 1. "
            + "<b>credits</b>, <b>lives</b>: what the best player's stored play had as the round began; the credits are"
            + " all spent on the spot. <b>written</b>: the boss's power as its script writes it, 100 where it was added."
            + " <b>lost</b>: the most lives one seed lost at that power. <b>gets to</b>: how far along the lane the boss"
            + " got, 0 to 1; above 1 it leaked, with that share of its health left. <b>limit</b>: the most power at"
            + " which the round costs no life on any seed.";

    private BossCheck() {
    }

    /** Measures the place asked for, prints and stores it. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.ERROR);
        String id = PlayCheck.Options.option(args, "--boss")
                .orElseThrow(() -> new IllegalArgumentException("Which boss? --boss yeti"));
        String named = PlayCheck.Options.option(args, "--level")
                .orElseThrow(() -> new IllegalArgumentException("Which level? --level hive")).toLowerCase(Locale.ROOT);
        LevelDefinition level = new BuiltInLevelCatalog().levels().stream()
                .filter(one -> one.name().toLowerCase(Locale.ROOT).contains(named)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No level is called " + named));
        if (!isBoss(level, id)) {
            throw new IllegalArgumentException(id + " has no Boss on " + level.name());
        }
        BossTrial.Place place = new BossTrial.Place(level,
                PlayCheck.Options.option(args, "--round").map(Integer::parseInt).orElse(level.rounds().size()),
                PlayCheck.Options.option(args, "--lane").map(number -> Integer.parseInt(number) - 1)
                        .orElseGet(() -> longestLane(level)));
        Optional<GameSave> before = before(place);
        if (before.isEmpty() && place.round() > 1) {
            ReportPage.say(level.name() + ": no play that holds it is stored; run PlayCheck --level on it first");
            return;
        }
        BossTrial trial = new BossTrial(place, id, before);
        BossTrial.Outcome written = trial.at(trial.writtenPower());
        int limit = PowerLimit.of(power -> trial.at(power).wins());
        List<String> row = List.of(id, level.name(), String.valueOf(place.round()), String.valueOf(place.lane() + 1),
                String.valueOf(before.map(save -> save.economy().credits()).orElse(level.startingCredits())),
                String.valueOf(before.map(save -> save.economy().lives()).orElse(level.startingLives())),
                String.valueOf(trial.writtenPower()), String.valueOf(written.lost()), ReportPage.number(written.reach()),
                String.valueOf(limit));
        List<List<String>> rows = new ArrayList<>(earlier(row));
        rows.add(row);
        ReportPage.Table table = ReportPage.Table.of("Boss placements", HEADER, rows).noted(NOTE);
        ReportPage.say(table);
        ReportPage.store(SHEET, table);
        ReportPage.publish(SHEET, "Boss placements", "The power at which a boss placed in a round only just costs no"
                + " life.", List.of(table));
    }

    /** Whether {@code id} sends a Boss on {@code level}. */
    private static boolean isBoss(LevelDefinition level, String id) {
        EnemyCatalog catalog = loaded(level).getGameWorld().getEnemyCatalog();
        return catalog.contains(id) && catalog.ranked(id).effectiveRank(Rank.BOSS) == Rank.BOSS;
    }

    /** The stored rows but any of the same boss, level, round and lane as {@code row}. */
    private static List<List<String>> earlier(List<String> row) {
        if (!Files.exists(ReportPage.FOLDER.resolve(SHEET + ".tsv"))) {
            return List.of();
        }
        return ReportPage.load(SHEET).stream().skip(1).filter(stored -> !stored.subList(0, 4).equals(row.subList(0, 4)))
                .toList();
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
        for (int round = 1; round <= level.rounds().size(); round++) {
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
