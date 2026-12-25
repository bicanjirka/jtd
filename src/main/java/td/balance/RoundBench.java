package td.balance;

import ch.qos.logback.classic.Level;
import td.MeasuringRun;
import td.balance.BenchLane.Stand;
import td.balance.BenchTeam.Member;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Measures how much tougher the enemies of real rounds may be for a whole team to hold them with a build named on the command
 * line in it, or with its player's spell cast: what the tower bench can't see, whose fights send a dozen enemies at most down
 * a short lane.
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.RoundBench -Dexec.args="--builds aerie=full:4:aerie.shatter,sniper=strategy:crit"
 * </pre>
 *
 * A build is named as {@link BuildBench} takes it, and stands in the team in place of the tower of its kind; its gain is
 * over the team as it is. With {@code --spells} the gain is what casting the build's own spell adds to the same team.
 * {@code --everyone} casts the spell of every tower of the team. {@code --rounds hive/14,ridge/11} fights other rounds,
 * {@code --seeds} takes more dice, {@code --first-seed} others.
 */
public final class RoundBench {

    static final String SHEET = "round-builds";
    /**
     * Late rounds whose towers have every tier open, none with a level's own boss, which alone would decide the round, and
     * none on a board whose paths one team can't all see: what leaks there tells nothing of the team.
     */
    private static final String ROUNDS = "iron/12,iron/13,iron/14,hive/12,hive/14,hive/15,ridge/10,ridge/11,labyrinth/2";
    private static final String TEAM = "obelisk=full:4,sniper=full:4:sniper.ricochet_on_crit,burst=full:burst.hexer:4,"
            + "scorcher=full:4:scorcher.dragons_breath,aerie=full:4,mortar=full:4";
    private static final int SEEDS = 12;
    private static final double TOLERANCE = 0.02;
    private static final double FIRST_GUESS = 700;

    private final CapacitySearch search;
    private final List<RoundStage> rounds;

    private RoundBench(CapacitySearch search, List<RoundStage> rounds) {
        this.search = search;
        this.rounds = rounds;
    }

    /** A team, whose spells are cast in it, and the case its gain is counted from. */
    private record Case(String name, List<Member> team, Set<TowerFactory.Type> casting, String over) {
    }

    /** Measures what is asked for, prints it and stores the sheet. */
    public static void main(String[] args) {
        MeasuringRun.begin(RoundBench.class, Level.WARN, ReportPage::say);
        ToolArguments given = ToolArguments.of(args, Set.of("--builds", "--rounds", "--seeds", "--first-seed"),
                Set.of("--spells", "--everyone")).scopedBy("--builds", "--everyone");
        CapacitySearch search = new CapacitySearch(given.value("--first-seed").map(Long::parseLong).orElse(CapacitySearch.FIRST_SEED),
                given.value("--seeds").map(Integer::parseInt).orElse(SEEDS), TOLERANCE);
        Collection<String> rounds = given.value("--rounds").isEmpty() ? List.of(ROUNDS.split(",")) : given.words("--rounds");
        RoundBench bench = new RoundBench(search, rounds.stream().map(RoundStage::named).toList());
        long started = System.nanoTime();

        ReportPage.Table table = bench.table(cases(given.value("--builds").map(BuildBench::membersOf).orElse(List.of()),
                given.has("--spells"), given.has("--everyone")));

        ReportPage.store(SHEET, table);
        ReportPage.say(table);
        ReportPage.say(String.format(Locale.ROOT, "Measured in %d s. Stored in %s", (System.nanoTime() - started) / 1_000_000_000L,
                ReportPage.FOLDER.resolve(SHEET + ".tsv")));
    }

    private static List<Case> cases(List<Member> builds, boolean spells, boolean everyone) {
        List<Member> anchor = BuildBench.membersOf(TEAM);
        List<Case> cases = new ArrayList<>(List.of(new Case("team", anchor, Set.of(), "team")));
        for (Member build : builds) {
            String name = build.type().displayName() + " " + build.build().label();
            List<Member> team = Stream.concat(anchor.stream().filter(member -> member.type() != build.type()), Stream.of(build)).toList();
            cases.add(new Case(name, team, Set.of(), "team"));
            if (spells) {
                cases.add(new Case(name + ", spell cast", team, EnumSet.of(build.type()), name));
            }
        }
        if (everyone) {
            cases.add(new Case("team, every spell cast", anchor, EnumSet.allOf(TowerFactory.Type.class), "team"));
        }
        return cases;
    }

    private ReportPage.Table table(List<Case> cases) {
        int count = this.rounds.size();
        List<List<Double>> all = IntStream.range(0, cases.size() * count).parallel()
                .mapToObj(i -> this.held(this.rounds.get(i % count), cases.get(i / count))).toList();
        Map<String, List<List<Double>>> held = IntStream.range(0, cases.size()).boxed()
                .collect(Collectors.toMap(i -> cases.get(i).name(), i -> all.subList(i * count, (i + 1) * count)));
        List<String> header = new ArrayList<>(List.of("case", "over", "gain %", "+-"));
        this.rounds.forEach(round -> header.add(round.name()));
        List<List<String>> rows = cases.stream().map(one -> {
            RoundGain gain = RoundGain.of(held.get(one.name()), held.get(one.over()));
            List<String> row = new ArrayList<>(List.of(one.name(), one.over(), signed(gain.percent()),
                    String.format(Locale.ROOT, "%.1f", gain.error())));
            if (one.name().equals(one.over())) {
                held.get(one.name()).forEach(percents -> row.add(String.format(Locale.ROOT, "x%.1f",
                        percents.stream().mapToDouble(percent -> percent).average().orElse(0) / 100)));
            } else {
                gain.ofRounds().forEach(percent -> row.add(signed(percent)));
            }
            return row;
        }).toList();
        return ReportPage.Table.of("Builds on real rounds", header, rows).noted("""
                How much tougher the enemies of each round may be for the team to hold it, over the case named beside it: the mean of
                the rounds, the error the dice leave in it, then each round. The team's own row says how many times each round's health it holds.""");
    }

    /** The percent of its health {@code one} holds {@code round} at, by seed. */
    private List<Double> held(RoundStage round, Case one) {
        List<Stand> stands = round.standing(one.team());
        return this.search.edges(seed -> percent -> round.holds(stands, one.casting(), percent, seed), FIRST_GUESS);
    }

    private static String signed(double percent) {
        return String.format(Locale.ROOT, "%+.1f", percent);
    }
}
