package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.BenchScenarios.Scenario;
import td.balance.CapacityMeter.BuildCapacity;
import td.balance.CapacityMeter.PairCapacity;
import td.balance.CapacityMeter.PairHold;
import td.balance.CapacityMeter.ScenarioCapacity;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.wave.WaveScript;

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
 * measured beside two fixed partners, and every two towers are measured as a pair against what each holds alone.
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench [-Dexec.args="--towers sniper,burst --quick"]
 * </pre>
 *
 * A full run stores {@code towers.tsv}, {@code tower-pairs.tsv}, {@code tower-scenarios.tsv} and
 * {@code tower-bench.html} in {@code target/balance/}; with {@code --towers} it replaces only those towers' rows.
 * {@code --scenarios} and {@code --quick} (one seed, a coarse search) print and store nothing. It reads the enemy
 * stage's {@code enemy-power.tsv}.
 */
public final class TowerBench {

    static final String SHEET = "towers";
    static final String PAIR_SHEET = "tower-pairs";
    static final String SCENARIO_SHEET = "tower-scenarios";
    private static final String PAGE = "tower-bench";
    private static final List<String> SCENARIO_HEADER = List.of("scenario", "wave", "enemy", "rank", "enemies", "walk s",
            "toughness", "walkers a point", "partners", "tests");

    private final List<Scenario> scenarios;
    private final WalkerWeights weights;

    TowerBench(List<Scenario> scenarios, WalkerWeights weights) {
        this.scenarios = List.copyOf(scenarios);
        this.weights = weights;
    }

    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Set<String> onlyTowers = option(args, "--towers");
        Set<String> onlyScenarios = option(args, "--scenarios");
        boolean quick = Arrays.asList(args).contains("--quick");
        List<TowerFactory.Type> types = Arrays.stream(TowerFactory.Type.values())
                .filter(type -> onlyTowers.isEmpty() || onlyTowers.contains(type.name().toLowerCase(Locale.ROOT))
                        || onlyTowers.contains(type.displayName().toLowerCase(Locale.ROOT)))
                .toList();
        List<Scenario> scenarios = BenchScenarios.all().stream()
                .filter(scenario -> onlyScenarios.isEmpty() || onlyScenarios.contains(scenario.name())).toList();
        WalkerWeights weights = WalkerWeights.stored();
        CapacityMeter meter = new CapacityMeter(quick ? CapacitySearch.quick() : CapacitySearch.full(), scenarios, weights);
        TowerBench bench = new TowerBench(scenarios, weights);
        long started = System.nanoTime();

