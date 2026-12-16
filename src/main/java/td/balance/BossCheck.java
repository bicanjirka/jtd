package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.GameEngine;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.level.LevelDefinition;
import td.path.ArcLengthPath;
import td.save.GameSave;
import td.util.RandomSource;
import td.world.GameHost;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The placement measure (the feature request's "Boss power"): a boss in one round of one level, as the narrator
 * tunes it. The boss stands where the lane's script writes it, or is added at its end, with its company, the other lanes
 * and the game the best player's stored play had as the round began, all its credits spent on the spot
 * ({@link BossTrial}). It reports what that game had, the lives the round costs at the power written, and the most power
 * at which the round still costs no life: the power the narrator reads.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossCheck -Dexec.args="--level hive --boss yeti"};
 * {@code --round 8} and {@code --lane 2}, each counted from 1, send it elsewhere than where the
 * level last writes it, or, where it never does, than the longest lane of the last round. It needs the level's stored play script ({@code PlayCheck --level hive}) and adds its row to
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
            + " which the round costs no life on any seed; none when it costs one at the least a script may write.";

    private BossCheck() {
    }

    /** Measures the place asked for, prints and stores it. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.ERROR);
        ToolArguments given = ToolArguments.of(args, Set.of("--boss", "--level", "--round", "--lane"), Set.of());
        String id = given.value("--boss")
                .orElseThrow(() -> new IllegalArgumentException("Which boss? --boss yeti"));
        LevelDefinition level = BuiltInLevels.named(given.value("--level")
                .orElseThrow(() -> new IllegalArgumentException("Which level? --level hive")));
        EnemyCatalog catalog = loaded(level).getGameWorld().getEnemyCatalog();
        if (!catalog.contains(id) || catalog.ranked(id).effectiveRank(Rank.BOSS) != Rank.BOSS) {
            throw new IllegalArgumentException(id + " has no Boss on " + level.name());
        }
        BossTrial.Place place = place(level, id, catalog, given.value("--round").map(Integer::parseInt),
                given.value("--lane").map(number -> Integer.parseInt(number) - 1));
        Optional<BossTrial.Start> reached = start(place);
        if (reached.isEmpty()) {
            ReportPage.say(level.name() + ": no stored play reaches round " + place.round()
                    + " with a life left; run PlayCheck --level on it first");
            return;
        }
        BossTrial.Start start = reached.get();
        ReportPage.progress("looks for the best defence against " + id + " in round " + place.round());
        BossTrial trial = new BossTrial(place, id, catalog, start);
        BossTrial.Outcome written = tried(trial, trial.writtenPower());
        OptionalInt limit = PowerLimit.of(power -> tried(trial, power).wins());
        List<String> row = List.of(id, level.name(), String.valueOf(place.round()), String.valueOf(place.lane() + 1),
                String.valueOf(start.game().map(save -> save.economy().credits()).orElse(level.startingCredits())),
                String.valueOf(start.lives()),
                String.valueOf(trial.writtenPower()), String.valueOf(written.lost()), ReportPage.number(written.reach()),
                PowerLimit.shown(limit));
        List<List<String>> rows = new ArrayList<>(earlier(row));
        rows.add(row);
        ReportPage.Table table = ReportPage.Table.of("Boss placements", HEADER, rows).noted(NOTE);
        ReportPage.say(table);
        ReportPage.store(SHEET, table);
        ReportPage.publish(SHEET, "Boss placements", "The power at which a boss placed in a round only just costs no"
                + " life.", List.of(table));
    }

    /**
     * The place asked for; of a round or lane not asked for, the last that sends the boss as written, else the last
     * round and its longest lane.
     */
    static BossTrial.Place place(LevelDefinition level, String id, EnemyCatalog catalog, Optional<Integer> round,
                                 Optional<Integer> lane) {
        List<BossTrial.Place> writing = IntStream.rangeClosed(1, level.rounds().size()).boxed()
                .flatMap(number -> IntStream.range(0, level.rounds().get(number - 1).lanes().size())
                        .mapToObj(at -> new BossTrial.Place(level, number, at)))
                .filter(place -> place.script(id, catalog).sends()).toList();
        BossTrial.Place place = writing.stream()
                .filter(one -> one.round() == round.orElse(one.round()) && one.lane() == lane.orElse(one.lane()))
                .reduce((_, later) -> later)
                .orElseGet(() -> new BossTrial.Place(level, round.orElse(level.rounds().size()),
                        lane.orElseGet(() -> longestLane(level))));
        if (writing.stream().anyMatch(one -> one.round() == place.round()) && !writing.contains(place)) {
            throw new IllegalArgumentException("Round " + place.round() + " sends " + id
                    + " down another lane already: a second would be measured with it");
        }
        return place;
    }

    private static BossTrial.Outcome tried(BossTrial trial, int power) {
        BossTrial.Outcome outcome = trial.at(power);
        ReportPage.progress("power " + power + ": held on " + outcome.won() + " of " + outcome.seeds() + " seeds");
        return outcome;
    }

    /** The stored rows but any of the same boss, level, round and lane as {@code row}. */
    private static List<List<String>> earlier(List<String> row) {
        return ReportPage.rows(SHEET, HEADER).stream()
                .filter(stored -> !stored.subList(0, 4).equals(row.subList(0, 4))).toList();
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
     * The best player's stored play up to the place's round, round by round as the play check took it, whatever becomes
     * of it from there on; empty where none is stored or it has lost the level by then.
     */
    private static Optional<BossTrial.Start> start(BossTrial.Place place) {
        LevelDefinition level = place.level();
        String sheet = PlayCheck.scriptSheet(level);
        List<List<String>> stored = ReportPage.stored(sheet);
        if (stored.isEmpty()) {
            return place.round() > 1 ? Optional.empty()
                    : Optional.of(new BossTrial.Start(Optional.empty(), level.startingLives(), List.of()));
        }
        if (!stored.getFirst().equals(PlayPage.SCRIPT_HEADER)) {
            ReportPage.say(sheet + ".tsv is from before it kept the seed of its play");
            return Optional.empty();
        }
        List<List<String>> rows = stored.stream().filter(row -> row.getFirst().equals(Contestant.BEST)).toList();
        int actionFrom = PlayPage.SCRIPT_HEADER.indexOf("round");
        List<PlayRecord.TimedAction> script = rows.stream()
                .map(row -> PlayRecord.TimedAction.parse(String.join(" ", row.subList(actionFrom, row.size())))).toList();
        // A play that bought nothing has no row to say its seed, and any seed replays its purchases.
        long seed = rows.stream().mapToLong(row -> Long.parseLong(row.get(PlayPage.SCRIPT_HEADER.indexOf("seed"))))
                .findFirst().orElse(1);
        BoardSurvey survey = BoardSurvey.of(level);
        Optional<GameSave> game = Optional.empty();
        int leaks = 0;
        for (int round = 1; round < place.round(); round++) {
            int now = round;
            LevelPlay.Segment played = LevelPlay.playRound(survey, ScriptedPlayer.spec(Contestant.BEST, in(script, now)), seed,
                    LevelPlay.Pacing.standard(), game, now);
            if (!played.isFinished()) {
                return Optional.empty();
            }
            leaks += played.record().result().leaks();
            game = played.after();
        }
        return leaks < level.startingLives()
                ? Optional.of(new BossTrial.Start(game, level.startingLives() - leaks, in(script, place.round())))
                : Optional.empty();
    }

    private static List<PlayRecord.TimedAction> in(List<PlayRecord.TimedAction> script, int round) {
        return script.stream().filter(action -> action.round() == round).toList();
    }
}
