package td.balance;

import td.balance.NodePricer.Cluster;
import td.balance.NodePricer.NodePrice;
import td.balance.TowerSheet.Held;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.DoubleStream;

/**
 * The verdicts of what the bench measured: each tower's price against its bare worth, each stage, tier, cluster and
 * strategy against its rivals or siblings, the roles towers are meant to keep, and pairs that hold far more or less
 * together than apart. A support tower is measured and given verdicts on what it adds, but is never a rival.
 */
final class TowerJudge {

    static final String NOT_JUDGED = "not judged";
    /** The least a cluster member may hold of what its best sibling holds. */
    static final double PICK_BAND = 0.85;
    /** How far apart two towers a rule calls about equal may be. */
    static final double NEAR = 0.75;
    private static final String NONE = "-";
    private static final double TOWER_BAND = 0.2;
    /** How far above and below its rivals of the same tier a tower's power per credit may sit. */
    private static final double STRONG = 1.25;
    private static final double WEAK = 0.8;
    /** The share of a mixed wave one tower may be the best buy against before it is the answer to everything. */
    private static final double GO_TO = 0.6;
    private static final double SYNERGY_HIGH = 2;
    private static final double SYNERGY_LOW = 0.7;
    /** How far a tier's cost may sit from the same tier of the other towers, each in its own tower's prices. */
    private static final double TIER_APART = 2;
    /** A credit in a team may hold this many times what it holds a tier below before the tier runs away. */
    private static final double TEAM_GROWTH = 2;
    /** A team that holds under this share without one tower stands on that tower. */
    private static final double KEYSTONE = 0.5;
    private static final List<Rule> RULES = List.of(
            Rule.of("The Sniper is the top single-target tower", Relation.CEILING, "SNIPER", "single", "stream", "boss"),
            Rule.of("Against armor and plating the Aerie is the top single-target tower", Relation.CEILING, "AERIE",
                    "armored", "plated"),
            Rule.of("The Burst before its fork is the weakest area tower", Relation.FLOOR, "BURST", "group")
                    .beforeFork().against("MORTAR", "SCORCHER"),
            Rule.of("The Burst before its fork is about equal to the Obelisk on a group", Relation.EQUAL, "BURST", "group")
                    .beforeFork().against("OBELISK"),
            Rule.of("No tower is weaker on one target than the Burst before its fork", Relation.FLOOR, "BURST",
                    "single", "stream").beforeFork());

    private final TowerSheet sheet;
    private final NodePricer pricer;

    TowerJudge(TowerSheet sheet, NodePricer pricer) {
        this.sheet = sheet;
        this.pricer = pricer;
    }

    /** What a rule asks of its subject against each rival: none above it, none below it, or each about level. */
    enum Relation { CEILING, FLOOR, EQUAL }

    /**
     * A role a tower is meant to keep, checked at every stage both it and a rival are bought to.
     *
     * @param base   whether only the subject's stages before its fork count
     * @param rivals the towers it is set against; none for every other judged tower
     */
    record Rule(String claim, Relation relation, String subject, List<String> scenarios, boolean base,
                List<String> rivals) {

        static Rule of(String claim, Relation relation, String subject, String... scenarios) {
            return new Rule(claim, relation, subject, List.of(scenarios), false, List.of());
        }

        Rule beforeFork() {
            return new Rule(this.claim, this.relation, this.subject, this.scenarios, true, this.rivals);
        }

        Rule against(String... towers) {
            return new Rule(this.claim, this.relation, this.subject, this.scenarios, this.base, List.of(towers));
        }
    }

    /**
     * A tower's price.
     *
     * @param suggested    the price to give it
     * @param topSuggested its best whole tree at the suggested tower and node prices
     */
    record TowerPrice(int suggested, int topSuggested, String verdict) {
    }

    /**
     * A tower bought whole to one stage, by its build of that stage that pays best.
     *
     * @param against its value over the median of the judged towers bought to the same stage
     * @param bestAt  the scenarios where no judged tower of that stage holds more for a credit alone
     */
    record StageStanding(Held best, double against, List<String> bestAt, String verdict) {
    }