        List<List<String>> rows = new ArrayList<>();
        for (TowerFactory.Type type : types) {
            List<List<String>> measured = bench.rows(type, meter.measured(type));
            System.out.printf(Locale.ROOT, "%n== %s (%s), %d builds%n", type.displayName(), type, measured.size());
            System.out.println(String.join(" ", printed(bench.header())));
            measured.forEach(row -> System.out.println(String.join(" ", printed(row))));
            rows.addAll(measured);
        }
        List<List<String>> pairs = pairRows(meter.paired(types));
        System.out.printf(Locale.ROOT, "%n== Pairs%n%s%n", String.join(" ", bench.pairHeader()));
        pairs.forEach(row -> System.out.println(String.join(" ", row)));
        List<List<String>> described = bench.scenarioRows(meter.described());
        System.out.printf(Locale.ROOT, "%n== Scenarios%n");
        described.forEach(row -> System.out.println(String.join(" ", row)));
        System.out.printf(Locale.ROOT, "%nMeasured in %d s%n", (System.nanoTime() - started) / 1_000_000_000L);
        if (quick || !onlyScenarios.isEmpty()) {
            System.out.println("A partial or quick run stores nothing.");
            return;
        }
        Set<String> replaced = types.stream().map(Enum::name).collect(Collectors.toSet());
        ReportPage.Table towers = ReportPage.Table.of("Every build of every tower",
                bench.header(), merged(SHEET, bench.header(), rows, row -> replaced.contains(row.getFirst())))
                .noted("""
                        Each scenario column is the build's capacity in Walkers: the toughest wave of that scenario it
                        holds alone with no leak. bare: the tower as bought. line: one node on the nodes it needs,
                        against <i>versus</i>, the same without it. full: every node up to a tier, the first member
                        of each cluster unless the build names another. without: a full tier less one node, against
                        <i>versus</i>, that tier whole; without-top: the same in the whole tree. A column ending in + is fought beside the two partners and
                        counts what all three hold.""");
        ReportPage.Table pairTable = ReportPage.Table.of("Every two towers side by side", bench.pairHeader(),
                merged(PAIR_SHEET, bench.pairHeader(), pairs,
                        row -> replaced.contains(row.get(0)) || replaced.contains(row.get(2))))
                .noted("""
                        What two towers on neighbouring cells hold together, what they hold each alone on the same
                        cells added up, and the first over the second: above 1 they help each other, below 1 they get
                        in each other's way or waste hits on the same enemy.""")
                .heating(meter.shared().stream().map(scenario -> scenario.name() + " synergy").toArray(String[]::new));
        ReportPage.Table scenarioTable = ReportPage.Table.of("The scenarios", SCENARIO_HEADER, described).noted("""
                walk s: the seconds its first enemy takes to cross the lane. toughness: how many times as tough as a Walker of its rank the enemy stage found the enemy, per point
                of health. walkers a point: the Walkers one point of health on every enemy of the wave is worth.
                partners: what the two partners hold with no subject, in Walkers.""");
        ReportPage.store(SHEET, towers);
        ReportPage.store(PAIR_SHEET, pairTable);
        ReportPage.store(SCENARIO_SHEET, scenarioTable);
        ReportPage.publish(PAGE, "Tower bench", """
                Stage 3 of the balance pipeline, its raw measurements: every build of every tower in the real engine,
                against fixed waves whose enemies' health is searched for the most the build holds. Click a column to
                sort.""", List.of(scenarioTable, towers, pairTable));
        System.out.println("Stored in " + ReportPage.FOLDER);
    }

    private static Set<String> option(String[] args, String name) {
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals(name)) {
                return Set.of(args[i + 1].toLowerCase(Locale.ROOT).split(","));
            }
        }
        return Set.of();
    }

    /** The stored rows of {@code sheet} that are not {@code replaced}, then {@code fresh}; only {@code fresh} when the sheet's columns changed. */
    private static List<List<String>> merged(String sheet, List<String> header, List<List<String>> fresh,
                                             Predicate<List<String>> replaced) {
        List<List<String>> rows = new ArrayList<>();
        if (Files.exists(ReportPage.FOLDER.resolve(sheet + ".tsv"))) {
            List<List<String>> stored = ReportPage.load(sheet);
            if (!stored.isEmpty() && stored.getFirst().equals(header)) {
                stored.stream().skip(1).filter(row -> !replaced.test(row)).forEach(rows::add);
            }
        }
        rows.addAll(fresh);
        List<String> order = Arrays.stream(TowerFactory.Type.values()).map(Enum::name).toList();
        rows.sort(Comparator.comparingInt(row -> order.indexOf(row.getFirst())));
        return rows;
    }

    /** The columns of the build sheet: who the build is, then a column for each scenario, then what it owns. */
    List<String> header() {
        List<String> header = new ArrayList<>(List.of("tower", "name", "build", "role", "node", "nodeName", "tier", "versus",
                "cost"));
        this.scenarios.forEach(scenario -> header.add(scenario.name()));
        header.add("owned");
        return header;
    }

    /** One row for each build of {@code type}: what it holds of every scenario, in Walkers. */
    List<List<String>> rows(TowerFactory.Type type, List<BuildCapacity> capacities) {
        List<List<String>> rows = new ArrayList<>();
        for (BuildCapacity capacity : capacities) {
            List<String> row = new ArrayList<>(List.of(type.name(), type.displayName(), capacity.build().label(),
                    capacity.build().role(), capacity.build().node(),
                    capacity.node().map(UpgradeNode::displayName).orElse(""),
                    capacity.node().map(weighed -> String.valueOf(weighed.tier())).orElse(""), capacity.build().versus(),
                    String.valueOf(capacity.build().cost())));
            capacity.walkers().forEach(walkers -> row.add(walkers(walkers)));
            row.add(String.join(" ", capacity.build().owned()));
            rows.add(row);
        }
        return rows;
    }

    /** {@code row} as the console shows it: without the owned nodes, in columns. */
    static List<String> printed(List<String> row) {
        List<String> cells = new ArrayList<>();
        for (int i = 0; i < row.size() - 1; i++) {
            int width = switch (i) {
                case 0, 1, 5 -> 0;
                case 2, 7 -> -40;
                case 3 -> -8;
                case 4 -> -28;
                default -> 8;
            };
            if (width != 0) {
                cells.add(String.format(Locale.ROOT, "%" + width + "s", row.get(i)));
            }
        }
        return cells;
    }

    /** The columns of the pair sheet: the two builds, then what they hold of each scenario pairs fight. */
    List<String> pairHeader() {
        List<String> header = new ArrayList<>(List.of("tower", "build", "with", "withBuild", "cost"));
        for (Scenario scenario : BenchScenarios.paired(this.scenarios)) {
            header.addAll(List.of(scenario.name(), scenario.name() + " apart", scenario.name() + " synergy"));
        }
        return header;
    }

    /** One row for each pair of builds. */
    static List<List<String>> pairRows(List<PairCapacity> pairs) {
        List<List<String>> rows = new ArrayList<>();
        for (PairCapacity pair : pairs) {
            List<String> row = new ArrayList<>(List.of(pair.first().type().name(), pair.first().build().label(),
                    pair.second().type().name(), pair.second().build().label(),
                    String.valueOf(pair.first().build().cost() + pair.second().build().cost())));
            for (PairHold hold : pair.holds()) {
                row.addAll(List.of(walkers(hold.together()), walkers(hold.apart()), ReportPage.number(hold.synergy())));
            }
            rows.add(row);
        }
        return rows;
    }

    /** One row for each scenario: its wave, what its enemy weighs, and what the partners hold of it by themselves. */
    List<List<String>> scenarioRows(List<ScenarioCapacity> described) {
        return described.stream().map(capacity -> {
            Scenario scenario = capacity.scenario();
            return List.of(scenario.name(),
                    "w" + scenario.spacing() + " " + WaveScript.underRank(scenario.rank(), scenario.count() + " "
                            + scenario.affix().map(added -> added.word() + " ").orElse("") + scenario.kind()),
                    scenario.kind(), scenario.rank().name().toLowerCase(Locale.ROOT), String.valueOf(scenario.count()),
                    ReportPage.number(capacity.walkSeconds()), ReportPage.number(this.weights.toughnessOf(scenario)),
                    String.format(Locale.ROOT, "%.4f", this.weights.walkersAPoint(scenario)),
                    capacity.partners().map(TowerBench::walkers).orElse("-"), scenario.tests());
        }).toList();
    }

    private static String walkers(double value) {
        return Double.isInfinite(value) ? "inf" : String.format(Locale.ROOT, "%.2f", value);
    }
}
