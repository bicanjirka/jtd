package td.balance;

import td.balance.TowerSheet.Held;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

/**
 * What each node of a tower's tree is worth, as the bench measured it, and the price that follows. A node's worth is
 * its share of what its tree adds to the bare tower, and its price is that worth, rounded, at the same rate in every
 * tier: a later node costs more only by doing more. A node that moves nothing measured keeps its price, and so does one
 * that only answers what some enemies do ({@link Counters}).
 */
final class NodePricer {

    /** A node that moves a build's power by less than this, whatever it is bought on, is not measured. */
    static final double QUIET = 0.025;
    /** How far a price may sit from the one suggested and still be right. */
    static final double PRICE_BAND = 0.25;
    /** The credits a small price may be off by: under it, a rerun of the bench moves the suggestion as far. */
    static final int SMALL_CHANGE = 2;
    /** The share of a whole tree's power one node may carry. */
    private static final double KEYSTONE = 0.35;
    /** The share of a whole tree's power a node may cost it before it is a trap. */
    private static final double SINKS = 2 * TowerSheet.NOISE;
    private static final double MOVE = 1.12;
    private static final int MOVES = 3;
    /** The step every price is a multiple of, and so the least a node costs. */
    private static final int READABLE = 5;

    private final TowerSheet sheet;
    private final Map<String, List<Cluster>> clusters;
    private final Counters counters;

    NodePricer(TowerSheet sheet, Map<String, List<Cluster>> clusters, Counters counters) {
        this.sheet = sheet;
        this.counters = counters;
        this.clusters = Map.copyOf(clusters);
    }

    /** A cluster of a tree, or its fork: the members a tower takes one of. */
    record Cluster(String name, List<String> members, boolean fork) {
    }

    /** What the bench read of a node: nothing, a gain in one build and a loss in another, a loss in each, or a worth. */
    enum Reading { QUIET, MIXED, LOWERS, MEASURED }

    /**
     * A node's price as measured.
     *
     * @param fair      its worth as a round price; nothing when it has no measured worth
     * @param suggested the price to give it
     */
    record Price(int fair, int suggested, String verdict) {
    }

    /**
     * A node's price as its tree has it.
     *
     * @param now       what it costs now
     * @param fair      its own worth as a round price; nothing when it has no measured worth
     * @param suggested the price to give it, shared with its cluster or fork
     */
    record NodePrice(int now, int fair, int suggested, String verdict) {
    }

    /**
     * What a node adds, in credits.
     *
     * @param alone  on only the nodes it needs
     * @param inTier to its tier bought whole
     * @param atTop  to the whole tree
     * @param worth  its share of the tree: of what its tier adds when bought, and of what the whole tree adds
     * @param share  the part of the whole tree's power lost without it
     */
    record NodeWorth(double alone, OptionalDouble inTier, OptionalDouble atTop, double worth, double share,
                     Reading reading) {

        static NodeWorth of(double alone, OptionalDouble inTier, OptionalDouble atTop) {
            return new NodeWorth(alone, inTier, atTop, alone, 0, Reading.MEASURED);
        }

        NodeWorth read(double shareOfTree, double lost, Reading as) {
            return new NodeWorth(this.alone, this.inTier, this.atTop, shareOfTree, lost, as);
        }
    }

    /**
     * The price of a node worth {@code worth} credits, at the same rate in every tier: a later node costs more only
     * by doing more. A node with no measured worth keeps the price it has: there is nothing to move it by.
     */
    static Price priced(Reading reading, double worth, int now) {
        if (reading == Reading.QUIET) {
            return new Price(0, now, "UNMEASURED utility: nothing the bench fights shows it; its price is kept");
        }
        if (reading == Reading.MIXED) {
            return new Price(0, READABLE, "UNMEASURED: it adds to one build and takes from another");
        }
        if (reading == Reading.LOWERS) {
            return new Price(0, READABLE, "BREACH lowers what its builds hold");
        }
        int fair = readable(worth);
        return new Price(fair, fair, priceVerdict(now, fair));
    }

    /** Whether a price of {@code now} is near enough the {@code suggested} one. */
    static String priceVerdict(int now, int suggested) {
        return Math.abs(now - suggested) <= Math.max(SMALL_CHANGE, PRICE_BAND * suggested) ? ReportPage.OK
                : "WARN price " + now + " -> " + suggested;
    }

    /** {@code credits} as a price: a multiple of the price step, and one step at the least. */
    static int readable(double credits) {
        return Math.max(READABLE, (int) Math.round(credits / READABLE) * READABLE);
    }

    /** The clusters and the fork of {@code tower}'s tree. */
    List<Cluster> clusters(String tower) {
        return this.clusters.getOrDefault(tower, List.of());
    }