    /** A strategy a retune named, against the tower's other strategies: where it holds the most for a credit. */
    record StrategyStanding(Held build, List<String> leads, String verdict) {
    }

    /** A rule checked at one stage in one scenario. */
    record RoleCheck(Rule rule, int stage, String scenario, String verdict) {
    }

    /**
     * The rival of a role check that most breaks its rule, or comes closest to.
     *
     * @param perCredit the Walkers of the scenario a credit of it holds alone
     * @param most      the Walkers of the scenario it holds alone
     */
    record Rival(String name, double perCredit, double most) {
    }

    /**
     * One tier of a tower's best whole tree.
     *
     * @param mine     what its nodes cost at the suggested prices, in suggested tower prices
     * @param vsRivals that over the median of the judged towers' same tier
     */
    record TierCost(List<NodePrice> nodes, double mine, double vsRivals, String verdict) {

        int cost() {
            return this.nodes.stream().mapToInt(NodePrice::now).sum();
        }

        int suggested() {
            return this.nodes.stream().mapToInt(NodePrice::suggested).sum();
        }
    }

    /**
     * One way to take a cluster.
     *
     * @param value      the power a credit of the whole build buys
     * @param byScenario the same, scenario by scenario
     */
    record Pick(String name, double value, Map<String, Double> byScenario) {

        /** The scenarios it is clearly the best member at. */
        List<String> aheadAt(List<Pick> all) {
            return this.byScenario.keySet().stream().filter(scenario -> all.stream().filter(other -> other != this)
                    .allMatch(other -> this.byScenario.get(scenario) > other.byScenario().getOrDefault(scenario, 0.0) * (1 + TowerSheet.NOISE)))
                    .toList();
        }

        private boolean neverBehind(List<Pick> all) {
            return this.byScenario.keySet().stream().allMatch(scenario -> all.stream()
                    .allMatch(other -> this.byScenario.get(scenario) >= other.byScenario().getOrDefault(scenario, 0.0) * (1 - TowerSheet.NOISE)));
        }
    }

    /** One member of a cluster, or side of a fork, in the whole tree bought with it. */
    record MemberStanding(Held build, Pick pick, List<String> ahead, String verdict) {
    }

    /** Every member of one cluster or fork of a tower. */
    record ClusterStanding(String tower, Cluster cluster, List<MemberStanding> members) {

        /** What a credit of {@code member}'s build buys, over the best member's. */
        double vsBest(MemberStanding member) {
            return member.pick().value() / this.members.stream().mapToDouble(one -> one.pick().value()).max().orElse(0);
        }
    }

    /** What two towers side by side hold together over what they hold apart, as a geometric mean of scenarios. */
    record Synergy(double mean, String verdict) {
    }

    /** How {@code subject} stands to {@code rivals} under {@code relation}, each a number where more is stronger. */
    static String judged(Relation relation, double subject, Map<String, Double> rivals) {
        List<String> breaking = new ArrayList<>();
        rivals.forEach((rival, value) -> {
            boolean breaks = switch (relation) {
                case CEILING -> value > subject * (1 + TowerSheet.NOISE);
                case FLOOR -> value < subject * (1 - TowerSheet.NOISE);
                case EQUAL -> value < subject * NEAR || value * NEAR > subject;
            };
            if (breaks) {
                breaking.add(rival + " " + ReportPage.times(value / subject));
            }
        });
        if (breaking.isEmpty()) {
            return ReportPage.OK;
        }
        String where = switch (relation) {
            case CEILING -> "above it";
            case FLOOR -> "below it";
            case EQUAL -> "apart";
        };
        return "BREACH " + where + ": " + String.join(", ", breaking);
    }

    /** A verdict for each of {@code picks}, the members of one cluster: within a band of the best, and none ahead everywhere. */
    static List<String> pickVerdicts(List<Pick> picks) {
        double best = picks.stream().mapToDouble(Pick::value).max().orElse(0);
        List<String> verdicts = new ArrayList<>();
        for (Pick pick : picks) {
            double second = picks.stream().filter(other -> other != pick).mapToDouble(Pick::value).max().orElse(0);
            if (pick.value() == best && second < best * PICK_BAND && pick.neverBehind(picks)) {
                verdicts.add("DOMINANT pick: ahead or level in every scenario");
            } else if (pick.value() < best * PICK_BAND) {
                verdicts.add("WARN weaker pick: " + ReportPage.times(pick.value() / best) + " the best");
            } else {
                verdicts.add(ReportPage.OK);
            }
        }
        return verdicts;
    }

