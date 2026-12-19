package td.balance;

import td.balance.BenchScenarios.Scenario;
import td.balance.CapacityMeter.BuildCapacity;
import td.balance.CapacityMeter.PairCapacity;
import td.balance.CapacityMeter.PairHold;
import td.balance.CapacityMeter.ScenarioCapacity;
import td.balance.TeamMeter.TeamCapacity;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.wave.WaveScript;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The tower bench's tables: what the meter measured in words and columns, each table with a note of what its
 * columns mean, and the rows as the console shows them.
 */
final class BenchPage {

    static final String TITLE = "Tower bench";
    static final String INTRO = """
            Stage 3 of the balance pipeline, its raw measurements: every build of every tower in the real engine,
            against fixed waves whose enemies' health is searched for the most the build holds. Click a column to
            sort.""";
    static final List<String> SCENARIO_HEADER = List.of("scenario", "wave", "enemy", "rank", "enemies", "walk s",
            "toughness", "walkers a point", "real", "partners", "at the full run", "costs", "tests");

    private final List<Scenario> scenarios;
    private final WalkerWeights weights;

    /** A page of what was measured of {@code scenarios}, counted in Walkers by {@code weights}. */
    BenchPage(List<Scenario> scenarios, WalkerWeights weights) {
        this.scenarios = List.copyOf(scenarios);
        this.weights = weights;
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

    /** The columns of the team sheet: the team and the stage it is bought to, then what it holds of each scenario. */
    List<String> teamHeader() {
        List<String> header = new ArrayList<>(List.of("team", "stage", "members", "cost"));
        for (Scenario scenario : BenchScenarios.teamed(this.scenarios)) {
            header.addAll(List.of(scenario.name(), scenario.name() + " apart", scenario.name() + " synergy"));
        }
        header.add("builds");
        return header;
    }

    /** One row for each team at each stage. */
    static List<List<String>> teamRows(List<TeamCapacity> teams) {
        List<List<String>> rows = new ArrayList<>();
        for (TeamCapacity team : teams) {
            List<String> row = new ArrayList<>(List.of(team.team(), String.valueOf(team.stage()),
                    team.members().stream().map(member -> member.type().name()).collect(Collectors.joining(" ")),
                    String.valueOf(team.members().stream().mapToInt(member -> member.build().cost()).sum())));
            for (PairHold hold : team.holds()) {
                row.addAll(List.of(walkers(hold.together()), walkers(hold.apart()), ReportPage.number(hold.synergy())));
            }
            row.add(team.members().stream().map(member -> member.type().name() + "=" + member.build().label())
                    .collect(Collectors.joining(" ")));
            rows.add(row);
        }
        return rows;
    }

    /**
     * One row for each scenario: its wave, what its enemy weighs, and what the partners hold of it by themselves, now and,
     * by {@code atFullRun}, when every tower was last measured beside them.
     */
    List<List<String>> scenarioRows(List<ScenarioCapacity> described, Map<String, String> atFullRun) {
        return described.stream().map(capacity -> {
            String partners = capacity.partners().map(BenchPage::walkers).orElse("-");
            Scenario scenario = capacity.scenario();
            return List.of(scenario.name(),
                    "w" + scenario.spacing() + " " + WaveScript.underRank(scenario.rank(), scenario.count() + " " + scenario.enemy().id()),
                    scenario.enemy().id(), scenario.rank().name().toLowerCase(Locale.ROOT), String.valueOf(scenario.count()),
                    ReportPage.number(capacity.walkSeconds()), ReportPage.number(this.weights.toughnessOf(scenario)),
                    String.format(Locale.ROOT, "%.4f", this.weights.walkersAPoint(scenario)),
                    ReportPage.number(this.realWave(scenario)),
                    partners, atFullRun.getOrDefault(capacity.scenario().name(), partners),
                    capacity.cost().map(share -> String.format(Locale.ROOT, "%.0f%%", share * 100)).orElse("-"), scenario.tests());
        }).toList();
    }

    /** The Walkers {@code scenario}'s wave is worth at the health its enemies have in the game. */
    private double realWave(Scenario scenario) {
        return BenchEnemy.healthAt(scenario.rank()) * this.weights.walkersAPoint(scenario);
    }

    /**
     * How tough the enemies were the figures of {@code towers} and {@code teams} end at, in times the health they have in
     * the game: one row for each tower bare and bought whole to each tier, then one for each team at each stage.
     */
    ReportPage.Table against(List<List<String>> towers, List<List<String>> teams) {
        List<Scenario> alone = this.scenarios.stream().filter(scenario -> !scenario.beside()).toList();
        List<Scenario> teamed = BenchScenarios.teamed(this.scenarios);
        List<String> header = new ArrayList<>(List.of("who", "build"));
        alone.forEach(scenario -> header.add(scenario.name()));
        List<List<String>> rows = new ArrayList<>();
        towers.stream().filter(row -> Set.of(BenchBuilds.BARE, BenchBuilds.FULL).contains(row.get(this.header().indexOf("role"))))
                .forEach(row -> rows.add(this.multiples(List.of(row.get(1), row.get(2)), alone, alone, row, this.header())));
        teams.forEach(row -> rows.add(this.multiples(List.of(row.get(0), row.get(1)), alone, teamed, row, this.teamHeader())));
        return ReportPage.Table.of("Against real enemies", header, rows).noted("""
                The health each figure ends at, in times the health an enemy of that kind and rank has in the game. Around 1
                the bench fights what a player meets; far above it, the figure is of enemies no level sends, and a
                tower that counts on an enemy living long, or on its dying, is read for what it does to those.""");
    }

    private List<String> multiples(List<String> who, List<Scenario> columns, List<Scenario> fought, List<String> row,
                                   List<String> header) {
        List<String> cells = new ArrayList<>(who);
        for (Scenario scenario : columns) {
            String held = fought.contains(scenario) ? row.get(header.indexOf(scenario.name())) : "";
            cells.add(held.isEmpty() || "inf".equals(held) ? held
                    : ReportPage.number(Double.parseDouble(held) / this.realWave(scenario)));
        }
        return cells;
    }

    /** The build table over {@code rows}. */
    ReportPage.Table towers(List<List<String>> rows) {
        return ReportPage.Table.of("Every build of every tower", this.header(), rows).noted("""
                Each scenario column is the build's capacity in Walkers: the toughest wave of that scenario it
                holds alone with no leak. bare: the tower as bought. line: one node on the nodes it needs,
                against <i>versus</i>, the same without it. full: every node up to a tier, the first member
                of each cluster unless the build names another. without: a full tier less one node, against
                <i>versus</i>, that tier whole; without-top: the same in the whole tree. A column ending in + is fought beside the two partners and
                counts what all three hold.""");
    }

    /** The pair table over {@code rows}. */
    ReportPage.Table pairs(List<List<String>> rows) {
        return ReportPage.Table.of("Every two towers side by side", this.pairHeader(), rows).noted("""
                What two towers on neighbouring cells hold together, what they hold each alone on the same
                cells added up, and the first over the second: above 1 they help each other, below 1 they get
                in each other's way or waste hits on the same enemy.""")
                .heating(BenchScenarios.paired(this.scenarios).stream().map(scenario -> scenario.name() + " synergy")
                        .toArray(String[]::new));
    }

    /** The team table over {@code rows}. */
    ReportPage.Table teams(List<List<String>> rows) {
        return ReportPage.Table.of("Every tower together", this.teamHeader(), rows).noted("""
                One of every judged tower round one stretch of lane, each bought whole to the stage (-1: bare), the
                same team with every support tower in its middle, and each team a strategy names: what the team
                holds, what its members hold each alone on the same cells added up, and the first over the second.
                builds: the way each member is bought whole, searched in the team for the way it holds most with.
                It is where marks, stops and damage from different towers multiply.""")
                .heating(BenchScenarios.teamed(this.scenarios).stream().map(scenario -> scenario.name() + " synergy")
                        .toArray(String[]::new));
    }

    /** The scenario table over {@code rows}. */
    static ReportPage.Table scenarios(List<List<String>> rows) {
        return ReportPage.Table.of("The scenarios", SCENARIO_HEADER, rows).noted("""
                walk s: the seconds its first enemy takes to cross the lane. toughness: how many times as tough as a Walker of its rank the enemy stage found the enemy, per point
                of health. walkers a point: the Walkers one point of health on every enemy of the wave is worth.
                real: the Walkers the wave is worth when its enemies have the health they have in the game.
                partners: what the partners hold with no subject, in Walkers; at the full run: the same when every tower was last measured. costs: how much less health they hold of it than
                of plain enemies, for what its enemies can do; one that costs them nothing would show no tower's answer to it.""");
    }

    private static String walkers(double value) {
        return Double.isInfinite(value) ? "inf" : String.format(Locale.ROOT, "%.2f", value);
    }
}
