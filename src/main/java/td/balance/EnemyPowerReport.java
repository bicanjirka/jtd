package td.balance;

import ch.qos.logback.classic.Level;
import td.MeasuringRun;
import td.balance.EnemyMeter.Baseline;
import td.balance.EnemyMeter.EnemyPower;
import td.balance.EnemyMeter.Subject;
import td.enemy.Rank;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Stage 1 of the balance pipeline: weighs every enemy at every rank against the Walker of that rank, with no tower
 * involved ({@link EnemyMeter}). From that it reads each enemy's power blind (against a mix of every answer) and
 * countered (against its best answer), what it is worth beside Walkers, how much less it is held back, and the bounty
 * that power asks for. A tool run on demand, not a test: several minutes.
 * <p>
 * Usage: {@code EnemyPowerReport [--kinds walker,golem] [--ranks grunt,elite] [--fit golem=1.7,yeti=1.7]}. A full run
 * stores {@code enemy-power.tsv}, {@code enemy-baseline.tsv}, {@code bench-enemies.tsv} and {@code enemies.html} in {@code target/balance/}. {@code --fit} prints, in place of the table, the health at which
 * each enemy named weighs the number given at the low ranks, and that times {@link EnemyMeter#weightGrowthAt} above them.
 */
public final class EnemyPowerReport {

    static final String SHEET = "enemy-power";
    private static final String BASELINE_SHEET = "enemy-baseline";
    /** How tough the enemies only the tower bench fights are. */
    static final String BENCH_SHEET = "bench-enemies";
    static final List<String> BENCH_HEADER = List.of("enemy", "toughness");
    private static final String PAGE = "enemies";

    private EnemyPowerReport() {
    }

    /**
     * What the command line asks.
     *
     * @param kinds the kinds {@code --kinds} names, else every kind
     * @param ranks the ranks {@code --ranks} names, in lower case, else every rank
     * @param fit   for each kind {@code --fit} names, the blind weight to fit its health to; empty for the table
     */
    record Options(Set<String> kinds, Set<String> ranks, Map<String, Double> fit) {

        static Options of(String[] args) {
            ToolArguments given = ToolArguments.of(args, Set.of("--kinds", "--ranks", "--fit"), Set.of());
            Map<String, Double> targets = new LinkedHashMap<>();
            for (String target : given.value("--fit").map(text -> text.split(",")).orElse(new String[0])) {
                String[] parts = target.split("=");
                targets.put(parts[0], Double.parseDouble(parts[1]));
            }
            return new Options(given.value("--kinds").map(text -> Set.of(text.split(","))).orElse(Set.of()), given.words("--ranks"), targets);
        }

        /** The ranks to weigh, in rank order. */
        List<Rank> measuredRanks() {
            return Arrays.stream(Rank.values())
                    .filter(rank -> this.ranks.isEmpty() || this.ranks.contains(rank.name().toLowerCase(Locale.ROOT)))
                    .toList();
        }

        /** Whether the run weighs every kind at every rank, and so stores what it finds. */
        boolean whole() {
            return this.kinds.isEmpty() && this.ranks.isEmpty();
        }
    }

    /** Weighs the enemies asked for, prints them rank by rank, and stores the sheets and the page of a whole run. */
    public static void main(String[] args) {
        MeasuringRun.begin(EnemyPowerReport.class, Level.WARN, ReportPage::say);
        Options options = Options.of(args);
        List<Rank> ranks = options.measuredRanks();
        Map<Rank, Baseline> baselines = EnemyMeter.baselines(ranks);
        List<Subject> subjects = EnemyMeter.subjects(options.kinds(), ranks);
        if (!options.fit().isEmpty()) {
            Map<String, List<String>> fitted = new LinkedHashMap<>();
            subjects.parallelStream().filter(subject -> options.fit().containsKey(subject.kind()))
                    .map(subject -> Map.entry(subject.kind(), subject.fitted(options.fit().get(subject.kind())
                            * EnemyMeter.weightGrowthAt(subject.rank()), baselines.get(subject.rank()))))
                    .toList()
                    .forEach(entry -> fitted.computeIfAbsent(entry.getKey(), _ -> new ArrayList<>()).add(entry.getValue()));
            fitted.forEach((kind, healths) -> ReportPage.say(kind + ": " + String.join(", ", healths)));
            return;
        }
        List<EnemyPower> powers = subjects.parallelStream()
                .map(subject -> EnemyPower.of(subject, baselines.get(subject.rank())))
                .toList();

        EnemyPage page = new EnemyPage(EnemyJudge.builtIn());
        List<List<String>> rows = new ArrayList<>();
        List<List<String>> walkers = new ArrayList<>();
        for (Rank rank : ranks) {
            Baseline baseline = baselines.get(rank);
            ReportPage.say(String.format(Locale.ROOT, "%n%s", EnemyPage.heading(rank, baseline)));
            ReportPage.say(String.join(" ", EnemyPage.HEADER));
            walkers.add(EnemyPage.unitRow(rank, baseline));
            for (EnemyPower power : powers) {
                if (power.subject().rank() == rank) {
                    List<String> cells = page.cells(power);
                    ReportPage.say(String.join(" ", cells));
                    rows.add(cells);
                }
            }
        }
        if (options.whole()) {
            ReportPage.Table matrix = EnemyPage.matrix(rows);
            ReportPage.Table unit = EnemyPage.unit(walkers);
            ReportPage.store(SHEET, matrix);
            ReportPage.store(BASELINE_SHEET, unit);
            ReportPage.store(BENCH_SHEET, ReportPage.Table.of("The tower bench's enemies", BENCH_HEADER, benchRows(baselines)));
            ReportPage.publish(PAGE, EnemyPage.TITLE, EnemyPage.INTRO, List.of(matrix, unit));
        }
    }

    /** One row for each enemy of the tower bench: how many Walkers of its rank and health it is as tough as. */
    private static List<List<String>> benchRows(Map<Rank, Baseline> baselines) {
        return Stream.of(BenchEnemy.values()).parallel().map(enemy -> {
            Rank rank = BenchScenarios.rankOf(enemy);
            Subject subject = new Subject(enemy.content(), enemy.id(), rank, false);
            return List.of(enemy.id(), String.format(Locale.ROOT, "%.4f", subject.blind(baselines.get(rank))));
        }).toList();
    }
}
