package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.BenchScenarios.Scenario;
import td.tower.TowerFactory;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Measures the towers themselves: each build of each tower stands alone beside a straight lane, in the real engine,
 * and the measure is its <em>capacity</em>, the toughest wave of a scenario it lets nothing through of. The wave's
 * shape is fixed and the health of its enemies is searched, so a capacity is health destroyed before anything
 * leaks. It is counted in Walkers: the health of a Walker of the lowest rank, times how much tougher than a Walker
 * the enemy stage found the scenario's enemy to be per point of health. A defence of plain mixed damage therefore
 * holds about as many Walkers in every scenario, and a tower's row shows what it is good and bad against.
 * <p>
 * The builds are read off each tower's tree ({@link BenchBuilds}). What a tower does for the towers around it is
 * measured beside two fixed partners, every two towers are measured as a pair against what each holds alone, and
 * one of every tower is measured as a team, bought whole to each tier, against the same.
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench [-Dexec.args="--towers sniper,burst --quick"]
 * </pre>
 *
 * A full run stores {@code towers.tsv}, {@code tower-pairs.tsv}, {@code tower-teams.tsv},
 * {@code tower-scenarios.tsv} and {@code tower-bench.html} in {@code target/balance/}; with {@code --towers} it
 * replaces only those towers' rows and keeps the stored teams, whose search takes most of a run; {@code --teams}
 * measures those too.
 * {@code --scenarios} and {@code --quick} (one seed, a coarse search) print and store nothing. It reads the enemy
 * stage's {@code enemy-power.tsv}.
 */
public final class TowerBench {

    static final String SHEET = "towers";
    static final String PAIR_SHEET = "tower-pairs";
    static final String TEAM_SHEET = "tower-teams";
    static final String SCENARIO_SHEET = "tower-scenarios";
    private static final String PAGE = "tower-bench";

    private TowerBench() {
    }

    /**
     * What the command line asks.
     *
     * @param towers    the towers {@code --towers} names, by type or shop name, else every tower
     * @param scenarios the scenarios {@code --scenarios} names, else every one
     * @param teams     whether the teams are measured: for every tower, or when {@code --teams} asks
     * @param search    the quick search {@code --quick} asks for, else a full run's
     * @param stores    whether the run stores what it measures: neither quick nor of some scenarios only
     */
    record Options(List<TowerFactory.Type> towers, List<Scenario> scenarios, boolean teams, CapacitySearch search,
                   boolean stores) {

        static Options of(String[] args) {
            Set<String> onlyTowers = option(args, "--towers");
            Set<String> onlyScenarios = option(args, "--scenarios");
            boolean quick = Arrays.asList(args).contains("--quick");
            List<TowerFactory.Type> types = Arrays.stream(TowerFactory.Type.values())
                    .filter(type -> onlyTowers.isEmpty() || onlyTowers.contains(type.name().toLowerCase(Locale.ROOT))
                            || onlyTowers.contains(type.displayName().toLowerCase(Locale.ROOT)))
                    .toList();
            List<Scenario> scenarios = BenchScenarios.all().stream()
                    .filter(scenario -> onlyScenarios.isEmpty() || onlyScenarios.contains(scenario.name())).toList();
            boolean teams = onlyTowers.isEmpty() || Arrays.asList(args).contains("--teams");
            return new Options(types, scenarios, teams, quick ? CapacitySearch.quick() : CapacitySearch.full(),
                    !quick && onlyScenarios.isEmpty());
        }

        private static Set<String> option(String[] args, String name) {
            for (int i = 0; i + 1 < args.length; i++) {
                if (args[i].equals(name)) {
                    return Set.of(args[i + 1].toLowerCase(Locale.ROOT).split(","));
                }
            }
            return Set.of();
        }
    }

