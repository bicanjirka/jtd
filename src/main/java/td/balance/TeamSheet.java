package td.balance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The bench's team sheet, read back: every team at every stage it was bought to, with what it holds of each scenario
 * teams fight and the one number a wave is priced with, what the team holds of a mixed wave.
 */
final class TeamSheet {

    private static final String SYNERGY = " synergy";

    private final List<Team> teams;
    private final List<String> scenarios;

    private TeamSheet(List<Team> teams, List<String> scenarios) {
        this.teams = List.copyOf(teams);
        this.scenarios = List.copyOf(scenarios);
    }

    /** The team sheet the last bench run stored. */
    static TeamSheet stored() {
        ReportPage.sayIfOlder(TowerBench.TEAM_SHEET, TowerBench.SHEET, "the teams and their costs are from before the"
                + " last tower was measured; TowerBench --towers <it> --teams measures them again");
        return of(ReportPage.load(TowerBench.TEAM_SHEET));
    }

    /** A sheet of {@code rows} as stored: the header first. */
    static TeamSheet of(List<List<String>> rows) {
        List<String> header = rows.getFirst();
        List<String> scenarios = header.stream().filter(column -> column.endsWith(SYNERGY))
                .map(column -> column.substring(0, column.length() - SYNERGY.length())).toList();
        List<Team> teams = new ArrayList<>();
        for (List<String> row : rows.subList(1, rows.size())) {
            teams.add(Team.of(header, scenarios, row));
        }
        return new TeamSheet(teams, scenarios);
    }

    /**
     * One team bought whole to one stage.
     *
     * @param stage   the tier every member is bought to, one below the first for the bare towers
     * @param held    the Walkers of each scenario the team holds together
     * @param synergy that over what its members hold each alone, as stored: no number where they hold nothing
     * @param builds  the way each member is bought, in words
     */
    record Team(String name, int stage, List<String> members, int cost, Map<String, Double> held,
                Map<String, String> synergy, String builds) {

        /** The team of {@code row} under {@code header}, fought in {@code scenarios}. */
        static Team of(List<String> header, List<String> scenarios, List<String> row) {
            Map<String, Double> held = new LinkedHashMap<>();
            Map<String, String> synergy = new LinkedHashMap<>();
            for (String scenario : scenarios) {
                held.put(scenario, Double.parseDouble(row.get(header.indexOf(scenario))));
                synergy.put(scenario, row.get(header.indexOf(scenario + SYNERGY)));
            }
            return new Team(row.get(header.indexOf("team")), Integer.parseInt(row.get(header.indexOf("stage"))),
                    List.of(row.get(header.indexOf("members")).split(" ")), Integer.parseInt(row.get(header.indexOf("cost"))),
                    held, synergy, row.get(header.indexOf("builds")));
        }

        /** The Walkers of a mix of {@code scenarios} it holds. */
        double holds(List<String> scenarios) {
            double total = 0;
            double weights = 0;
            for (String scenario : scenarios) {
                total += TowerSheet.weightOf(scenario) * this.held.getOrDefault(scenario, 0.0);
                weights += TowerSheet.weightOf(scenario);
            }
            return weights == 0 ? 0 : total / weights;
        }

        /** The Walkers of a mixed wave it holds. */
        double holds() {
            return this.holds(List.copyOf(this.held.keySet()));
        }

        /** What a credit spent on it holds of a mix of {@code scenarios}. */
        double aCredit(List<String> scenarios) {
            return this.holds(scenarios) / this.cost;
        }

        /** What a credit spent on it holds of a mixed wave. */
        double aCredit() {
            return this.holds() / this.cost;
        }
    }

    /** The scenarios teams fought. */
    List<String> scenarios() {
        return this.scenarios;
    }

    /** The names of the teams that climb every stage, in the order stored: not the judged team with a tower more or less. */
    List<String> names() {
        return this.teams.stream().map(Team::name)
                .filter(name -> !name.startsWith(TeamMeter.LESS) && !name.startsWith(TeamMeter.PLUS) && !name.equals(TeamMeter.TWICE)).distinct().toList();
    }

    /** The judged team bought whole less {@code tower}, when the bench measured it. */
    Optional<Team> less(String tower) {
        return this.teams.stream().filter(team -> team.name().equals(TeamMeter.LESS + tower)).findFirst();
    }

    /** The judged team bought whole with a second {@code tower}, when the bench measured it. */
    Optional<Team> plus(String tower) {
        return this.teams.stream().filter(team -> team.name().equals(TeamMeter.PLUS + tower)).findFirst();
    }

    /** {@code name} at every stage, the bare team first. */
    List<Team> climb(String name) {
        return this.teams.stream().filter(team -> team.name().equals(name)).toList();
    }

    /** {@code name} bought whole to its top stage. */
    Team top(String name) {
        return this.climb(name).getLast();
    }
}
