package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.DefencePricer.Ground;
import td.balance.DefencePricer.Yardstick;
import td.balance.RoundMeter.RoundPower;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Weighs every round of every level and sets it against what the level has paid by then: how strong the round is,
 * lane by lane, in Walkers of the lowest rank; which parts of a defence it asks for; what it pays; what a tower
 * that has stood on a lane from the start has earned by then; and what the defence that just holds it costs when it
 * is built of the towers as the tower bench measured them. A round is measured by {@link RoundMeter}, priced by
 * {@link DefencePricer} and judged by {@link RoundJudge}. Run it after the tower bench:
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.WavePowerReport [-Dexec.args="--levels rift,hive"]
 * </pre>
 *
 * It prints one table per level, stores every row in {@code target/balance/wave-power.tsv} and publishes
 * {@code target/balance/waves.html}.
 */
public final class WavePowerReport {

    static final String SHEET = "wave-power";
    private static final String PAGE = "waves";

    private WavePowerReport() {
    }

    /**
     * What the command line asks.
     *
     * @param levels the words of level names {@code --levels} gives, in lower case; every level when empty
     */
    record Options(Set<String> levels) {

        static Options of(String[] args) {
            Set<String> only = new LinkedHashSet<>();
            for (int i = 0; i < args.length - 1; i++) {
                if (args[i].equals("--levels")) {
                    only.addAll(Arrays.asList(args[i + 1].toLowerCase(Locale.ROOT).split(",")));
                }
            }
            return new Options(only);
        }

        /** Whether {@code level} is one asked for. */
        boolean asks(LevelDefinition level) {
            String name = level.name().toLowerCase(Locale.ROOT);
            return this.levels.isEmpty() || this.levels.stream().anyMatch(name::contains);
        }
    }

    /** Weighs the rounds of the levels asked for, prints them level by level, and stores the sheet of a full run. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Options options = Options.of(args);
        RoundMeter.Bench bench = RoundMeter.Bench.measured();
        TowerSheet sheet = TowerSheet.stored();
        Yardstick yardstick = Yardstick.of(sheet);
        List<List<String>> stored = new ArrayList<>();
        List<ReportPage.Table> tables = new ArrayList<>();
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            if (!options.asks(level)) {
                continue;
            }
            Ground ground = Ground.of(level, yardstick);
            int rounds = level.paths().getFirst().waves().size();
            List<RoundPower> powers = IntStream.range(0, rounds).parallel()
                    .mapToObj(round -> RoundPower.of(level, round, bench, ground)).toList();
            List<List<String>> rows = RoundJudge.standings(level.startingCredits(), level.paths().size(), powers).stream()
                    .map(standing -> WavePage.row(level.name(), standing)).toList();
            stored.addAll(rows);
            tables.add(WavePage.level(level, yardstick, rows));
            System.out.printf(Locale.ROOT, "%n%s%n", WavePage.heading(level));
            System.out.println(String.join("\t", WavePage.HEADER.subList(1, WavePage.HEADER.size())));
            rows.forEach(row -> System.out.println(String.join("\t", row.subList(1, row.size()))));
        }
        if (options.levels().isEmpty()) {
            ReportPage.store(SHEET, ReportPage.Table.of(WavePage.TITLE, WavePage.HEADER, stored));
            ReportPage.publish(PAGE, WavePage.TITLE, WavePage.intro(yardstick), tables);
            System.out.println("\nStored in " + ReportPage.FOLDER + ": " + SHEET + ".tsv, " + PAGE + ".html");
        } else {
            System.out.println("\nNothing stored: a run of some levels only prints.");
        }
    }
}