    /** Measures the towers asked for, prints what each holds, and stores the sheets and the page of a full run. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Options options = Options.of(args);
        if (options.towers().size() < TowerFactory.Type.values().length) {
            ReportPage.sayIfOlder(SHEET, EnemyPowerReport.SHEET, "the towers this run does not measure keep rows weighed"
                    + " with the enemies as they were");
        }
        WalkerWeights weights = WalkerWeights.stored();
        CapacityMeter meter = new CapacityMeter(options.search(), options.scenarios(), weights);
        BenchPage page = new BenchPage(options.scenarios(), weights);
        long started = System.nanoTime();

        List<List<String>> rows = new ArrayList<>();
        for (TowerFactory.Type type : options.towers()) {
            List<List<String>> measured = page.rows(type, meter.measured(type));
            ReportPage.say(String.format(Locale.ROOT, "%n== %s (%s), %d builds", type.displayName(), type, measured.size()));
            ReportPage.say(String.join(" ", BenchPage.printed(page.header())));
            measured.forEach(row -> ReportPage.say(String.join(" ", BenchPage.printed(row))));
            rows.addAll(measured);
        }
        List<List<String>> pairs = BenchPage.pairRows(meter.paired(options.towers()));
        ReportPage.say(String.format(Locale.ROOT, "%n== Pairs%n%s", String.join(" ", page.pairHeader())));
        pairs.forEach(row -> ReportPage.say(String.join(" ", row)));
        List<List<String>> keptTeams = options.teams() ? List.of() : stored(TEAM_SHEET, page.teamHeader());
        boolean measuresTeams = options.teams() || options.stores() && keptTeams.isEmpty();
        List<List<String>> teams = measuresTeams
                ? BenchPage.teamRows(new TeamMeter(options.search(), options.scenarios(), weights).teams()) : keptTeams;
        if (measuresTeams) {
            ReportPage.say(String.format(Locale.ROOT, "%n== Teams%n%s", String.join(" ", page.teamHeader())));
            teams.forEach(row -> ReportPage.say(String.join(" ", row)));
        } else {
            ReportPage.say(String.format(Locale.ROOT, "%nTeams not measured: --teams measures them"));
        }
        List<List<String>> described = page.scenarioRows(meter.described());
        ReportPage.say(String.format(Locale.ROOT, "%n== Scenarios"));
        described.forEach(row -> ReportPage.say(String.join(" ", row)));
        ReportPage.say(String.format(Locale.ROOT, "%nMeasured in %d s", (System.nanoTime() - started) / 1_000_000_000L));
        if (!options.stores()) {
            ReportPage.say("A partial or quick run stores nothing.");
            return;
        }
        Set<String> replaced = options.towers().stream().map(Enum::name).collect(Collectors.toSet());
        ReportPage.Table towers = page.towers(merged(SHEET, page.header(), rows, row -> replaced.contains(row.getFirst())));
        ReportPage.Table pairTable = page.pairs(merged(PAIR_SHEET, page.pairHeader(), pairs,
                row -> replaced.contains(row.get(0)) || replaced.contains(row.get(2))));
        ReportPage.Table teamTable = page.teams(teams);
        ReportPage.Table scenarioTable = BenchPage.scenarios(described);
        ReportPage.store(SHEET, towers);
        ReportPage.store(PAIR_SHEET, pairTable);
        if (measuresTeams) {
            ReportPage.store(TEAM_SHEET, teamTable);
        }
        ReportPage.store(SCENARIO_SHEET, scenarioTable);
        ReportPage.publish(PAGE, BenchPage.TITLE, BenchPage.INTRO, List.of(scenarioTable, towers, pairTable, teamTable));
        ReportPage.say("Stored in " + ReportPage.FOLDER);
    }

    /** The stored rows of {@code sheet} that are not {@code replaced}, then {@code fresh}; only {@code fresh} when the sheet's columns changed. */
    private static List<List<String>> merged(String sheet, List<String> header, List<List<String>> fresh,
                                             Predicate<List<String>> replaced) {
        List<List<String>> rows = new ArrayList<>(stored(sheet, header).stream().filter(row -> !replaced.test(row)).toList());
        rows.addAll(fresh);
        List<String> order = Arrays.stream(TowerFactory.Type.values()).map(Enum::name).toList();
        rows.sort(Comparator.comparingInt(row -> order.indexOf(row.getFirst())));
        return rows;
    }

    /** The rows stored in {@code sheet} under this {@code header}; none when it is missing or its columns changed. */
    private static List<List<String>> stored(String sheet, List<String> header) {
        if (!Files.exists(ReportPage.FOLDER.resolve(sheet + ".tsv"))) {
            return List.of();
        }
        List<List<String>> stored = ReportPage.load(sheet);
        return !stored.isEmpty() && stored.getFirst().equals(header) ? stored.subList(1, stored.size()) : List.of();
    }
}
