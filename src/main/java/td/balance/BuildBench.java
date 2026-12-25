package td.balance;

import ch.qos.logback.classic.Level;
import td.MeasuringRun;
import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.Duel;
import td.balance.BenchLane.HouseCaster;
import td.balance.BenchLane.Stand;
import td.balance.BenchScenarios.Scenario;
import td.balance.BenchTeam.Member;
import td.enemy.Rank;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Measures builds named on the command line, each alone and in a team, against the scenarios teams fight and against real
 * bosses: the question a change to one node or a choice between two builds asks, which the whole bench answers only for the
 * builds it reads off the trees.
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=td.balance.BuildBench -Dexec.args="--builds beacon=full:4,sniper=strategy:crit --each-node"
 * </pre>
 *
 * A build is {@code tower=label}, a label of the bench's ({@code bare}, {@code full:4}, {@code strategy:crit}), or
 * {@code tower=node+node}, which buys what those nodes need too. {@code --team} names the towers round it in the same words;
 * without it they are the judged team the bench stored at the build's own tier, less the build's tower. {@code --each-node}
 * measures the build again without each of its nodes. {@code --scenarios} and {@code --bosses} choose other fights;
 * {@code --first-seed} fights the scenarios on other seeds, a second reading of what a first one picked. {@code --spells}
 * has the house caster cast each tower's player's spell, which nobody casts without it. Every run stores
 * {@code named-builds.tsv} anew.
 */
public final class BuildBench {

    private static final String SHEET = "named-builds";
    private static final Set<String> BOSSES = Set.of("knight");
    private static final double FIRST_GUESS = 60;
    private static final String NOTHING = "";

    private final List<Scenario> scenarios;
    private final List<String> bosses;
    private final WalkerWeights weights;
    private final HouseCaster caster;
    private final CapacityMeter meter;
    // A fight repeats from its seed, and the team without the tower is asked for once a build.
    private final Map<List<Stand>, Held> known = new ConcurrentHashMap<>();

    private BuildBench(CapacitySearch search, List<Scenario> scenarios, List<String> bosses, WalkerWeights weights,
                       HouseCaster caster) {
        this.scenarios = scenarios;
        this.bosses = bosses;
        this.weights = weights;
        this.caster = caster;
        this.meter = new CapacityMeter(search, scenarios, weights, caster);
    }

    /**
     * What some towers hold.
     *
     * @param walkers of each scenario, in Walkers
     * @param duels   how they did against each boss
     */
    private record Held(List<Double> walkers, List<Duel> duels) {
    }

    /** Measures the builds asked for, prints them and stores the sheet. */
    public static void main(String[] args) {
        MeasuringRun.begin(BuildBench.class, Level.WARN, ReportPage::say);
        ToolArguments given = ToolArguments.of(args, Set.of("--builds", "--team", "--scenarios", "--bosses", "--first-seed"),
                Set.of("--each-node", "--spells"));
        List<Member> builds = given.value("--builds").map(BuildBench::membersOf)
                .orElseThrow(() -> new IllegalArgumentException("Say which builds: --builds sniper=full:4,beacon=beacon.daylight"));
        Optional<List<Member>> team = given.value("--team").map(BuildBench::membersOf);
        Set<String> named = given.words("--scenarios");
        List<Scenario> scenarios = named.isEmpty() ? BenchScenarios.teamed(BenchScenarios.all())
                : BenchScenarios.all().stream().filter(scenario -> !scenario.beside() && named.contains(scenario.name())).toList();
        List<String> bosses = List.copyOf(given.value("--bosses").isEmpty() ? BOSSES : given.words("--bosses"));
        CapacitySearch search = CapacitySearch.standard()
                .from(given.value("--first-seed").map(Long::parseLong).orElse(CapacitySearch.FIRST_SEED));
        BuildBench bench = new BuildBench(search, scenarios, bosses, WalkerWeights.stored(),
                given.has("--spells") ? HouseCaster.ON : HouseCaster.OFF);
        long started = System.nanoTime();

        List<List<String>> rows = new ArrayList<>();
        for (Member member : builds) {
            rows.addAll(bench.rows(member, List.of(), given.has("--each-node")));
            rows.addAll(bench.rows(member, team.orElseGet(() -> storedRound(member)), given.has("--each-node")));
        }
        ReportPage.Table table = ReportPage.Table.of("Named builds", bench.header(), rows).noted("""
                What each build holds of each scenario in Walkers, alone and with the towers round it; mix: of a mixed wave;
                of whole: that over what the whole build holds in the same place. A boss has its own health: killed and the
                seconds it took from the first hit, or the share of its health it got through with. spells: whether each tower's
                player's spell was cast, at its own aim, or by nobody.""");
        ReportPage.store(SHEET, table);
        ReportPage.say(table);
        ReportPage.say(String.format(Locale.ROOT, "Measured in %d s. Stored in %s", (System.nanoTime() - started) / 1_000_000_000L,
                ReportPage.FOLDER.resolve(SHEET + ".tsv")));
    }