    /** A strategy paying {@code value} beside a sibling paying {@code bestOther}, leading {@code share} of a mixed wave. */
    static String strategyVerdict(double value, double bestOther, double share) {
        if (Double.isNaN(bestOther)) {
            return ReportPage.OK;
        }
        if (share >= GO_TO) {
            return String.format(Locale.ROOT, "DOMINANT go-to: the best buy against %.0f%% of a mixed wave", share * 100);
        }
        return value < WEAK * bestOther ? "WARN weak: pays " + ReportPage.times(value / bestOther) + " its best sibling"
                : ReportPage.OK;
    }

    /** A stage paying {@code against} times its rivals and the best buy against {@code share} of a mixed wave. */
    static String stageVerdict(double against, double share) {
        if (share >= GO_TO) {
            return String.format(Locale.ROOT, "DOMINANT the best buy against %.0f%% of a mixed wave", share * 100);
        }
        if (against > STRONG) {
            return "DOMINANT pays " + ReportPage.times(against) + " its rivals";
        }
        return against < WEAK ? "WARN weak: pays " + ReportPage.times(against) + " its rivals" : ReportPage.OK;
    }

    /** A tier costing {@code againstRivals} times the same tier of its rivals, each in its own tower's prices. */
    static String tierVerdict(double againstRivals) {
        if (againstRivals > TIER_APART || againstRivals * TIER_APART < 1) {
            return "WARN " + ReportPage.times(againstRivals) + " the same tier of its rivals";
        }
        return ReportPage.OK;
    }

    /**
     * A tier in which a credit of a tower buys {@code overBelow} times what it buys bought whole to the tier below:
     * a tier that pays clearly better than the last makes buying up the only choice.
     */
    static String climbVerdict(String tower, double overBelow) {
        if (!TowerSheet.isRival(tower)) {
            return NOT_JUDGED;
        }
        if (overBelow > STRONG) {
            return "WARN cheap tier: a credit buys " + ReportPage.times(overBelow) + " the tier below";
        }
        return ReportPage.OK;
    }

    /**
     * A tower without which the team of every judged tower holds {@code left} of what it holds whole: one the team
     * holds under half without carries it, and every wave is then tuned to that one tower.
     */
    static String shareVerdict(double left) {
        return left < KEYSTONE ? "WARN keystone: the team holds " + ReportPage.times(left) + " without it" : ReportPage.OK;
    }

    /** The geometric mean of the {@code cells} that hold anything. */
    static double mean(List<String> cells) {
        return Math.exp(cells.stream().filter(cell -> !NONE.equals(cell) && Double.parseDouble(cell) > 0)
                .mapToDouble(Double::parseDouble).map(Math::log).average().orElse(0));
    }

    /**
     * A tier of {@code team} in which a credit holds {@code overBelow} times what it holds a tier below: a tier may
     * make every credit worth more, but one that more than doubles it outgrows whatever a wave pays.
     */
    static String teamVerdict(String team, double overBelow) {
        if (TeamMeter.SUPPORTED.equals(team)) {
            return NOT_JUDGED;
        }
        if (overBelow > TEAM_GROWTH) {
            return "WARN runaway: a credit holds " + ReportPage.times(overBelow) + " the tier below";
        }
        return ReportPage.OK;
    }

    /** Towers {@code first} and {@code second} holding {@code cells} times together what they hold apart, by scenario. */
    static Synergy synergy(String first, String second, List<String> cells) {
        double mean = mean(cells);
        String verdict = ReportPage.OK;
        if (mean >= SYNERGY_HIGH) {
            verdict = "WARN strong pair: " + ReportPage.times(mean) + " what they hold apart";
        } else if (mean <= SYNERGY_LOW) {
            verdict = "WARN clash: " + ReportPage.times(mean) + " what they hold apart";
        }
        return new Synergy(mean, TowerSheet.isRival(first) && TowerSheet.isRival(second) ? verdict : NOT_JUDGED);
    }