    /** The builds that weigh one node each of {@code tower}'s tree, in the order stored. */
    List<Held> lines(String tower) {
        return this.sheet.buildsOf(tower).stream().filter(build -> build.role().equals(BenchBuilds.LINE)).toList();
    }

    /** The price of the node {@code line} weighs, and whether it is right. */
    NodePrice price(String tower, Held line) {
        NodeWorth worth = this.worth(tower, line);
        int now = line.cost() - this.versus(line).cost();
        Price own = this.ownPrice(tower, line);
        int suggested = this.suggested(tower, line);
        String verdict = own.fair() > 0 ? priceVerdict(now, suggested) : own.verdict();
        if (worth.share() <= -SINKS && !verdict.startsWith("BREACH")) {
            verdict = String.format(Locale.ROOT, "BREACH the whole tree holds %.0f%% more without it; %s", -worth.share() * 100,
                    verdict);
        } else if (worth.share() >= KEYSTONE && !verdict.startsWith("BREACH")) {
            verdict = String.format(Locale.ROOT, "DOMINANT node: %.0f%% of the whole tree's power; %s", worth.share() * 100, verdict);
        }
        String rest = verdict;
        return new NodePrice(now, own.fair(), suggested, this.counters.runaway(tower, line.node())
                .map(runs -> runs + "; " + rest).orElse(verdict));
    }

    /**
     * The price the node {@code line} weighs comes to by itself. What a mixed wave shows may raise a counter's price and
     * never lowers it, since that leaves out what the node is for.
     */
    private Price ownPrice(String tower, Held line) {
        NodeWorth worth = this.worth(tower, line);
        int now = line.cost() - this.versus(line).cost();
        Price measured = priced(worth.reading(), worth.worth(), now);
        return this.counters.answer(tower, line.node()).filter(_ -> measured.suggested() < now || measured.fair() == 0)
                .map(answer -> new Price(0, now, measured.verdict().startsWith("BREACH") ? measured.verdict() + "; " + answer : answer))
                .orElse(measured);
    }

    /**
     * The price to give the node {@code line} weighs: its own, or, in a cluster or a fork, the dearest measured
     * member's, since a tower that owns one member switches to another for nothing.
     */
    int suggested(String tower, Held line) {
        List<Price> members = this.clusters(tower).stream()
                .filter(cluster -> cluster.members().contains(line.node()))
                .flatMap(cluster -> cluster.members().stream())
                .flatMap(member -> this.weighing(tower, BenchBuilds.LINE, member).stream())
                .map(member -> this.ownPrice(tower, member)).toList();
        int measured = members.stream().filter(price -> price.fair() > 0).mapToInt(Price::suggested).max().orElse(0);
        if (measured > 0) {
            return measured;
        }
        return members.stream().mapToInt(Price::suggested).max().orElse(this.ownPrice(tower, line).suggested());
    }

    /** What the node {@code line} weighs adds, alone, to its tier and to the whole tree, and how the bench read it. */
    NodeWorth worth(String tower, Held line) {
        List<Held> inTier = this.weighing(tower, BenchBuilds.WITHOUT, line.node());
        List<Held> atTop = this.weighing(tower, BenchBuilds.WITHOUT_AT_TOP, line.node());
        double rate = this.sheet.rate();
        double added = this.sheet.power(line) - this.sheet.power(this.versus(line));
        NodeWorth worth = NodeWorth.of(added / rate, inTier.stream().mapToDouble(less -> this.ownPower(less) / rate).average(),
                atTop.stream().mapToDouble(less -> this.ownPower(less) / rate).average());
        OptionalDouble ofTier = inTier.stream().mapToDouble(less -> this.tierScale(less) * this.ownPower(less) / rate).average();
        OptionalDouble ofTree = atTop.stream().mapToDouble(less -> this.treeScale(less) * this.ownPower(less) / rate).average();
        double ofBoth = DoubleStream.concat(ofTier.stream(), ofTree.stream()).average().orElse(added / rate);
        double share = atTop.stream().mapToDouble(less -> this.ownPower(less) / this.sheet.power(this.versus(less))).average()
                .orElse(0);
        List<Double> moves = new ArrayList<>(List.of(added / Math.max(this.sheet.power(line), this.sheet.power(this.versus(line)))));
        List<Double> clean = new ArrayList<>();
        for (Held less : Stream.concat(inTier.stream(), atTop.stream()).toList()) {
            double move = this.ownPower(less) / this.sheet.power(this.versus(less));
            moves.add(move);
            if (this.wentWith(less).isEmpty()) {
                clean.add(move);
            }
        }
        Reading reading = Reading.MEASURED;
        if (moves.stream().allMatch(move -> Math.abs(move) < QUIET)) {
            reading = Reading.QUIET;
        } else if (!clean.isEmpty() && clean.stream().allMatch(move -> move < -QUIET)) {
            reading = Reading.LOWERS;
        } else if (ofBoth <= 0) {
            reading = Reading.MIXED;
        }
        return worth.read(ofBoth, share, reading);
    }