    private static List<Member> membersOf(String words) {
        return Arrays.stream(words.toLowerCase(Locale.ROOT).split(",")).map(word -> {
            String[] sides = word.split("=", 2);
            TowerFactory.Type type = Arrays.stream(TowerFactory.Type.values())
                    .filter(one -> one.name().toLowerCase(Locale.ROOT).equals(sides[0])).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No tower is called '" + sides[0] + "'"));
            if (sides.length < 2) {
                throw new IllegalArgumentException("Say which build of " + sides[0] + ": " + sides[0] + "=full:4");
            }
            return new Member(type, BenchBuilds.named(type, sides[1]));
        }).toList();
    }

    /** The judged team the bench stored at the tier {@code member} is built to, without a tower of its kind. */
    private static List<Member> storedRound(Member member) {
        int tier = member.build().owned().isEmpty() ? -1
                : IntStream.range(0, BenchLane.treeOf(member.type()).tiers().size())
                .filter(i -> BenchLane.treeOf(member.type()).tiers().get(i).xp() <= member.build().xp()).max().orElse(0);
        List<TeamSheet.Team> climb = TeamSheet.stored().climb(TeamMeter.JUDGED);
        TeamSheet.Team team = climb.stream().filter(standing -> standing.stage() == tier).findFirst().orElseGet(climb::getLast);
        return Arrays.stream(team.builds().split(" ")).map(word -> word.split("=", 2))
                .filter(sides -> !sides[0].equals(member.type().name()))
                .map(sides -> {
                    TowerFactory.Type type = TowerFactory.Type.valueOf(sides[0]);
                    return new Member(type, BenchBuilds.named(type, sides[1]));
                }).toList();
    }

    private List<String> header() {
        List<String> header = new ArrayList<>(List.of("tower", "build", "round it", "less", "cost", "spells"));
        this.scenarios.forEach(scenario -> header.add(scenario.name()));
        header.addAll(List.of("mix", "of whole"));
        header.addAll(this.bosses);
        return header;
    }

    /** {@code member} with {@code team} round it, the team by itself, and when asked {@code member} without each of its nodes. */
    private List<List<String>> rows(Member member, List<Member> team, boolean eachNode) {
        List<Build> builds = new ArrayList<>(List.of(member.build()));
        if (eachNode) {
            builds.addAll(BenchBuilds.lessEach(member.type(), member.build()));
        }
        List<List<Stand>> defences = new ArrayList<>(builds.stream()
                .map(build -> BenchTeam.standing(Stream.concat(Stream.of(new Member(member.type(), build)), team.stream()).toList()))
                .toList());
        if (!team.isEmpty()) {
            defences.add(BenchTeam.standing(team));
        }
        List<Held> held = defences.parallelStream().map(this::held).toList();
        double whole = this.mix(held.getFirst());
        String round = team.isEmpty() ? "nothing" : "team";
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < builds.size(); i++) {
            Build build = builds.get(i);
            rows.add(this.row(List.of(member.type().name(), member.build().label(), round, build == member.build() ? NOTHING : build.node(),
                    String.valueOf(build.cost())), held.get(i), whole));
        }
        if (!team.isEmpty()) {
            rows.add(this.row(List.of(member.type().name(), "none", round, NOTHING, "0"), held.getLast(), whole));
        }
        return rows;
    }

    private List<String> row(List<String> who, Held held, double whole) {
        List<String> row = new ArrayList<>(who);
        row.add(this.caster == HouseCaster.ON ? "cast" : "not cast");
        held.walkers().forEach(walkers -> row.add(String.format(Locale.ROOT, "%.2f", walkers)));
        double mix = this.mix(held);
        row.add(String.format(Locale.ROOT, "%.2f", mix));
        row.add(whole == 0 ? "-" : ReportPage.number(mix / whole));
        held.duels().forEach(duel -> row.add(duel.died() ? String.format(Locale.ROOT, "killed in %.0f s", duel.seconds())
                : String.format(Locale.ROOT, "%.0f%% left", duel.left() * 100)));
        return row;
    }

    private Held held(List<Stand> defence) {
        Held before = this.known.get(defence);
        if (before != null) {
            return before;
        }
        Held held = new Held(this.scenarios.parallelStream().map(scenario -> this.meter.threshold(scenario, defence, FIRST_GUESS)
                * this.weights.walkersAPoint(scenario)).toList(),
                this.bosses.parallelStream().map(kind -> BenchLane.duel(BenchLane.sending(List.of(),
                        EnemyMeter.group(kind, Rank.BOSS)), defence, this.caster)).toList());
        this.known.put(defence, held);
        return held;
    }

    private double mix(Held held) {
        double total = 0;
        double of = 0;
        for (int i = 0; i < this.scenarios.size(); i++) {
            double weight = TowerSheet.weightOf(this.scenarios.get(i).name());
            total += weight * held.walkers().get(i);
            of += weight;
        }
        return of == 0 ? 0 : total / of;
    }
}
