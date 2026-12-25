package td.balance;

import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.HouseCaster;
import td.balance.BenchLane.Stand;
import td.balance.BenchScenarios.Scenario;
import td.balance.BenchTeam.Member;
import td.path.Point;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Measures, in Walkers, what each build of a tower holds of every scenario, what two towers hold side by side, and
 * what the partners hold by themselves: each figure a capacity search on the bench's lane, the searches of one table
 * run in parallel.
 */
final class CapacityMeter {

    private static final double FIRST_GUESS = 60;
    /**
     * How a build's capacity is guessed to grow with each node it owns, to start its search near the answer. Not with
     * what it cost: where a search starts can move its figure, and a price must move none.
     */
    private static final double GUESS_GROWTH = 1.12;
    private static final String SEPARATOR = ":";

    private final CapacitySearch search;
    private final List<Scenario> scenarios;
    private final WalkerWeights weights;
    private final HouseCaster caster;

    CapacityMeter(CapacitySearch search, List<Scenario> scenarios, WalkerWeights weights, HouseCaster caster) {
        this.search = search;
        this.scenarios = List.copyOf(scenarios);
        this.weights = weights;
        this.caster = caster;
    }

    /**
     * What one build holds.
     *
     * @param node    the node it weighs, when it weighs one of its tree
     * @param walkers what it holds of each scenario, in the meter's order
     */
    record BuildCapacity(Build build, Optional<UpgradeNode> node, List<Double> walkers) {
    }

    /**
     * What two towers on neighbouring cells hold of a scenario.
     *
     * @param together what they hold side by side, in Walkers
     * @param apart    what each holds alone on the same cell, added up, in Walkers
     * @param synergy  together over apart; not a number when apart is nothing
     */
    record PairHold(double together, double apart, double synergy) {
    }

    /** Two towers side by side: what they hold of each scenario pairs fight, in their order. */
    record PairCapacity(Member first, Member second, List<PairHold> holds) {
    }

    /**
     * A scenario's own figures.
     *
     * @param walkSeconds the seconds its first enemy takes to cross the lane
     * @param partners    what the partners hold of it with no subject, in Walkers, when it is fought beside them
     * @param cost        how much less health that is than they hold of plain enemies, as a share, when its are not plain
     */
    record ScenarioCapacity(Scenario scenario, double walkSeconds, Optional<Double> partners, Optional<Double> cost) {
    }

    private record Job(Scenario scenario, List<Stand> stands, double guess) {

        /** The same for two jobs that are one fight: scenarios may differ only in who stands beside the subject. */
        List<Object> fight() {
            return List.of(this.scenario.wave(), this.stands);
        }
    }

    /** The most health per enemy at which {@code stands} hold {@code scenario}, averaged over the search's seeds. */
    double threshold(Scenario scenario, List<Stand> stands, double guess) {
        return this.search.over(seed -> health -> BenchLane.holds(scenario, stands, health, seed, this.caster), guess);
    }

    /** What the bare tower of {@code type} and each of its builds that is {@code asked} for holds of every scenario, the bare one first. */
    List<BuildCapacity> measured(TowerFactory.Type type, Predicate<Build> asked) {
        List<Build> builds = BenchBuilds.of(type).stream()
                .filter(build -> build.role().equals(BenchBuilds.BARE) || asked.test(build)).toList();
        Build bare = builds.getFirst();
        List<Double> bareHealth = this.thresholds(this.scenarios.stream()
                .map(scenario -> new Job(scenario, stands(type, bare, scenario), FIRST_GUESS)).toList());
        Map<String, Build> distinct = new LinkedHashMap<>();
        builds.forEach(build -> distinct.putIfAbsent(build.key(), build));
        distinct.remove(bare.key());
        List<Job> jobs = new ArrayList<>();
        for (Build build : distinct.values()) {
            double growth = Math.pow(GUESS_GROWTH, build.owned().size());
            for (int i = 0; i < this.scenarios.size(); i++) {
                double guess = bareHealth.get(i) > 0 && !Double.isInfinite(bareHealth.get(i))
                        ? bareHealth.get(i) * growth : FIRST_GUESS;
                jobs.add(new Job(this.scenarios.get(i), stands(type, build, this.scenarios.get(i)), guess));
            }
        }
        List<Double> health = this.thresholds(jobs);
        Map<String, List<Double>> byKey = new LinkedHashMap<>();
        byKey.put(bare.key(), bareHealth);
        int next = 0;
        for (Build build : distinct.values()) {
            byKey.put(build.key(), health.subList(next, next + this.scenarios.size()));
            next += this.scenarios.size();
        }
        UpgradeTree tree = BenchLane.treeOf(type);
        List<BuildCapacity> capacities = new ArrayList<>();
        for (Build build : builds) {
            List<Double> held = byKey.get(build.key());
            capacities.add(new BuildCapacity(build, tree.node(build.node()), IntStream.range(0, this.scenarios.size())
                    .mapToObj(i -> held.get(i) * this.weights.walkersAPoint(this.scenarios.get(i))).toList()));
        }
        return capacities;
    }

    /** The scenarios pairs of towers fight, of those the meter measures. */
    List<Scenario> shared() {
        return BenchScenarios.paired(this.scenarios);
    }

