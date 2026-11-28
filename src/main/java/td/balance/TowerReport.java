package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.NodePricer.Cluster;
import td.balance.NodePricer.NodePrice;
import td.balance.NodePricer.NodeWorth;
import td.balance.TowerJudge.ClusterStanding;
import td.balance.TowerJudge.MemberStanding;
import td.balance.TowerJudge.RoleCheck;
import td.balance.TowerJudge.StageStanding;
import td.balance.TowerJudge.StrategyStanding;
import td.balance.TowerJudge.TierCost;
import td.balance.TowerJudge.TowerPrice;
import td.balance.TowerSheet.Held;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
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
    private static final String NONE = "-";

    private final TowerSheet sheet;
    private final NodePricer pricer;
    private final TowerJudge judge;
    private final List<List<String>> pairs;

    TowerReport(TowerSheet sheet, Map<String, List<Cluster>> clusters, List<List<String>> pairs) {
        this.sheet = sheet;
        this.pricer = new NodePricer(sheet, clusters);
        this.judge = new TowerJudge(sheet, this.pricer);
        this.pairs = List.copyOf(pairs);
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
        TowerReport report = new TowerReport(sheet, clusters, ReportPage.load(TowerBench.PAIR_SHEET));
        List<ReportPage.Table> tables = new ArrayList<>(List.of(report.towers(), report.stages(), report.roles(),
                report.profiles(), report.tiers(), report.nodes(), report.clusterPicks(), report.strategies(),
                report.synergies()));
        Optional<TowerRounds> rounds = TowerRounds.stored(sheet);
        rounds.ifPresentOrElse(byRound -> {
            Map<String, List<Integer>> proposal = byRound.proposed();
            tables.add(byRound.table());
            tables.add(byRound.proposal(proposal));
            tables.add(byRound.withGates(proposal));
            ReportPage.store(TowerRounds.SHEET, byRound.table());
        }, () -> System.out.println("No " + TowerRounds.LEVEL + " rounds in " + WavePowerReport.SHEET
                + ".tsv: run WavePowerReport for the Rounds tables"));
        ReportPage.Table findings = report.findings(tables);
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

    /** Every tower's price against its bare worth, and what its whole tree comes to. */
    ReportPage.Table towers() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            Held bare = this.sheet.bare(tower);
            Held top = this.judge.best(tower, this.sheet.topStage(tower));
            TowerPrice price = this.judge.price(tower);
            rows.add(List.of(tower, bare.name(), String.valueOf(bare.cost()), ReportPage.number(this.sheet.power(bare)),
                    ReportPage.number(this.sheet.worth(bare)), String.valueOf(price.suggested()), top.label(),
                    String.valueOf(top.cost()), ReportPage.number(this.sheet.worth(top)), ReportPage.number(this.judge.value(top)),
                    String.valueOf(price.topSuggested()), ReportPage.number(this.sheet.worth(top) / price.topSuggested()),
                    price.verdict()));
        }
        return ReportPage.Table.of("Tower prices", List.of("tower", "name", "price", "power", "fair", "suggested", "top build",
                "top cost", "top worth", "top value", "top suggested", "value then", "verdict"), rows).noted("""
                power: the Walkers of a mixed wave the bare tower adds to the partners. fair: that power in credits
                at the going rate. suggested: the price it has when that is near its fair one, else the fair one as
                a round number. top build: its best way to buy the whole tree, what that costs now, what it is
                worth, and value, worth over cost: under 1 the tree costs more than the same power bought as bare
                towers. top suggested and value then: the same build at
                the suggested tower and node prices.""").heating("top value", "value then");
    }

    /** Every tower at every stage it is bought to, by its best build: what a credit buys there, against its rivals. */
    ReportPage.Table stages() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (int stage = -1; stage <= this.sheet.topStage(tower); stage++) {
                StageStanding standing = this.judge.stage(tower, stage);
                Held best = standing.best();
                rows.add(List.of(tower, best.name(), String.valueOf(stage), stageName(stage), best.label(),
                        String.valueOf(best.cost()), ReportPage.number(this.sheet.power(best)),
                        ReportPage.number(this.sheet.worth(best)), ReportPage.number(this.judge.value(best)),
                        ReportPage.number(standing.against()), listed(standing.bestAt()), standing.verdict()));
            }
        }
        return ReportPage.Table.of("Stages", List.of("tower", "name", "stage", "bought to", "build", "cost", "power", "worth",
                "value", "vs rivals", "best buy against", "verdict"), rows).noted("""
                One row for each tier a tower is bought whole to, by the build of that tier that pays best. value:
                worth over cost. vs rivals: its value over the median of the judged towers bought to the same tier.
                best buy against: the scenarios where no judged tower of that tier holds more for a credit alone.""")
                .heating("value", "vs rivals");
    }

    /**
     * Every strategy a tower's retune named, set against that tower's other strategies: what a credit of it buys, where
     * it holds the most for a credit, and whether it is the answer to everything or pays far less than a sibling.
     */
    ReportPage.Table strategies() {
        List<List<String>> rows = new ArrayList<>();
        for (StrategyStanding standing : this.judge.strategies()) {
            Held strategy = standing.build();
            List<String> row = new ArrayList<>(List.of(strategy.tower(), strategy.label(), String.valueOf(strategy.cost()),
                    ReportPage.number(this.sheet.power(strategy)), ReportPage.number(this.judge.value(strategy))));
            this.sheet.scenarios().forEach(scenario -> row.add(ReportPage.number(
                    100 * strategy.alone(scenario) / strategy.cost())));
            row.add(listed(standing.leads()));
            row.add(standing.verdict());
            rows.add(row);
        }
        List<String> header = new ArrayList<>(List.of("tower", "strategy", "cost", "power", "value"));
        this.sheet.scenarios().forEach(scenario -> header.add(scenario + " /100"));
        header.addAll(List.of("leads in", "verdict"));
        return ReportPage.Table.of("Strategies", header, rows).noted("""
                The builds a tower's retune named (StrategyBuilds), each bought whole at its own cost. value: worth over
                cost. /100: Walkers held alone for 100 credits. leads in: the scenarios where it holds the most for a
                credit of the tower's strategies. A strategy is the go-to when it leads most of a mixed wave, and weak
                when it pays well under the best of its siblings.""").heating("value");
    }

    /** Every rule a tower's role sets, at every stage, in every scenario it names. */
    ReportPage.Table roles() {
        List<List<String>> rows = new ArrayList<>();
        for (RoleCheck check : this.judge.roles()) {
            String subject = check.rule().subject();
            TowerJudge.Rival rival = this.judge.closest(check);
            rows.add(List.of(check.rule().claim(), this.sheet.bare(subject).name(), stageName(check.stage()), check.scenario(),
                    ReportPage.number(this.judge.perCredit(subject, check.stage(), check.scenario()) * 100),
                    ReportPage.number(this.judge.most(subject, check.stage(), check.scenario())), rival.name(),
                    ReportPage.number(rival.perCredit() * 100), ReportPage.number(rival.most()), check.verdict()));
        }
        return ReportPage.Table.of("Roles", List.of("rule", "tower", "bought to", "scenario", "per 100 credits", "alone",
                "strongest rival", "its per 100 credits", "its alone", "verdict"), rows).noted("""
                Each rule compares what a credit holds alone, by each tower's best build of the same tier: towers
                cost up to three times each other, so a tower is the top of its role when a credit spent on it holds
                the most there. per 100 credits and alone: the subject's Walkers held, for 100 credits and in all. The
                rival shown is the one that most breaks the rule, or comes closest to.""");
    }

    /** What a credit holds alone of each scenario, for every tower at every stage, against the judged towers' median. */
    ReportPage.Table profiles() {
        List<List<String>> rows = new ArrayList<>();
        for (int stage = -1; stage <= this.sheet.topStage(); stage++) {
            for (String tower : this.sheet.towers()) {
                if (this.sheet.stage(tower, stage).isEmpty()) {
                    continue;
                }
                List<String> row = new ArrayList<>(List.of(stageName(stage), this.sheet.bare(tower).name()));
                for (String scenario : this.sheet.scenarios()) {
                    row.add(ReportPage.number(this.judge.profile(tower, stage, scenario)));
                }
                rows.add(row);
            }
        }
        List<String> header = new ArrayList<>(List.of("bought to", "tower"));
        header.addAll(this.sheet.scenarios());
        return ReportPage.Table.of("Profiles", header, rows).noted("""
                What a credit holds alone in each scenario, over the median of the judged towers bought to the same
                tier: 1 is the middle tower, 2 holds twice as much for the money, 0 lets something through at any
                health. A tower's row should be warm where its role is and cool elsewhere; a row warm everywhere is a
                tower with no weakness.""").heating(this.sheet.scenarios().toArray(String[]::new));
    }

    /** Every node: what it is worth alone, in its tier and in the whole tree, and the price that follows. */
    ReportPage.Table nodes() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            this.pricer.lines(tower).forEach(line -> rows.add(this.nodeRow(tower, line)));
        }
        return ReportPage.Table.of("Nodes", List.of("tower", "node", "name", "tier", "price", "alone", "in tier", "at top",
                "worth", "fair", "suggested", "share", "moves", "verdict"), rows).noted("""
                alone, in tier, at top: the credits of power the node adds on only the nodes it needs, to its tier
                bought whole, and to the whole tree; a node others need is not credited with them. Nodes multiply
                each other, so those grow with the build and add up to more than the tree. worth: the mean of the
                node's share of what its tier adds to the tiers below it, which is what it gives when bought, and its
                share of what the whole tree adds to the bare tower, which is what it gives in the end; a tower's
                worths add up to its tree. fair: worth as a multiple of five, at the same rate in every tier, and five at
                the least. suggested: the fair price; the
                members of a cluster and the sides of a fork are switched for free, so they share the dearest
                member's. share: the part of the whole tree's power lost without it. moves: the scenarios it changes
                most at the top, alone.""");
    }

    private List<String> nodeRow(String tower, Held line) {
        NodeWorth worth = this.pricer.worth(tower, line);
        NodePrice price = this.pricer.price(tower, line);
        return List.of(tower, line.node(), line.nodeName(), line.tier(), String.valueOf(price.now()),
                ReportPage.number(worth.alone()), number(worth.inTier()), number(worth.atTop()),
                ReportPage.number(worth.worth()), fair(price), String.valueOf(price.suggested()),
                ReportPage.number(worth.share()), this.moves(tower, line.node()), price.verdict());
    }

    /** What each tier of each tower's best whole tree costs, now and as suggested, against its rivals. */
    ReportPage.Table tiers() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (int tier = 0; tier <= this.sheet.topStage(tower); tier++) {
                TierCost cost = this.judge.tier(tower, tier);
                rows.add(List.of(tower, this.sheet.bare(tower).name(), UpgradeTier.nameOf(tier),
                        String.valueOf(cost.nodes().size()), ReportPage.number(cost.cost()),
                        ReportPage.number(cost.suggested()), ReportPage.number(cost.mine()),
                        ReportPage.number(cost.vsRivals()), cost.verdict()));
            }
        }
        return ReportPage.Table.of("Tiers", List.of("tower", "name", "tier", "nodes", "cost", "suggested", "tower prices",
                "vs rivals", "verdict"), rows).noted("""
                Each tier of the tower's best whole tree: how many nodes it buys there, what they cost now and at
                the suggested prices, that in suggested tower prices, and that over the median of the judged towers'
                same tier. Prices follow what nodes do, so a tier far from its rivals is one whose nodes do too little
                or too much for where they sit.""")
                .heating("vs rivals");
    }

    /** The scenarios the node changes most in the whole tree, alone. */
    private String moves(String tower, String node) {
        String text = this.pricer.moves(tower, node).entrySet().stream()
                .map(move -> move.getKey() + " " + ReportPage.times(move.getValue())).collect(Collectors.joining(", "));
        return text.isEmpty() ? NONE : text;
    }

    /** Every cluster and fork, member by member, as the whole tree holds with each. */
    ReportPage.Table clusterPicks() {
        List<List<String>> rows = new ArrayList<>();
        for (ClusterStanding standing : this.judge.clusters()) {
            for (MemberStanding member : standing.members()) {
                rows.add(List.of(standing.tower(),
                        standing.cluster().fork() ? "fork: " + standing.cluster().name() : standing.cluster().name(),
                        member.pick().name(), member.build().label(), String.valueOf(member.build().cost()),
                        ReportPage.number(this.sheet.power(member.build())), ReportPage.number(standing.vsBest(member)),
                        listed(member.ahead()), member.verdict()));
            }
        }
        return ReportPage.Table.of("Clusters and forks", List.of("tower", "cluster", "member", "build", "cost", "power",
                "vs best", "ahead at", "verdict"), rows).noted("""
                Each member of a cluster, and each side of a fork, in the whole tree bought with it. vs best: the
                power a credit of that build buys, over the best member's. ahead at: the scenarios where it adds
                clearly more than every other member. Members should sit within a band of each other and each be
                ahead somewhere.""").heating("vs best");
    }

    /** Every two towers side by side: what they hold together over what they hold apart. */
    ReportPage.Table synergies() {
        List<String> stored = this.pairs.getFirst();
        List<String> columns = stored.stream().filter(column -> column.endsWith(" synergy")).toList();
        List<List<String>> rows = new ArrayList<>();
        for (List<String> pair : this.pairs.subList(1, this.pairs.size())) {
            List<String> cells = columns.stream().map(column -> pair.get(stored.indexOf(column))).toList();
            TowerJudge.Synergy synergy = TowerJudge.synergy(pair.get(0), pair.get(2), cells);
            List<String> row = new ArrayList<>(pair.subList(0, 5));
            row.addAll(cells);
            row.add(ReportPage.number(synergy.mean()));
            row.add(synergy.verdict());
            rows.add(row);
        }
        List<String> header = new ArrayList<>(stored.subList(0, 5));
        header.addAll(columns);
        header.addAll(List.of("mean", "verdict"));
        List<String> heat = new ArrayList<>(columns);
        heat.add("mean");
        return ReportPage.Table.of("Synergies", header, rows).noted("""
                Two towers on neighbouring cells: what they hold together over what each holds alone, added up, by
                scenario, and the geometric mean. Above 1 they help each other; below 1 they waste hits on the same
                enemy or undo each other's work.""").heating(heat.toArray(String[]::new));
    }

    /** The rows of {@code tables} whose verdict breaks a rule, gathered. */
    ReportPage.Table findings(List<ReportPage.Table> tables) {
        List<List<String>> rows = new ArrayList<>();
        for (ReportPage.Table table : tables) {
            for (List<String> row : table.rows()) {
                String verdict = row.getLast();
                if (verdict.startsWith("BREACH") || verdict.startsWith("DOMINANT")) {
                    rows.add(List.of(table.title(), String.join(" / ", row.subList(0, Math.min(4, row.size() - 1))), verdict));
                }
            }
        }
        return ReportPage.Table.of("Breaches and dominant picks", List.of("table", "what", "verdict"), rows).noted("""
                Every row of the tables below that breaks a role, lowers a build or outclasses its rivals. Warnings
                (prices off, nodes weak or strong for their tier, unmeasured nodes) stay in their own tables.""");
    }

    /** The prices as the next stage and the retune read them: one row for each tower and each node. */
    ReportPage.Table prices() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            Held bare = this.sheet.bare(tower);
            double worth = this.sheet.worth(bare);
            TowerPrice price = this.judge.price(tower);
            rows.add(List.of(tower, "", bare.name(), "", String.valueOf(bare.cost()), ReportPage.number(worth),
                    String.valueOf(atLeastOne(worth)), String.valueOf(price.suggested()), price.verdict()));
            for (Held line : this.pricer.lines(tower)) {
                NodePrice node = this.pricer.price(tower, line);
                rows.add(List.of(tower, line.node(), line.nodeName(), line.tier(), String.valueOf(node.now()),
                        ReportPage.number(this.pricer.worth(tower, line).worth()), fair(node),
                        String.valueOf(node.suggested()), node.verdict()));
            }
        }
        return ReportPage.Table.of("Prices", List.of("tower", "node", "name", "tier", "price", "worth", "fair", "suggested",
                "verdict"), rows);
    }

    private static String fair(NodePrice price) {
        return price.fair() == 0 ? NONE : String.valueOf(price.fair());
    }

    private static String listed(List<String> scenarios) {
        return scenarios.isEmpty() ? NONE : String.join(", ", scenarios);
    }

    private static String stageName(int stage) {
        return stage < 0 ? TowerBench.BARE : UpgradeTier.nameOf(stage);
    }

    private static String number(OptionalDouble value) {
        return value.stream().mapToObj(ReportPage::number).findFirst().orElse(NONE);
    }

    private static int atLeastOne(double credits) {
        return Math.max(1, (int) Math.round(credits));
    }
}
