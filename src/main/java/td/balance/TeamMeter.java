package td.balance;

import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.HouseCaster;
import td.balance.BenchLane.Stand;
import td.balance.BenchScenarios.Scenario;
import td.balance.BenchTeam.Member;
import td.balance.CapacityMeter.PairHold;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Measures whole defences: one of every judged tower round one stretch of lane, the same with every support tower
 * among them, and each team a strategy names, bought whole to each tier, against what its members hold each alone on
 * their cells.
 * <p>
 * A tower can be bought whole in several ways, and the way that holds most alone is seldom the one that helps a team
 * most, so a team's builds are searched in the team: from each tower's first way, one tower at a time takes the way
 * the team holds most of a mixed wave with, the others kept, and the towers are gone round again so an early choice
 * can answer a later one. The search is coarse; what the chosen team holds is measured in full.
 */
final class TeamMeter {

    /** The team of one of every judged tower. */
    static final String JUDGED = "judged";
    /** The same team with every support tower among it. */
    static final String SUPPORTED = "with support";
    /** Starts the name of the judged team less one tower, which ends it. */
    static final String LESS = "judged less ";
    /** Starts the name of the judged team with a second one of one tower, which ends it. */
    static final String PLUS = "judged plus ";
    /** The judged team with a second one of every tower. */
    static final String TWICE = "judged twice";
    private static final double FIRST_GUESS = 60;
    private static final int ROUNDS = 2;

    private final CapacityMeter meter;
    private final CapacityMeter scout;
    private final List<Scenario> fought;
    private final WalkerWeights weights;
    private final Map<TowerFactory.Type, List<Build>> builds = new LinkedHashMap<>();
    /** The health a member holds of a scenario with no other tower, measured once however many teams it is in. */
    private final Map<Alone, Double> alone = new ConcurrentHashMap<>();

    /** A meter of the scenarios teams fight among {@code scenarios}, searched as {@code search} says. */
    TeamMeter(CapacitySearch search, List<Scenario> scenarios, WalkerWeights weights) {
        this.fought = BenchScenarios.teamed(scenarios);
        this.meter = new CapacityMeter(search, this.fought, weights, HouseCaster.OFF);
        this.scout = new CapacityMeter(search.coarser(), this.fought, weights, HouseCaster.OFF);
        this.weights = weights;
        BenchTeam.EVERYONE.forEach(type -> this.builds.put(type, BenchBuilds.of(type)));
    }

    /**
     * Every tower of a team side by side, each bought whole to one stage: what they hold of each scenario teams
     * fight, in their order.
     *
     * @param stage   the tier every member is bought to, one below the first for the bare towers
     * @param members each tower as it stands at that stage
     */
    record TeamCapacity(String team, int stage, List<Member> members, List<PairHold> holds) {
    }

    /**
     * The judged team at every stage, that team bought whole less each of its towers in turn, with a second one of each
     * in turn, and with a second one of all, then the same with the support towers and every strategy's team, each at
     * every stage.
     */
    List<TeamCapacity> teams() {
        List<TowerFactory.Type> judged = BenchTeam.JUDGED;
        Map<TowerFactory.Type, Build> best = this.picked(judged, Map.of(), Set.of());
        List<Standing> standings = new ArrayList<>(this.climb(JUDGED, best));
        for (TowerFactory.Type left : judged) {
            Map<TowerFactory.Type, Build> rest = new LinkedHashMap<>(best);
            rest.remove(left);
            standings.add(this.boughtWhole(LESS + left.name(), rest));
        }
        List<Member> whole = best.entrySet().stream().map(pick -> new Member(pick.getKey(), pick.getValue())).toList();
        int top = standings.getLast().stage();
        whole.forEach(twin -> standings.add(new Standing(PLUS + twin.type().name(), top,
                Stream.concat(whole.stream(), Stream.of(twin)).toList())));
        standings.add(new Standing(TWICE, top, Stream.concat(whole.stream(), whole.stream()).toList()));
        List<Supplier<List<Standing>>> others = new ArrayList<>();
        if (!judged.equals(BenchTeam.EVERYONE)) {
            others.add(() -> this.climb(SUPPORTED, this.picked(BenchTeam.EVERYONE, best, Set.of())));
        }
        StrategyTeams.all().forEach(strategy -> others.add(
                () -> this.climb(strategy.name(), this.picked(strategy.members(), Map.of(), strategy.picks()))));
        others.parallelStream().map(Supplier::get).toList().forEach(standings::addAll);
        standings.stream().flatMap(standing -> this.standsOf(standing).stream())
                .flatMap(stand -> this.fought.stream().map(scenario -> new Alone(scenario, stand))).distinct().toList()
                .parallelStream().forEach(one -> this.alone.put(one, this.meter.threshold(one.scenario(), List.of(one.stand()), FIRST_GUESS)));
        return standings.parallelStream().map(this::measured).toList();
    }

    /**
     * The ways a tower may be bought whole in a team that wants {@code wanted}: every way to its top tier that owns
     * each wanted node of its own tree.
     */
    static List<Build> candidates(TowerFactory.Type type, List<Build> builds, Set<String> wanted) {
        List<String> own = wanted.stream().filter(id -> BenchLane.treeOf(type).node(id).isPresent()).toList();
        return BenchBuilds.tops(builds).stream().filter(build -> build.owned().containsAll(own)).toList();
    }