    /**
     * Each two builds of the same standing (both bare, or both bought whole) of each two towers at least one of which
     * is in {@code selected}: what they hold side by side against what each holds alone on its cell.
     */
    List<PairCapacity> paired(List<TowerFactory.Type> selected) {
        List<Scenario> shared = this.shared();
        List<TowerFactory.Type> all = Arrays.asList(TowerFactory.Type.values());
        Map<TowerFactory.Type, List<Build>> ends = new LinkedHashMap<>();
        all.forEach(type -> ends.put(type, BenchBuilds.forPairs(type)));

        List<Job> aloneJobs = new ArrayList<>();
        List<String> aloneKeys = new ArrayList<>();
        for (TowerFactory.Type type : all) {
            for (Build build : ends.get(type)) {
                for (Point cell : List.of(BenchLane.SUBJECT, BenchLane.SECOND)) {
                    for (Scenario scenario : shared) {
                        aloneJobs.add(new Job(scenario, List.of(build.on(type, cell)), FIRST_GUESS));
                        aloneKeys.add(type + SEPARATOR + build.label() + SEPARATOR + cell + SEPARATOR + scenario.name());
                    }
                }
            }
        }
        List<Double> aloneHealth = this.thresholds(aloneJobs);
        Map<String, Double> alone = new LinkedHashMap<>();
        IntStream.range(0, aloneKeys.size()).forEach(i -> alone.put(aloneKeys.get(i), aloneHealth.get(i)));

        List<Job> jobs = new ArrayList<>();
        List<Member> firsts = new ArrayList<>();
        List<Member> seconds = new ArrayList<>();
        List<double[]> apart = new ArrayList<>();
        for (int a = 0; a < all.size(); a++) {
            for (int b = a; b < all.size(); b++) {
                TowerFactory.Type first = all.get(a);
                TowerFactory.Type second = all.get(b);
                if (!selected.contains(first) && !selected.contains(second)) {
                    continue;
                }
                for (int i = 0; i < ends.get(first).size(); i++) {
                    for (int j = first == second ? i : 0; j < ends.get(second).size(); j++) {
                        Build left = ends.get(first).get(i);
                        Build right = ends.get(second).get(j);
                        if (left.role().equals(BenchBuilds.BARE) != right.role().equals(BenchBuilds.BARE)) {
                            continue;
                        }
                        double[] sums = new double[shared.size()];
                        for (int s = 0; s < shared.size(); s++) {
                            String name = shared.get(s).name();
                            sums[s] = alone.get(first + SEPARATOR + left.label() + SEPARATOR + BenchLane.SUBJECT
                                    + SEPARATOR + name)
                                    + alone.get(second + SEPARATOR + right.label() + SEPARATOR + BenchLane.SECOND
                                    + SEPARATOR + name);
                            jobs.add(new Job(shared.get(s), List.of(left.on(first, BenchLane.SUBJECT),
                                    right.on(second, BenchLane.SECOND)), Math.max(FIRST_GUESS, sums[s])));
                        }
                        apart.add(sums);
                        firsts.add(new Member(first, left));
                        seconds.add(new Member(second, right));
                    }
                }
            }
        }
        List<Double> together = this.thresholds(jobs);
        List<PairCapacity> pairs = new ArrayList<>();
        for (int row = 0; row < firsts.size(); row++) {
            List<PairHold> holds = new ArrayList<>();
            for (int s = 0; s < shared.size(); s++) {
                double weight = this.weights.walkersAPoint(shared.get(s));
                double pair = together.get(row * shared.size() + s);
                double sum = apart.get(row)[s];
                holds.add(new PairHold(pair * weight, sum * weight, sum > 0 ? pair / sum : Double.NaN));
            }
            pairs.add(new PairCapacity(firsts.get(row), seconds.get(row), holds));
        }
        return pairs;
    }

    /** Each scenario's walk and what the partners hold of it by themselves. */
    List<ScenarioCapacity> described() {
        List<Scenario> beside = this.scenarios.stream().filter(Scenario::beside).toList();
        List<Double> held = this.thresholds(Stream.concat(beside.stream(), beside.stream().map(Scenario::plain))
                .map(scenario -> new Job(scenario, scenario.partners(), FIRST_GUESS)).toList());
        return this.scenarios.stream().map(scenario -> {
            double walk = PowerBench.passage(scenario.lane(1)).walkTicks() / (double) TickRate.TICKS_PER_SECOND;
            if (!scenario.beside()) {
                return new ScenarioCapacity(scenario, walk, Optional.empty(), Optional.empty());
            }
            int at = beside.indexOf(scenario);
            return new ScenarioCapacity(scenario, walk, Optional.of(held.get(at) * this.weights.walkersAPoint(scenario)),
                    Optional.of(1 - held.get(at) / held.get(beside.size() + at)).filter(_ -> scenario.enemy() != BenchEnemy.PLAIN));
        }).toList();
    }

    private List<Double> thresholds(List<Job> jobs) {
        Map<List<Object>, Job> distinct = new LinkedHashMap<>();
        jobs.forEach(job -> distinct.putIfAbsent(job.fight(), job));
        Map<List<Object>, Double> found = distinct.entrySet().parallelStream().collect(Collectors.toConcurrentMap(
                Map.Entry::getKey, fight -> this.threshold(fight.getValue().scenario(), fight.getValue().stands(),
                        fight.getValue().guess())));
        return jobs.stream().map(job -> found.get(job.fight())).toList();
    }

    private static List<Stand> stands(TowerFactory.Type type, Build build, Scenario scenario) {
        List<Stand> stands = new ArrayList<>(List.of(build.on(type, BenchLane.SUBJECT)));
        if (scenario.beside()) {
            stands.addAll(scenario.partners());
        }
        return stands;
    }
}