    /** The nodes a build lost along with the one {@code less} is there to weigh: the ones that need it. */
    private List<String> wentWith(Held less) {
        return this.versus(less).owned().stream()
                .filter(node -> !less.owned().contains(node) && !node.equals(less.node())).toList();
    }

    /**
     * The power the node {@code less} lacks adds by itself: what the build loses without it, less what the nodes
     * that went with it add. A node others need is not credited with them; one that only opens the way adds nothing.
     */
    private double ownPower(Held less) {
        Held whole = this.versus(less);
        double lost = this.sheet.power(whole) - this.sheet.power(less);
        List<String> with = this.wentWith(less);
        for (String node : with) {
            List<Held> views = this.weighing(less.tower(), less.role(), node);
            lost -= views.stream().filter(view -> view.versus().equals(less.versus())).findFirst()
                    .or(() -> views.stream().findFirst()).map(view -> Math.max(0, this.ownPower(view))).orElse(0.0);
        }
        return with.isEmpty() ? lost : Math.max(0, lost);
    }

    /**
     * What turns the power a node adds to its tier into its share of the tier's step. Nodes multiply each other, so
     * what a tier loses without each of its nodes adds up to more than the tier adds to the tiers below it; the
     * scale brings the sum back to that step, by the tier's first build on the same side of the fork.
     */
    private double tierScale(Held less) {
        Held whole = this.versus(less);
        Held first = this.sheet.stage(less.tower(), whole.stage()).stream()
                .filter(build -> build.side().equals(whole.side()) && build.member().isEmpty()).findFirst().orElse(whole);
        List<Held> below = this.sheet.stage(less.tower(), whole.stage() - 1);
        Held before = below.stream().filter(build -> build.side().equals(whole.side()) && build.member().isEmpty()).findFirst()
                .or(() -> below.stream().filter(build -> build.side().isEmpty() && build.member().isEmpty()).findFirst())
                .orElse(this.sheet.bare(less.tower()));
        double step = this.sheet.power(first) - this.sheet.power(before);
        double sum = this.sheet.buildsOf(less.tower()).stream()
                .filter(view -> view.role().equals(BenchBuilds.WITHOUT) && view.versus().equals(first.label()))
                .mapToDouble(view -> Math.max(0, this.ownPower(view))).sum();
        return step > 0 && sum > 0 ? step / sum : 1;
    }

    /**
     * What turns the power a node adds to the whole tree into its share of what the tree adds to the bare tower, by
     * the first whole tree on the same side of the fork.
     */
    private double treeScale(Held less) {
        Held whole = this.versus(less);
        Held first = this.sheet.stage(less.tower(), whole.stage()).stream()
                .filter(build -> build.side().equals(whole.side()) && build.member().isEmpty()).findFirst().orElse(whole);
        double step = this.sheet.power(first) - this.sheet.power(this.sheet.bare(less.tower()));
        double sum = this.sheet.buildsOf(less.tower()).stream()
                .filter(view -> view.role().equals(BenchBuilds.WITHOUT_AT_TOP) && view.versus().equals(first.label()))
                .mapToDouble(view -> Math.max(0, this.ownPower(view))).sum();
        return step > 0 && sum > 0 ? step / sum : 1;
    }

    /**
     * The scenarios the node changes most in the whole tree, alone, most first: what the tree holds with it over what
     * it holds without it.
     */
    Map<String, Double> moves(String tower, String node) {
        List<Held> views = this.weighing(tower, BenchBuilds.WITHOUT_AT_TOP, node);
        if (views.isEmpty()) {
            return Map.of();
        }
        Held less = views.getFirst();
        Held whole = this.versus(less);
        Map<String, Double> ratios = new LinkedHashMap<>();
        for (String scenario : this.sheet.scenarios()) {
            double with = whole.alone(scenario);
            double without = less.alone(scenario);
            if (with > 0 && without > 0 && (with / without >= MOVE || without / with >= MOVE)) {
                ratios.put(scenario, with / without);
            } else if (with > 0 && without == 0) {
                ratios.put(scenario, Double.POSITIVE_INFINITY);
            }
        }
        Map<String, Double> most = new LinkedHashMap<>();
        ratios.entrySet().stream()
                .sorted((a, b) -> Double.compare(Math.abs(Math.log(b.getValue())), Math.abs(Math.log(a.getValue()))))
                .limit(MOVES).forEachOrdered(move -> most.put(move.getKey(), move.getValue()));
        return most;
    }

    private List<Held> weighing(String tower, String role, String node) {
        return this.sheet.buildsOf(tower).stream().filter(build -> build.role().equals(role) && build.node().equals(node)).toList();
    }

    private Held versus(Held build) {
        return this.sheet.build(build.tower(), build.versus()).orElseThrow();
    }
}
