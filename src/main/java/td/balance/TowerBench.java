package td.balance;

import ch.qos.logback.classic.Level;
import td.MeasuringRun;
import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.HouseCaster;
import td.balance.BenchScenarios.Scenario;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Measures the towers themselves: each build of each tower stands alone on a winding lane, in the real engine,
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
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench -Dexec.args="--towers sniper,burst"
 * </pre>
 *
 * {@code --full} measures every tower, the pairs and the teams, and stores {@code towers.tsv},
 * {@code node-fights.tsv} ({@link CounterMeter}), {@code tower-pairs.tsv}, {@code tower-teams.tsv}, {@code tower-scenarios.tsv} and {@code tower-bench.html} in
 * {@code target/balance/}. {@code --towers} replaces only those towers' rows and keeps the stored pairs and teams, whose
 * search takes most of a run; {@code --teams} measures those too. {@code --nodes} measures of those towers only the
 * builds that own one of the nodes, which are all that a change to them can move. {@code --scenarios} prints and stores
 * nothing. It reads the enemy stage's {@code bench-enemies.tsv}.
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
     * @param nodes     the nodes {@code --nodes} names; every build is measured without it
     * @param scenarios the scenarios {@code --scenarios} names, else every one that has a weight in the mix
     * @param together  whether the pairs and the teams are measured: when {@code --full} or {@code --teams} asks
     * @param stores    whether the run stores what it measures: not when it is of some scenarios only
     */
    record Options(List<TowerFactory.Type> towers, Set<String> nodes, List<Scenario> scenarios, boolean together,
                   boolean stores) {

        static Options of(String[] args) {
            ToolArguments given = ToolArguments.of(args, Set.of("--towers", "--nodes", "--scenarios"), Set.of("--full", "--teams"))
                    .scopedBy("--towers");
            Set<String> onlyTowers = given.words("--towers");
            Set<String> onlyScenarios = given.words("--scenarios");
            List<TowerFactory.Type> types = Arrays.stream(TowerFactory.Type.values())
                    .filter(type -> onlyTowers.isEmpty() || onlyTowers.contains(type.name().toLowerCase(Locale.ROOT))
                            || onlyTowers.contains(type.displayName().toLowerCase(Locale.ROOT)))
                    .toList();
            List<Scenario> scenarios = onlyScenarios.isEmpty() ? BenchScenarios.weighted() : BenchScenarios.all().stream()
                    .filter(scenario -> onlyScenarios.contains(scenario.name())).toList();
            Set<String> nodes = given.words("--nodes");
            Set<String> known = types.stream().flatMap(type -> BenchLane.treeOf(type).nodes().stream()).map(UpgradeNode::id)
                    .collect(Collectors.toSet());
            if (types.isEmpty() || scenarios.isEmpty() || !known.containsAll(nodes)) {
                throw new IllegalArgumentException("No tower, scenario or node of those towers is called that: " + String.join(" ", args));
            }
            return new Options(types, nodes, scenarios, given.has("--full") || given.has("--teams"), onlyScenarios.isEmpty());
        }

        /** Whether a run of these measures {@code build}. */
        boolean asks(Build build) {
            return this.nodes.isEmpty() || build.owned().stream().anyMatch(this.nodes::contains);
        }
    }

    /** Measures the towers asked for, prints what each holds, and stores the sheets and the page of a full run. */
    public static void main(String[] args) {
        MeasuringRun.begin(TowerBench.class, Level.WARN, ReportPage::say);
        Options options = Options.of(args);
        if (options.towers().size() < TowerFactory.Type.values().length) {
            ReportPage.sayIfOlder(SHEET, EnemyPowerReport.SHEET, "the towers this run does not measure keep rows weighed"
                    + " with the enemies as they were");
        }
        WalkerWeights weights = WalkerWeights.stored();
        CapacityMeter meter = new CapacityMeter(CapacitySearch.standard(), options.scenarios(), weights, HouseCaster.OFF);
        BenchPage page = new BenchPage(options.scenarios(), weights);
        long started = System.nanoTime();

        List<List<String>> rows = new ArrayList<>();
        for (TowerFactory.Type type : options.towers()) {
            List<List<String>> measured = page.rows(type, meter.measured(type, options::asks));
            ReportPage.say(String.format(Locale.ROOT, "%n== %s (%s), %d builds", type.displayName(), type, measured.size()));
            ReportPage.say(String.join(" ", BenchPage.printed(page.header())));
            measured.forEach(row -> ReportPage.say(String.join(" ", BenchPage.printed(row))));
            rows.addAll(measured);
        }
        List<List<String>> pairs = List.of();
        List<List<String>> teams = List.of();
        if (options.together()) {
            pairs = BenchPage.pairRows(meter.paired(options.towers()));
            ReportPage.say(String.format(Locale.ROOT, "%n== Pairs%n%s", String.join(" ", page.pairHeader())));
            pairs.forEach(row -> ReportPage.say(String.join(" ", row)));
            teams = BenchPage.teamRows(new TeamMeter(CapacitySearch.standard(), options.scenarios(), weights).teams());
            ReportPage.say(String.format(Locale.ROOT, "%n== Teams%n%s", String.join(" ", page.teamHeader())));
            teams.forEach(row -> ReportPage.say(String.join(" ", row)));
        } else {
            ReportPage.say(String.format(Locale.ROOT, "%nPairs and teams not measured: --teams measures them"));
        }
        List<List<String>> described = page.scenarioRows(new CapacityMeter(CapacitySearch.standard(),
                options.stores() ? BenchScenarios.all() : options.scenarios(), weights, HouseCaster.OFF).described(), atFullRun(options));
        ReportPage.say(String.format(Locale.ROOT, "%n== Scenarios"));
        described.forEach(row -> ReportPage.say(String.join(" ", row)));
        ReportPage.say(String.format(Locale.ROOT, "%nMeasured in %d s", (System.nanoTime() - started) / 1_000_000_000L));
        if (!options.stores()) {
            ReportPage.say("A run of some scenarios stores nothing.");
            return;
        }
        ReportPage.Table fights = ReportPage.Table.of("What a node does to one enemy", CounterMeter.HEADER, CounterMeter.rows());
        sayIfPartnersMoved(described);
        Set<String> replaced = options.towers().stream().map(Enum::name).collect(Collectors.toSet());
        Set<List<String>> builds = rows.stream().map(TowerBench::buildOf).collect(Collectors.toSet());
        ReportPage.Table towers = page.towers(merged(SHEET, page.header(), rows, row -> options.nodes().isEmpty()
                ? replaced.contains(row.getFirst()) : builds.contains(buildOf(row))));
        ReportPage.Table pairTable = page.pairs(merged(PAIR_SHEET, page.pairHeader(), pairs, row -> options.together()
                && (replaced.contains(row.get(0)) || replaced.contains(row.get(2)))));
        ReportPage.Table teamTable = page.teams(options.together() ? teams : ReportPage.rows(TEAM_SHEET, page.teamHeader()));
        ReportPage.Table scenarioTable = BenchPage.scenarios(described);
        ReportPage.store(SHEET, towers);
        ReportPage.store(CounterMeter.SHEET, fights);
        if (options.together()) {
            ReportPage.store(PAIR_SHEET, pairTable);
            ReportPage.store(TEAM_SHEET, teamTable);
        }
        ReportPage.store(SCENARIO_SHEET, scenarioTable);
        ReportPage.Table against = page.against(towers.rows(), teamTable.rows());
        ReportPage.say(String.format(Locale.ROOT, "%n== Against real enemies: health each figure ends at, in times the game's%n%s",
                String.join(" ", against.header())));
        against.rows().stream().filter(row -> options.towers().stream().anyMatch(type -> type.displayName().equals(row.getFirst())))
                .forEach(row -> ReportPage.say(String.join(" ", row)));
        ReportPage.publish(PAGE, BenchPage.TITLE, BenchPage.INTRO, List.of(scenarioTable, towers, pairTable, teamTable, against));
        ReportPage.say("Stored in " + ReportPage.FOLDER);
    }

    /** What the partners held of each scenario when every tower was last measured; none when that is this run. */
    private static Map<String, String> atFullRun(Options options) {
        if (options.nodes().isEmpty() && options.towers().size() == TowerFactory.Type.values().length) {
            return Map.of();
        }
        int then = BenchPage.SCENARIO_HEADER.indexOf("at the full run");
        return ReportPage.rows(SCENARIO_SHEET, BenchPage.SCENARIO_HEADER).stream()
                .collect(Collectors.toMap(List::getFirst, row -> row.get(then)));
    }

    /**
     * Says so when the partners hold other than they did when every tower was last measured: a build is worth what it adds
     * to them, and the rows of the towers not measured since were measured beside the old ones.
     */
    static void sayIfPartnersMoved(List<List<String>> scenarioRows) {
        int now = BenchPage.SCENARIO_HEADER.indexOf("partners");
        if (scenarioRows.stream().anyMatch(row -> TowerSheet.weightOf(row.getFirst().replace(BenchScenarios.BESIDE_MARK, "")) > 0
                && !row.get(now).equals(row.get(now + 1)))) {
            ReportPage.say("OLD ROWS: the partners every tower is weighed beside hold more or less than they did, so the rows of"
                    + " every tower not measured since are off. Run TowerBench --full before reading a price.");
        }
    }

    /** What tells a row of the build sheet from the others: the tower and the build's label. */
    private static List<String> buildOf(List<String> row) {
        return List.of(row.get(0), row.get(2));
    }

    /** The stored rows of {@code sheet} that are not {@code replaced}, then {@code fresh}; only {@code fresh} when the sheet's columns changed. */
    private static List<List<String>> merged(String sheet, List<String> header, List<List<String>> fresh,
                                             Predicate<List<String>> replaced) {
        List<List<String>> rows = new ArrayList<>(ReportPage.rows(sheet, header).stream().filter(row -> !replaced.test(row)).toList());
        rows.addAll(fresh);
        List<String> order = Arrays.stream(TowerFactory.Type.values()).map(Enum::name).toList();
        rows.sort(Comparator.comparingInt(row -> order.indexOf(row.getFirst())));
        return rows;
    }
}
