package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.MeasuringRun;
import td.level.LevelDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The play check: one level played headlessly by players that try before they buy, each allowed a different part of
 * the shop ({@link Contestant}). It answers what the sheets cannot: whether the level is held with no leak by the best
 * play found, whether it is lost on bare towers and on one kind of tower alone, and whether upgrades are bought at
 * their prices.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.PlayCheck -Dexec.args="--level rift --replay"};
 * {@code --level} names the level, {@code --replay} plays its stored best play again on the game as it is now,
 * {@code --players best,sniper} plays those players and {@code --full} every one. {@code --seed 7} is the play's
 * randomness, {@code --ahead 1} makes every player hold the round after the coming one too and {@code --verbose} prints
 * every purchase as it is made. A full run stores {@code play.tsv}, {@code play-rounds.tsv} and {@code play.html}; the
 * best player's play is stored in {@code play-script-<level>.tsv} whenever it plays, and a replay stores nothing.
 */
public final class PlayCheck {

    static final String SHEET = "play";
    static final String ROUND_SHEET = "play-rounds";
    static final String PAGE = "play";
    private static final String REPLAY = "--replay";

    private PlayCheck() {
    }

    /**
     * What the command line asks.
     *
     * @param level   a word of the level's name {@code --level} gives
     * @param seed    the play's randomness
     * @param ahead   how many rounds after the coming one every player also holds
     * @param players the words of the players' names {@code --players} gives, comma-separated; every player if absent
     * @param replay  whether the stored best play is played again instead
     * @param verbose whether every purchase is logged as it is made
     */
    record Options(String level, long seed, int ahead, Optional<String> players, boolean replay,
                   boolean verbose) {

        static Options of(String[] args) {
            ToolArguments given = ToolArguments.of(args, Set.of("--level", "--seed", "--ahead", "--players"),
                    Set.of(ToolArguments.FULL, REPLAY, "--verbose")).scopedBy("--players", REPLAY);
            return new Options(given.value("--level").orElseThrow(() -> new IllegalArgumentException("Which level? --level rift")),
                    Long.parseLong(given.value("--seed").orElse("1")),
                    Integer.parseInt(given.value("--ahead").orElse("0")), given.value("--players"), given.has(REPLAY),
                    given.has("--verbose"));
        }

        /** The players asked for, of {@code field}. */
        List<Contestant> playing(List<Contestant> field) {
            return field.stream()
                    .filter(one -> this.players.map(names -> Arrays.stream(names.toLowerCase(Locale.ROOT).split(","))
                            .anyMatch(part -> one.name().toLowerCase(Locale.ROOT).contains(part))).orElse(true))
                    .toList();
        }
    }