    /** {@code tower}'s price against its bare worth, and what its best whole tree comes to. */
    TowerPrice price(String tower) {
        Held bare = this.sheet.bare(tower);
        Held top = this.best(tower, this.sheet.topStage(tower));
        Map<String, Integer> suggested = new LinkedHashMap<>();
        this.pricer.lines(tower).forEach(line -> suggested.put(line.node(), this.pricer.suggested(tower, line)));
        int tree = top.owned().stream().mapToInt(node -> suggested.getOrDefault(node, 0)).sum();
        int price = this.towerPrice(tower);
        return new TowerPrice(price, price + tree, this.towerVerdict(tower, bare.cost(), this.sheet.worth(bare)));
    }

    /** The price to give {@code tower}: the one it has when that is near its bare worth, else that worth, rounded. */
    private int towerPrice(String tower) {
        Held bare = this.sheet.bare(tower);
        double worth = this.sheet.worth(bare);
        return !TowerSheet.isRival(tower) || Math.abs(bare.cost() - worth) <= TOWER_BAND * worth ? bare.cost()
                : NodePricer.readable(worth);
    }

    private String towerVerdict(String tower, int price, double worth) {
        if (!TowerSheet.isRival(tower)) {
            return NOT_JUDGED;
        }
        return Math.abs(price - worth) <= TOWER_BAND * worth ? ReportPage.OK
                : "WARN price " + price + " -> " + NodePricer.readable(worth);
    }

    /** {@code tower} bought whole to {@code stage}, against its rivals. */
    StageStanding stage(String tower, int stage) {
        Held best = this.best(tower, stage);
        double against = this.value(best) / this.medianValue(stage);
        List<String> bestAt = this.bestAt(tower, stage);
        return new StageStanding(best, against, bestAt, stageVerdict(against, this.shareOf(bestAt)));
    }

    /** The scenarios in which no judged tower bought to {@code stage} holds more alone for a credit than {@code tower}. */
    private List<String> bestAt(String tower, int stage) {
        return this.sheet.scenarios().stream().filter(scenario -> {
            double most = this.rivalsAt(stage).stream().mapToDouble(rival -> this.perCredit(rival, stage, scenario)).max().orElse(0);
            return most > 0 && this.perCredit(tower, stage, scenario) >= most * (1 - TowerSheet.NOISE);
        }).toList();
    }

    /** The share of a mixed wave {@code scenarios} stand for. */
    private double shareOf(List<String> scenarios) {
        return scenarios.stream().mapToDouble(TowerSheet::weightOf).sum()
                / this.sheet.scenarios().stream().mapToDouble(TowerSheet::weightOf).sum();
    }

