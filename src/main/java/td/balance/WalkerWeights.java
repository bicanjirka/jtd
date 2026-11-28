package td.balance;

import td.balance.BenchScenarios.Scenario;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a point of health is worth in Walkers, from the enemy stage's sheet.
 *
 * @param walker    the health of a Walker of the lowest rank
 * @param toughness for each kind at each rank, how many times as tough as the Walker of that rank it is per point
 *                  of health
 */
record WalkerWeights(double walker, Map<String, Double> toughness) {

    private static final String PLAIN = "walker";
    private static final String KEY = "@";

    /** Every enemy as tough as a Walker: for a run with no enemy sheet to read. */
    static WalkerWeights plain() {
        return new WalkerWeights(EnemyCatalog.builtIn().get(PLAIN, Rank.GRUNT).baseHealth(), Map.of());
    }

    /** Read from the enemy stage's stored sheet, which must have been run. */
    static WalkerWeights stored() {
        List<List<String>> sheet = ReportPage.load(EnemyPowerReport.SHEET);
        List<String> header = sheet.getFirst();
        int rank = header.indexOf("rank");
        int kind = header.indexOf("kind");
        int health = header.indexOf("health");
        int blind = header.indexOf("blind");
        Map<String, Double> walkers = new LinkedHashMap<>();
        sheet.stream().skip(1).filter(row -> row.get(kind).equals(PLAIN))
                .forEach(row -> walkers.put(row.get(rank), Double.parseDouble(row.get(health))));
        Map<String, Double> toughness = new LinkedHashMap<>();
        for (List<String> row : sheet.subList(1, sheet.size())) {
            try {
                toughness.put(row.get(kind) + KEY + row.get(rank), Double.parseDouble(row.get(blind))
                        * walkers.getOrDefault(row.get(rank), Double.NaN) / Double.parseDouble(row.get(health)));
            } catch (NumberFormatException e) {
                toughness.put(row.get(kind) + KEY + row.get(rank), 1.0);
            }
        }
        return new WalkerWeights(plain().walker(), toughness);
    }

    double toughnessOf(Scenario scenario) {
        double found = this.toughness.getOrDefault(
                scenario.kind() + KEY + scenario.rank().name().toLowerCase(Locale.ROOT), 1.0);
        return Double.isNaN(found) ? 1.0 : found;
    }

    /** The Walkers a wave of {@code scenario} is worth for each point of health its enemies have. */
    double walkersAPoint(Scenario scenario) {
        return scenario.count() * this.toughnessOf(scenario) * scenario.speed() / this.walker;
    }
}
