package td.balance;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The nodes that answer what a few enemies do, as {@link CounterMeter}'s stored fights show them: such a node speeds the
 * kill of an enemy that heals, shields or protects itself and leaves a plain one as it was. What it is worth depends on how
 * often such enemies come, which no bench knows, so it gets a verdict here and its price by hand.
 */
final class Counters {

    /** What a node must speed a kill up by, over what it does to a plain enemy, to count. */
    private static final double TELLS = 1.2;
    /** What a node may change a plain enemy's kill by and still do little to it. */
    private static final double LITTLE = 1.1;
    /** Past it a node does not answer an enemy but undoes it. */
    private static final double RUNAWAY = 2;
    /** With a gain of this much, a boss that got through and now dies is the node's doing and no hair's breadth. */
    private static final double TURNS = 1.25;
    private static final String SEPARATOR = ":";

    private final Map<String, List<Answer>> answers;

    private Counters(Map<String, List<Answer>> answers) {
        this.answers = Map.copyOf(answers);
    }

    /**
     * What a node does to one kind of enemy, in one whole build.
     *
     * @param whole  that build
     * @param beyond how many times faster that enemy loses health for it, over how many times faster a plain one does
     * @param plain  the latter
     * @param turns  whether a boss's health of it got through without the node and dies with it
     */
    private record Answer(String whole, String enemy, int health, double beyond, double plain, boolean turns) {

        /** Read off {@code row} of the meter's sheet, a plain enemy losing health {@code onPlain} times as fast for the node. */
        static Answer of(List<String> row, double onPlain) {
            int health = Integer.parseInt(row.get(4));
            boolean turns = health == CounterMeter.BOSS_HEALTH
                    && Double.parseDouble(row.get(6)) == 0 && Double.parseDouble(row.get(8)) > 0;
            return new Answer(row.get(2), row.get(3), health, Double.parseDouble(row.get(9)) / onPlain, onPlain, turns);
        }

        boolean tells() {
            return this.beyond >= TELLS;
        }

        boolean runsAway() {
            return this.beyond >= RUNAWAY || this.turns && this.beyond >= TURNS;
        }

        String inWords() {
            return String.format(Locale.ROOT, "a %s of %d health loses it %s as fast%s (in %s)", this.enemy, this.health,
                    ReportPage.times(this.beyond), this.turns ? ", which then no longer gets through" : "", this.whole);
        }
    }

    /** Those of the fights the last bench run stored; none when it stored none. */
    static Counters stored() {
        return of(ReportPage.rows(CounterMeter.SHEET, CounterMeter.HEADER));
    }

    /** Those of {@code rows} as the meter writes them. */
    static Counters of(List<List<String>> rows) {
        Map<List<String>, Double> plain = new LinkedHashMap<>();
        rows.stream().filter(row -> row.get(3).equals(BenchEnemy.PLAIN.id()))
                .forEach(row -> plain.put(fight(row), Double.parseDouble(row.get(9))));
        return new Counters(rows.stream().filter(row -> !row.get(3).equals(BenchEnemy.PLAIN.id()))
                .collect(Collectors.groupingBy(row -> row.get(0) + SEPARATOR + row.get(1), Collectors.mapping(row ->
                        Answer.of(row, plain.getOrDefault(fight(row), 1.0)), Collectors.toList()))));
    }

    /** What {@code row} shares with the fight of a plain enemy: the tower, the node, the build and the health. */
    private static List<String> fight(List<String> row) {
        return List.of(row.get(0), row.get(1), row.get(2), row.get(4));
    }

    /** What {@code node} of {@code tower} answers, when it does little to a plain enemy: then its price is set by hand. */
    Optional<String> answer(String tower, String node) {
        List<Answer> own = this.of(tower, node);
        Set<String> loud = own.stream().filter(answer -> Math.max(answer.plain(), 1 / answer.plain()) >= LITTLE).map(Answer::whole)
                .collect(Collectors.toSet());
        return most(own.stream().filter(answer -> answer.tells() && !loud.contains(answer.whole())).toList())
                .map(answer -> "COUNTER: " + answer.inWords() + "; its price is set by hand");
    }

    /** What {@code node} of {@code tower} undoes rather than answers, whatever else it does. */
    Optional<String> runaway(String tower, String node) {
        return most(this.of(tower, node).stream().filter(Answer::runsAway).toList())
                .map(answer -> "RUNAWAY counter: " + answer.inWords());
    }

    private List<Answer> of(String tower, String node) {
        return this.answers.getOrDefault(tower + SEPARATOR + node, List.of());
    }

    private static Optional<Answer> most(List<Answer> among) {
        return among.stream().max(Comparator.comparingDouble(Answer::beyond));
    }
}