    /** Every strategy a tower's retune named, set against that tower's other strategies. */
    List<StrategyStanding> strategies() {
        List<StrategyStanding> standings = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            List<Held> named = this.sheet.buildsOf(tower).stream()
                    .filter(build -> build.role().equals(BenchBuilds.STRATEGY)).toList();
            for (Held strategy : named) {
                List<Held> others = named.stream().filter(other -> !other.label().equals(strategy.label())).toList();
                List<String> leads = this.sheet.scenarios().stream()
                        .filter(scenario -> leadsIn(strategy, others, scenario)).toList();
                double bestOther = others.stream().mapToDouble(this::value).max().orElse(Double.NaN);
                standings.add(new StrategyStanding(strategy, leads,
                        strategyVerdict(this.value(strategy), bestOther, this.shareOf(leads))));
            }
        }
        return standings;
    }

    private static boolean leadsIn(Held strategy, List<Held> others, String scenario) {
        double own = strategy.alone(scenario) / strategy.cost();
        double most = others.stream().mapToDouble(other -> other.alone(scenario) / other.cost()).max().orElse(0);
        return own > 0 && !others.isEmpty() && own >= most * (1 - TowerSheet.NOISE);
    }

    /** Every rule a tower's role sets, at every stage, in every scenario it names. */
    List<RoleCheck> roles() {
        List<RoleCheck> checks = new ArrayList<>();
        for (Rule rule : RULES) {
            if (!this.sheet.towers().contains(rule.subject())) {
                continue;
            }
            int last = rule.base() ? this.forkStage(rule.subject()) - 1 : this.sheet.topStage(rule.subject());
            for (int stage = -1; stage <= last; stage++) {
                for (String scenario : rule.scenarios()) {
                    checks.add(new RoleCheck(rule, stage, scenario, judged(rule.relation(),
                            this.perCredit(rule.subject(), stage, scenario), this.rivalsOf(rule, stage, scenario))));
                }
            }
        }
        return checks;
    }

    /** The rival of {@code check} that most breaks its rule, or comes closest to. */
    Rival closest(RoleCheck check) {
        Map<String, Double> rivals = this.rivalsOf(check.rule(), check.stage(), check.scenario());
        double subject = this.perCredit(check.rule().subject(), check.stage(), check.scenario());
        String closest = rivals.keySet().stream().reduce((a, b) -> {
            boolean first = switch (check.rule().relation()) {
                case CEILING -> rivals.get(a) >= rivals.get(b);
                case FLOOR -> rivals.get(a) <= rivals.get(b);
                case EQUAL -> Math.abs(Math.log(rivals.get(a) / subject)) >= Math.abs(Math.log(rivals.get(b) / subject));
            };
            return first ? a : b;
        }).orElse(NONE);
        Optional<String> rivalTower = this.sheet.towers().stream()
                .filter(tower -> this.sheet.bare(tower).name().equals(closest)).findFirst();
        return new Rival(closest, rivals.getOrDefault(closest, Double.NaN),
                rivalTower.map(tower -> this.most(tower, check.stage(), check.scenario())).orElse(Double.NaN));
    }

    /** What a credit of each rival {@code rule} names holds alone of {@code scenario} at {@code stage}, by its name. */
    private Map<String, Double> rivalsOf(Rule rule, int stage, String scenario) {
        Map<String, Double> rivals = new LinkedHashMap<>();
        for (String rival : this.rivalsAt(stage)) {
            boolean named = rule.rivals().isEmpty() || rule.rivals().contains(rival);
            if (named && !rival.equals(rule.subject())) {
                rivals.put(this.sheet.bare(rival).name(), this.perCredit(rival, stage, scenario));
            }
        }
        return rivals;
    }

    /**
     * What a credit of {@code tower} bought to {@code stage} holds alone of {@code scenario}, over the median of the
     * judged towers bought to the same stage; nothing when they hold nothing.
     */
    double profile(String tower, int stage, String scenario) {
        double median = median(this.rivalsAt(stage).stream().mapToDouble(rival -> this.perCredit(rival, stage, scenario)));
        return median > 0 ? this.perCredit(tower, stage, scenario) / median : Double.NaN;
    }

    /** What {@code tier} of {@code tower}'s best whole tree costs, now and as suggested, against its rivals. */
    TierCost tier(String tower, int tier) {
        List<NodePrice> nodes = this.tierNodes(tower, tier);
        double mine = (double) nodes.stream().mapToInt(NodePrice::suggested).sum() / this.towerPrice(tower);
        double rivals = median(this.rivalsAt(tier).stream().mapToDouble(rival ->
                (double) this.tierNodes(rival, tier).stream().mapToInt(NodePrice::suggested).sum() / this.towerPrice(rival)));
        return new TierCost(nodes, mine, mine / rivals, tierVerdict(mine / rivals));
    }

    /** The prices of the nodes of {@code tier} that {@code tower}'s best whole tree owns. */
    private List<NodePrice> tierNodes(String tower, int tier) {
        Held top = this.best(tower, this.sheet.topStage(tower));
        return this.pricer.lines(tower).stream()
                .filter(line -> Integer.parseInt(line.tier()) == tier && top.owned().contains(line.node()))
                .map(line -> this.pricer.price(tower, line)).toList();
    }

    /** Every cluster and fork with at least two members measured, member by member, as the whole tree holds with each. */
    List<ClusterStanding> clusters() {
        List<ClusterStanding> standings = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (Cluster cluster : this.pricer.clusters(tower)) {
                Map<String, Held> taken = new LinkedHashMap<>();
                cluster.members().forEach(member -> this.taking(tower, cluster, member).ifPresent(build -> taken.put(member, build)));
                if (taken.size() < 2) {
                    continue;
                }
                List<Pick> picks = taken.entrySet().stream().map(entry -> this.pick(tower, entry.getKey(), entry.getValue())).toList();
                List<String> verdicts = pickVerdicts(picks);
                List<MemberStanding> members = new ArrayList<>();
                int next = 0;
                for (Held build : taken.values()) {
                    Pick pick = picks.get(next);
                    members.add(new MemberStanding(build, pick, pick.aheadAt(picks), verdicts.get(next)));
                    next++;
                }
                standings.add(new ClusterStanding(tower, cluster, members));
            }
        }
        return standings;
    }

    /** The whole tree bought with {@code member} of {@code cluster}, by the build of it that pays best. */
    private Optional<Held> taking(String tower, Cluster cluster, String member) {
        boolean first = cluster.members().getFirst().equals(member);
        return this.sheet.stage(tower, this.sheet.topStage(tower)).stream()
                .filter(build -> cluster.fork()
                        ? build.side().equals(member) && build.member().isEmpty()
                        : build.owned().contains(member) && build.member().equals(first ? "" : member))
                .max((a, b) -> Double.compare(this.value(a), this.value(b)));
    }

    private Pick pick(String tower, String member, Held build) {
        Map<String, Double> byScenario = new LinkedHashMap<>();
        this.sheet.scenarios().forEach(scenario -> byScenario.put(scenario, this.sheet.contribution(build, scenario) / build.cost()));
        String name = this.sheet.buildsOf(tower).stream().filter(other -> other.node().equals(member) && !other.nodeName().isEmpty())
                .map(Held::nodeName).findFirst().orElse(member);
        return new Pick(name, this.sheet.power(build) / build.cost(), byScenario);
    }

    /** Worth over cost: what a credit spent on {@code build} buys, in credits of bare tower. */
    double value(Held build) {
        return this.sheet.worth(build) / build.cost();
    }

    /** {@code tower} bought whole to {@code stage}, by the build that pays best. */
    Held best(String tower, int stage) {
        return this.sheet.stage(tower, stage).stream().max((a, b) -> Double.compare(this.value(a), this.value(b))).orElseThrow();
    }

    /** The middle of what a credit buys of the judged towers bought to {@code stage}. */
    private double medianValue(int stage) {
        return median(this.rivalsAt(stage).stream().mapToDouble(rival -> this.value(this.best(rival, stage))));
    }

    /** The judged towers that are bought to {@code stage}. */
    private List<String> rivalsAt(int stage) {
        return this.sheet.rivals().stream().filter(tower -> !this.sheet.stage(tower, stage).isEmpty()).toList();
    }

    /** The Walkers of {@code scenario} a credit holds alone, by {@code tower}'s best build of {@code stage} for it. */
    double perCredit(String tower, int stage, String scenario) {
        return this.sheet.stage(tower, stage).stream().mapToDouble(build -> build.alone(scenario) / build.cost()).max()
                .orElse(Double.NaN);
    }

    /** The Walkers of {@code scenario} {@code tower}'s best build of {@code stage} for it holds alone. */
    double most(String tower, int stage, String scenario) {
        return this.sheet.stage(tower, stage).stream().mapToDouble(build -> build.alone(scenario)).max().orElse(Double.NaN);
    }

    /** The first stage at which {@code tower}'s builds take a side of its fork; past its top when it has none. */
    private int forkStage(String tower) {
        return this.sheet.buildsOf(tower).stream().filter(build -> build.isFull() && !build.side().isEmpty())
                .mapToInt(Held::stage).min().orElse(this.sheet.topStage(tower) + 1);
    }

    private static double median(DoubleStream values) {
        double[] sorted = values.sorted().toArray();
        if (sorted.length == 0) {
            return Double.NaN;
        }
        return sorted.length % 2 == 1 ? sorted[sorted.length / 2] : (sorted[sorted.length / 2 - 1] + sorted[sorted.length / 2]) / 2;
    }
}