    /**
     * The build each of {@code members} takes: those {@code kept} as they are, the others searched among the ways
     * that own what the team {@code wanted}.
     */
    private Map<TowerFactory.Type, Build> picked(List<TowerFactory.Type> members, Map<TowerFactory.Type, Build> kept,
                                                 Set<String> wanted) {
        Map<TowerFactory.Type, List<Build>> open = new LinkedHashMap<>();
        Map<TowerFactory.Type, Build> picks = new LinkedHashMap<>();
        for (TowerFactory.Type type : members) {
            if (kept.containsKey(type)) {
                picks.put(type, kept.get(type));
                continue;
            }
            List<Build> ways = candidates(type, this.builds.get(type), wanted);
            if (ways.isEmpty()) {
                throw new IllegalStateException(type + " cannot be bought whole owning all of " + wanted);
            }
            open.put(type, ways);
            picks.put(type, ways.getFirst());
        }
        List<Double> edges = this.edges(picks, this.fought.stream().map(_ -> FIRST_GUESS).toList());
        for (int round = 0; round < ROUNDS; round++) {
            boolean moved = false;
            for (Map.Entry<TowerFactory.Type, List<Build>> tower : open.entrySet()) {
                List<Build> others = tower.getValue().stream().filter(way -> way != picks.get(tower.getKey())).toList();
                List<Double> near = edges;
                List<List<Double>> each = others.parallelStream()
                        .map(way -> this.edges(with(picks, tower.getKey(), way), near)).toList();
                for (int i = 0; i < others.size(); i++) {
                    if (this.mixed(each.get(i)) > this.mixed(edges) * (1 + TowerSheet.NOISE)) {
                        edges = each.get(i);
                        picks.put(tower.getKey(), others.get(i));
                        moved = true;
                    }
                }
            }
            if (!moved) {
                break;
            }
        }
        return picks;
    }

    private static Map<TowerFactory.Type, Build> with(Map<TowerFactory.Type, Build> picks, TowerFactory.Type type, Build way) {
        Map<TowerFactory.Type, Build> next = new LinkedHashMap<>(picks);
        next.put(type, way);
        return next;
    }

    /** The health the team of {@code picks} holds of each scenario, by the coarse search, each started {@code near} one. */
    private List<Double> edges(Map<TowerFactory.Type, Build> picks, List<Double> near) {
        List<Stand> stands = BenchTeam.standing(picks.entrySet().stream().map(pick -> new Member(pick.getKey(), pick.getValue()))
                .toList());
        return IntStream.range(0, this.fought.size()).parallel().mapToObj(i -> this.scout.threshold(this.fought.get(i), stands,
                near.get(i) > 0 && !Double.isInfinite(near.get(i)) ? near.get(i) : FIRST_GUESS)).toList();
    }

    /** The Walkers of a mixed wave that holding {@code edges} of each scenario is. */
    private double mixed(List<Double> edges) {
        double total = 0;
        double weight = 0;
        for (int i = 0; i < edges.size(); i++) {
            Scenario scenario = this.fought.get(i);
            total += TowerSheet.weightOf(scenario.name()) * edges.get(i) * this.weights.walkersAPoint(scenario);
            weight += TowerSheet.weightOf(scenario.name());
        }
        return weight == 0 ? 0 : total / weight;
    }

    /** A team to measure, as it is bought at one stage. */
    private record Standing(String team, int stage, List<Member> members) {
    }

    /** The team of {@code picks} at every stage of the climb to them. */
    private List<Standing> climb(String team, Map<TowerFactory.Type, Build> picks) {
        Map<TowerFactory.Type, List<Build>> climbs = new LinkedHashMap<>();
        picks.forEach((type, top) -> climbs.put(type, BenchBuilds.climbTo(this.builds.get(type), top)));
        int stages = climbs.values().stream().mapToInt(List::size).min().orElse(0);
        return IntStream.range(0, stages).mapToObj(stage -> new Standing(team, stage - 1, climbs.entrySet().stream()
                .map(climb -> new Member(climb.getKey(), climb.getValue().get(stage))).toList())).toList();
    }

    /** The team of {@code picks} as they are, each bought whole. */
    private Standing boughtWhole(String team, Map<TowerFactory.Type, Build> picks) {
        int stage = picks.entrySet().stream()
                .mapToInt(pick -> BenchBuilds.climbTo(this.builds.get(pick.getKey()), pick.getValue()).size() - 2).min().orElse(-1);
        return new Standing(team, stage, picks.entrySet().stream().map(pick -> new Member(pick.getKey(), pick.getValue())).toList());
    }

    /** What {@code standing} holds: together, and each member alone on its cell. */
    private TeamCapacity measured(Standing standing) {
        List<Stand> stands = this.standsOf(standing);
        List<PairHold> holds = this.fought.parallelStream().map(scenario -> {
            double apart = stands.stream().mapToDouble(stand -> this.alone.get(new Alone(scenario, stand))).sum();
            double together = this.meter.threshold(scenario, stands, Math.max(FIRST_GUESS, apart));
            double weight = this.weights.walkersAPoint(scenario);
            return new PairHold(together * weight, apart * weight, apart > 0 ? together / apart : Double.NaN);
        }).toList();
        return new TeamCapacity(standing.team(), standing.stage(), standing.members(), holds);
    }

    private List<Stand> standsOf(Standing standing) {
        return BenchTeam.standing(standing.members());
    }

    /** One tower on its cell against one scenario. */
    private record Alone(Scenario scenario, Stand stand) {
    }
}
