package td.balance;

import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.Duel;
import td.balance.BenchTeam.Member;
import td.enemy.Rank;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Measures what a node does to one enemy that heals, shields or protects itself: a team with the node's tower bought whole
 * against the same with that tower less the node. The health is the enemy's own and not searched, since what a node does
 * to such an enemy may grow with its health without bound, and a search would only say that the team holds more. The team
 * is the first whole build of every judged tower that does not hold enemies in place: beside those that do, an enemy is
 * stopped nearly all its way, never casts, and so shows no node's answer to what it casts.
 */
final class CounterMeter {

    static final String SHEET = "node-fights";
    static final List<String> HEADER = List.of("tower", "node", "of", "enemy", "health", "seconds with", "left with",
            "seconds without", "left without", "faster");
    static final int CHAMPION_HEALTH = (int) BenchEnemy.healthAt(Rank.CHAMPION);
    /** The health of a type's boss, near the middle of what they have. */
    static final int BOSS_HEALTH = 60_000;
    /** The towers that stop enemies or draw them back, none of which stands beside the tower measured. */
    private static final Set<TowerFactory.Type> HOLDERS = Set.of(TowerFactory.Type.AERIE, TowerFactory.Type.OBELISK);

    private CounterMeter() {
    }

    private record Bout(BenchEnemy enemy, int health, Build build) {
    }

    /** A plain enemy, and each whose scenario has no weight in the mix, so that a node answering it has no measured price. */
    static List<BenchEnemy> enemies() {
        return Stream.concat(Stream.of(BenchEnemy.PLAIN), BenchScenarios.all().stream()
                .filter(scenario -> !scenario.beside() && TowerSheet.weightOf(scenario.name()) == 0)
                .map(BenchScenarios.Scenario::enemy)).distinct().toList();
    }

    /**
     * One row for each node of every tower and each whole build it is taken from, against each enemy at each health. All of
     * them at once: a tower stands beside the others, so a change to one moves the fights of all.
     */
    static List<List<String>> rows() {
        return Arrays.stream(TowerFactory.Type.values()).flatMap(type -> rows(type).stream()).toList();
    }

    private static List<List<String>> rows(TowerFactory.Type type) {
        List<Build> builds = BenchBuilds.of(type);
        Map<String, Build> byLabel = builds.stream().collect(Collectors.toMap(Build::label, build -> build));
        List<Build> lesses = builds.stream()
                .filter(build -> build.role().equals(BenchBuilds.WITHOUT_AT_TOP)).toList();
        Set<Bout> bouts = new LinkedHashSet<>();
        for (BenchEnemy enemy : enemies()) {
            for (int health : List.of(CHAMPION_HEALTH, BOSS_HEALTH)) {
                lesses.forEach(less -> Stream.of(less, byLabel.get(less.versus()))
                        .forEach(build -> bouts.add(new Bout(enemy, health, build))));
            }
        }
        List<Member> others = BenchTeam.JUDGED.stream().filter(other -> other != type && !HOLDERS.contains(other))
                .map(other -> new Member(other, BenchBuilds.tops(BenchBuilds.of(other)).getFirst())).toList();
        Map<Bout, Duel> duels = List.copyOf(bouts).parallelStream().collect(Collectors.toConcurrentMap(bout -> bout,
                bout -> BenchLane.duel(bout.enemy().alone(bout.health()), BenchTeam.standing(
                        Stream.concat(others.stream(), Stream.of(new Member(type, bout.build()))).toList()), BenchLane.HouseCaster.OFF)));
        List<List<String>> rows = new ArrayList<>();
        for (Build less : lesses) {
            for (Bout bout : bouts) {
                if (bout.build().equals(less)) {
                    Duel with = duels.get(new Bout(bout.enemy(), bout.health(), byLabel.get(less.versus())));
                    Duel without = duels.get(bout);
                    rows.add(List.of(type.name(), less.node(), less.versus(), bout.enemy().id(), String.valueOf(bout.health()),
                            ReportPage.number(with.seconds()), ReportPage.number(with.left()),
                            ReportPage.number(without.seconds()), ReportPage.number(without.left()),
                            ReportPage.number(with.timesAsFastAs(without))));
                }
            }
        }
        return rows;
    }
}
