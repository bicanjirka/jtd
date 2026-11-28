package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.NodePricer.Cluster;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeTree;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Stage 3 of the balance pipeline, judged: what the bench measured, turned into prices and verdicts.
 *
 * <p>A build's power is worth credits at the going rate, the power a credit buys of a bare tower. A tower's fair
 * price is its bare worth. A node's worth is its share of what its tree adds to the bare tower, and its price is that
 * worth, rounded, at the same rate in every tier: a later node costs more only by doing more. Each tier's total is
 * then set against the same tier of the other towers, which is where a tier whose nodes do too little or too much
 * shows. The towers' roles, the
 * balance inside each cluster, towers that pay better than every rival, and pairs that hold far more together than
 * apart are each a table with a verdict. A node that moves nothing measured is listed as unmeasured and keeps its
 * price.
 *
 * <p>Run it after the bench, which stores what this reads.
 */
public final class TowerReport {

    static final String PRICE_SHEET = "tower-prices";
    static final String STAGE_SHEET = "tower-stages";
    private static final String PAGE = "towers";

    private TowerReport() {
    }

    /** Judges the stored bench sheets, stores the prices and stages, and writes the page. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Optional<String> only = towerNamed(args);
        TowerSheet sheet = TowerSheet.stored();
        Map<String, List<Cluster>> clusters = new LinkedHashMap<>();
        for (String tower : sheet.towers()) {
            UpgradeTree tree = TowerBench.treeOf(TowerFactory.Type.valueOf(tower));
            List<Cluster> found = new ArrayList<>();
            tree.fork().ifPresent(fork -> found.add(new Cluster(fork.name(), fork.memberIds(), true)));
            tree.clusters().forEach(cluster -> found.add(new Cluster(cluster.name(), cluster.memberIds(), false)));
            clusters.put(tower, found);
        }
        NodePricer pricer = new NodePricer(sheet, clusters);
        TowerPage report = new TowerPage(sheet, pricer, new TowerJudge(sheet, pricer), ReportPage.load(TowerBench.PAIR_SHEET));
        List<ReportPage.Table> tables = new ArrayList<>(report.tables());
        Optional<TowerRounds> rounds = TowerRounds.stored(sheet);
        rounds.ifPresentOrElse(byRound -> {
            Map<String, List<Integer>> proposal = byRound.proposed();
            tables.add(byRound.table());
            tables.add(byRound.proposal(proposal));
            tables.add(byRound.withGates(proposal));
            ReportPage.store(TowerRounds.SHEET, byRound.table());
        }, () -> System.out.println("No " + TowerRounds.LEVEL + " rounds in " + WavePowerReport.SHEET
                + ".tsv: run WavePowerReport for the Rounds tables"));
        ReportPage.Table findings = TowerPage.findings(tables);
        ReportPage.store(PRICE_SHEET, report.prices());
        ReportPage.store(STAGE_SHEET, tables.get(1));
        List<ReportPage.Table> page = new ArrayList<>(List.of(findings));
        page.addAll(tables);
        ReportPage.publish(PAGE, "Towers", String.format(Locale.ROOT, """
                Stage 3 of the balance pipeline, judged. A build's <b>power</b> is the Walkers of a mixed wave it adds to
                two fixed partners; its <b>worth</b> is that power in credits at the going rate of %.3f Walkers a credit,
                what the judged towers sell bare. Every table ends in a verdict; the first table gathers the ones that
                break a rule. Click a column to sort.""", sheet.rate()), page);
        System.out.printf(Locale.ROOT, "Going rate: %.3f Walkers of a mixed wave a credit%n%n", sheet.rate());
        only.ifPresentOrElse(tower -> page.forEach(table -> print(table.onlyOf(tower))), () -> printWhole(tables, findings));
    }

    /** Prints the tables a retune reads first, the findings and a tally of every table's verdicts. */
    private static void printWhole(List<ReportPage.Table> tables, ReportPage.Table findings) {
        print(tables.get(0));
        print(tables.get(1));
        print(findings);
        tables.stream().filter(table -> table.title().contains("Rounds") || table.title().contains("gates"))
                .forEach(TowerReport::print);
        tables.stream().filter(table -> table.header().getLast().equals("verdict"))
                .forEach(table -> System.out.printf(Locale.ROOT, "%-34s %s%n", table.title(), tally(table)));
        System.out.println("Stored in " + ReportPage.FOLDER + ": " + PRICE_SHEET + ".tsv, " + STAGE_SHEET + ".tsv, "
                + PAGE + ".html");
    }

    /**
     * The tower {@code --tower} names, by its type or its shop name in any case: the run then prints only that tower's
     * rows of every table, and still stores and publishes them whole.
     */
    private static Optional<String> towerNamed(String[] args) {
        List<String> given = List.of(args);
        int at = given.indexOf("--tower");
        if (at < 0 || at + 1 >= given.size()) {
            return Optional.empty();
        }
        String named = given.get(at + 1).toLowerCase(Locale.ROOT);
        return Stream.of(TowerFactory.Type.values())
                .filter(type -> type.name().toLowerCase(Locale.ROOT).equals(named)
                        || type.displayName().toLowerCase(Locale.ROOT).equals(named))
                .map(TowerFactory.Type::name).findFirst();
    }

    private static void print(ReportPage.Table table) {
        if (table.rows().isEmpty()) {
            return;
        }
        System.out.println("== " + table.title());
        System.out.println(String.join(" | ", table.header()));
        table.rows().forEach(row -> System.out.println(String.join(" | ", row)));
        System.out.println();
    }

    /** How many of {@code table}'s verdicts are of each kind. */
    private static String tally(ReportPage.Table table) {
        Map<String, Long> kinds = table.rows().stream()
                .collect(Collectors.groupingBy(row -> kindOf(row.getLast()), LinkedHashMap::new, Collectors.counting()));
        return kinds.entrySet().stream().map(kind -> kind.getValue() + " " + kind.getKey()).collect(Collectors.joining(", "));
    }

    private static String kindOf(String verdict) {
        return Stream.of("BREACH", "DOMINANT", "WARN", "UNMEASURED", ReportPage.OK, TowerJudge.NOT_JUDGED)
                .filter(verdict::startsWith).findFirst().orElse(verdict);
    }
}