    /** Plays the level asked for with every player asked for, prints the verdicts, and stores the sheets of a full run. */
    public static void main(String[] args) {
        MeasuringRun.begin(PlayCheck.class, Level.WARN, ReportPage::say);
        Options options = Options.of(args);
        if (options.verbose()) {
            ((Logger) LoggerFactory.getLogger(SearchingPlayer.class)).setLevel(Level.INFO);
        }
        LevelDefinition level = BuiltInLevels.named(options.level());
        if (options.replay()) {
            replay(level);
            return;
        }
        BoardSurvey survey = BoardSurvey.of(level);
        List<Contestant> contestants = options.playing(Contestant.field(options.ahead()));
        Map<String, String> rooms = rooms(level.name());

        Map<Contestant, PlayRecord> plays = new LinkedHashMap<>();
        for (Contestant contestant : contestants) {
            long started = System.nanoTime();
            PlayRecord play = ChainedPlay.of(survey, contestant, options.seed());
            plays.put(contestant, play);
            ReportPage.say(PlayPage.played(contestant, play, (System.nanoTime() - started) / 1e9));
        }

        List<List<String>> verdicts = new ArrayList<>();
        List<List<String>> rounds = new ArrayList<>();
        List<List<String>> script = new ArrayList<>();
        List<List<String>> towers = new ArrayList<>();
        plays.forEach((contestant, play) -> {
            verdicts.add(PlayPage.row(contestant, play));
            rounds.addAll(PlayPage.roundRows(contestant.name(), play, rooms));
            script.addAll(PlayPage.scriptRows(contestant.name(), play));
            towers.addAll(PlayPage.towerRows(contestant.name(), play));
        });
        Optional<Contestant> best = contestants.stream().filter(one -> one.name().equals(Contestant.BEST)).findFirst();
        List<ReportPage.Table> tables = new ArrayList<>();
        tables.add(PlayPage.verdicts(verdicts));
        best.ifPresent(contestant -> tables.add(PlayPage.upgrades(plays.get(contestant))));
        tables.add(PlayPage.rounds(rounds));
        tables.add(PlayPage.towers(towers));

        ReportPage.say("");
        ReportPage.say(String.join("\t", PlayPage.HEADER));
        verdicts.forEach(row -> ReportPage.say(String.join("\t", row)));
        best.ifPresent(contestant -> {
            ReportPage.say("");
            ReportPage.say(PlayJudge.upgradeVerdict(plays.get(contestant)));
            ReportPage.say(String.join("\t", PlayPage.ROUND_HEADER));
            PlayPage.roundRows(contestant.name(), plays.get(contestant), rooms)
                    .forEach(row -> ReportPage.say(String.join("\t", row)));
        });
        best.ifPresent(_ -> ReportPage.store(StoredPlay.sheet(level),
                ReportPage.Table.of("Script", PlayPage.SCRIPT_HEADER, script)));
        if (options.players().isEmpty()) {
            ReportPage.store(SHEET, ReportPage.Table.of("Verdicts", PlayPage.HEADER, verdicts));
            ReportPage.store(ROUND_SHEET, ReportPage.Table.of("Rounds", PlayPage.ROUND_HEADER, rounds));
            ReportPage.publish(PAGE, PlayPage.title(level), PlayPage.intro(level, options.seed()), tables);
        }
    }

    /**
     * Plays {@code level}'s stored best play again and says what it lets through now. A purchase the changed game refuses
     * holds up the rest of its round's, so it is said how many were not made: such a replay judges the script, not the level.
     */
    private static void replay(LevelDefinition level) {
        Optional<StoredPlay> stored = StoredPlay.of(level);
        if (stored.isEmpty()) {
            ReportPage.say(level.name() + ": no play is stored; --players best stores one");
            return;
        }
        StoredPlay play = stored.get();
        PlayRecord again = ChainedPlay.joined(level, Contestant.BEST, play.seed(),
                play.replayedThrough(level.rounds().size()));
        ReportPage.say("Replay of the best play of " + level.name() + ": " + PlayJudge.verdict(Contestant.Expect.CLEARS, again));
        int missed = play.script().size() - again.actions().size();
        if (missed > 0) {
            ReportPage.say("NOT THE SAME PLAY: " + missed + " of its " + play.script().size()
                    + " purchases could not be made; --players best plays the level anew");
        }
        ReportPage.say(String.join("\t", PlayPage.ROUND_HEADER));
        PlayPage.roundRows(Contestant.BEST, again, rooms(level.name())).forEach(row -> ReportPage.say(String.join("\t", row)));
        ReportPage.say("It shows a level that got harder, never one that got easier. Nothing stored.");
    }

    /** The wave stage's room per round of {@code level}, when its sheet is stored. */
    private static Map<String, String> rooms(String level) {
        Map<String, String> rooms = new LinkedHashMap<>();
        List<List<String>> sheet = ReportPage.stored(WavePowerReport.SHEET);
        if (sheet.isEmpty()) {
            return rooms;
        }
        ReportPage.sayIfOlder(WavePowerReport.SHEET, TowerBench.TEAM_SHEET, "the rounds' room is from before the teams were"
                + " measured again; WavePowerReport weighs it again");
        int round = sheet.getFirst().indexOf("round");
        int room = sheet.getFirst().indexOf("room");
        sheet.stream().skip(1).filter(row -> row.getFirst().equals(level))
                .forEach(row -> rooms.put(row.get(round), row.get(room)));
        return rooms;
    }
}
