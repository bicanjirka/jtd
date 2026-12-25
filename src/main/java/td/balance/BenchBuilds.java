package td.balance;

import td.GameEngine;
import td.balance.BenchLane.Stand;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The builds of a tower the bench measures, read off its upgrade tree, so a new tier, node, cluster or tower is
 * measured with no change here: the bare tower; every node alone on the nodes it needs ({@code line}) against those
 * nodes without it; every tier bought whole ({@code full}), one family for each side of a fork and one for each other
 * member of a cluster; the bare tower and every whole tier again at the XP of each higher tier that gives ({@code raised}),
 * as a player has it who stops buying while the XP climbs; every node taken out of the whole tier it sits in
 * ({@code without}) and out of the whole tree ({@code without-top}); and every strategy a retune names.
 */
final class BenchBuilds {

    static final String BARE = "bare";
    static final String LINE = "line";
    static final String BEFORE = "before";
    static final String FULL = "full";
    static final String WITHOUT = "without";
    static final String WITHOUT_AT_TOP = "without-top";
    static final String RAISED = "raised";
    /** Ends a raised build's label: the label of the build it raises, then this, then the tier it stands at. */
    static final String AT = "@";
    static final String STRATEGY = "strategy";
    /** Nodes only a strategy buys: a situational node no tier, cluster or whole-tree build owns, so it never drags them. */
    static final Set<String> STRATEGY_ONLY = Set.of("mortar.flare", "mortar.fire_for_effect");
    private static final String SEPARATOR = ":";

    private BenchBuilds() {
    }

    /**
     * One build of a tower.
     *
     * @param label  its name among the tower's builds
     * @param role   {@link #BARE}, {@link #LINE}, {@link #BEFORE}, {@link #FULL}, {@link #RAISED}, {@link #WITHOUT}
     *               or {@link #WITHOUT_AT_TOP}
     * @param node   the node it is there to weigh; for a full tier, the cluster member that is not the first, if any
     * @param versus the label of the build it is set against, or nothing
     * @param owned  the nodes it owns, in the order bought
     * @param cost   the tower and those nodes, at list price
     * @param xp     the XP it stands at: the gate of the tier it is measured in, so it holds the free bonus of every
     *               tier up to that one, and a build and the one it is set against hold the same
     */
    record Build(String label, String role, String node, String versus, List<String> owned, int cost, int xp) {

        static Build of(String label, String role, Resolved bought) {
            return new Build(label, role, "", "", bought.owned(), bought.cost(), 0);
        }

        Build weighing(String weighed, String against) {
            return new Build(this.label, this.role, weighed, against, this.owned, this.cost, this.xp);
        }

        /** The same build standing in {@code tier} of {@code tree}, with the XP that opens it. */
        Build inTier(UpgradeTree tree, int tier) {
            int xp = tree.tiers().get(Math.min(tier, tree.tiers().size() - 1)).xp();
            return new Build(this.label, this.role, this.node, this.versus, this.owned, this.cost, xp);
        }

        /** The same nodes standing at the XP of {@code tier}, as the build a player stopped buying with. */
        Build raisedTo(UpgradeTree tree, int tier) {
            return new Build(this.label + AT + tier, RAISED, "", "", this.owned, this.cost, tree.tiers().get(tier).xp());
        }

        /** It on {@code cell}, as a tower of {@code type}. */
        Stand on(TowerFactory.Type type, Point cell) {
            return new Stand(type, cell, this.owned, this.xp);
        }

        /** The same for any two builds that own the same nodes at the same XP. */
        String key() {
            return this.xp + ":" + this.owned.stream().sorted().collect(Collectors.joining(" "));
        }
    }

    /** What a tower ended up owning of the nodes it was asked to buy, and what that and the tower cost. */
    record Resolved(List<String> owned, int cost) {
    }

    /**
     * Every build of {@code type} worth measuring, the bare tower first. Two builds may own the same nodes under
     * different labels; they are measured once.
     */
    static List<Build> of(TowerFactory.Type type) {
        UpgradeTree tree = BenchLane.treeOf(type);
        Map<String, Build> builds = new LinkedHashMap<>();
        Build bare = Build.of(BARE, BARE, resolve(type, Set.of()));
        builds.put(BARE, bare);
        int lastTier = tree.lastGivingTier();
        raise(builds, tree, bare, 0, lastTier);
        for (UpgradeNode node : tree.nodes()) {
            Set<String> line = tree.pathTo(node).stream().map(UpgradeNode::id)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Resolved with = resolve(type, line);
            line.remove(node.id());
            Resolved before = resolve(type, line);
            String versus = before.owned().isEmpty() && node.tier() == 0 ? BARE : label(BEFORE, node.id());
            builds.putIfAbsent(versus, Build.of(versus, BEFORE, before).weighing(node.id(), "").inTier(tree, node.tier()));
            builds.put(label(LINE, node.id()), Build.of(label(LINE, node.id()), LINE, with).weighing(node.id(), versus)
                    .inTier(tree, node.tier()));
        }
        int top = tree.nodes().stream().mapToInt(UpgradeNode::tier).max().orElse(0);
        Optional<UpgradeCluster> fork = tree.fork();
        int forkTier = fork.map(sides -> tierOf(tree, sides)).orElse(Integer.MAX_VALUE);
        Set<String> weighed = new HashSet<>();
        for (String family : fork.map(UpgradeCluster::memberIds).orElse(List.of(""))) {
            for (Map<UpgradeCluster, String> picking : pickings(tree)) {
                Map<UpgradeCluster, String> chosen = new LinkedHashMap<>(picking);
                fork.ifPresent(sides -> chosen.put(sides, family));
                Map<UpgradeCluster, String> picks = followed(tree, chosen);
                String other = picking.values().stream().findFirst().orElse("");
                int from = picking.keySet().stream().mapToInt(cluster -> tierOf(tree, cluster)).findFirst().orElse(0);
                for (int tier = from; tier <= top; tier++) {
                    Resolved full = resolve(type, candidates(tree, tier, picks, ""));
                    if (!other.isEmpty() && !full.owned().contains(other)) {
                        continue;
                    }
                    String side = tier >= forkTier ? family : "";
                    String label = label(FULL, side, String.valueOf(tier), other);
                    builds.putIfAbsent(label, Build.of(label, FULL, full).weighing(other, "").inTier(tree, tier));
                    raise(builds, tree, builds.get(label), tier, lastTier);
                    for (UpgradeNode node : tree.nodes()) {
                        if (node.tier() == tier && full.owned().contains(node.id())
                                && weighed.add(side + SEPARATOR + node.id())) {
                            String less = label(WITHOUT, side, node.id());
                            builds.put(less, Build.of(less, WITHOUT, resolve(type, candidates(tree, tier, picks, node.id())))
                                    .weighing(node.id(), label).inTier(tree, tier));
                        }
                        if (tier == top && full.owned().contains(node.id())
                                && weighed.add(WITHOUT_AT_TOP + side + SEPARATOR + node.id())) {
                            String less = label(WITHOUT_AT_TOP, side, node.id());
                            builds.put(less, Build.of(less, WITHOUT_AT_TOP,
                                    resolve(type, candidates(tree, tier, picks, node.id()))).weighing(node.id(), label)
                                    .inTier(tree, tier));
                        }
                    }
                }
            }
        }
        for (StrategyBuilds.Strategy strategy : StrategyBuilds.of(type)) {
            String label = label(STRATEGY, strategy.name());
            Resolved bought = resolve(type, strategy.nodes());
            int tier = bought.owned().stream().mapToInt(id -> tree.node(id).orElseThrow().tier()).max().orElse(0);
            builds.put(label, Build.of(label, STRATEGY, bought).inTier(tree, tier));
        }
        return List.copyOf(builds.values());
    }

    /**
     * The build {@code words} name: the label of one the bench measures, or nodes joined by {@code +}, each bought with
     * the nodes it needs and standing at the XP of the highest tier among them. What a node needs is added only when the
     * named nodes can't all be owned as they are: one that needs any of a cluster would bring its first member, not the
     * one named beside it.
     */
    static Build named(TowerFactory.Type type, String words) {
        UpgradeTree tree = BenchLane.treeOf(type);
        Set<String> ids = new LinkedHashSet<>(List.of(words.split("\\+")));
        Optional<String> unknown = ids.stream().filter(id -> tree.node(id).isEmpty()).findFirst();
        return unknown.map(id -> labelled(type, words, id)).orElseGet(() -> owning(type, tree, words, ids));
    }

    /** The build the bench measures under {@code label}; {@code unknown} is the part of it that is no node either. */
    private static Build labelled(TowerFactory.Type type, String label, String unknown) {
        List<Build> builds = of(type);
        return builds.stream().filter(build -> build.label().equals(label)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(type + " has no build and no node '" + unknown
                        + "'. Its whole builds: " + builds.stream().filter(build -> Set.of(FULL, STRATEGY).contains(build.role()))
                        .map(Build::label).collect(Collectors.joining(" "))));
    }

    private static Build owning(TowerFactory.Type type, UpgradeTree tree, String label, Set<String> named) {
        List<UpgradeNode> nodes = named.stream().map(id -> tree.node(id).orElseThrow()).toList();
        Resolved asNamed = resolve(type, named);
        Resolved bought = asNamed.owned().containsAll(named) ? asNamed
                : resolve(type, nodes.stream().flatMap(node -> tree.pathTo(node).stream()).map(UpgradeNode::id)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        if (!bought.owned().containsAll(named)) {
            throw new IllegalArgumentException("No " + type + " owns all of " + label + ": it would own " + bought.owned());
        }
        return Build.of(label, STRATEGY, bought).inTier(tree, nodes.stream().mapToInt(UpgradeNode::tier).max().orElse(0));
    }

    /** {@code whole} once for each node it owns, without that node and the ones that need it, at the same XP. */
    static List<Build> lessEach(TowerFactory.Type type, Build whole) {
        return whole.owned().stream().map(node -> {
            Set<String> rest = new LinkedHashSet<>(whole.owned());
            rest.remove(node);
            Resolved left = resolve(type, rest);
            return new Build(whole.label(), WITHOUT, node, whole.label(), left.owned(), left.cost(), whole.xp());
        }).toList();
    }

    /** {@code build}, which stands in {@code tier}, again in each tier above it up to {@code lastTier}. */
    private static void raise(Map<String, Build> builds, UpgradeTree tree, Build build, int tier, int lastTier) {
        for (int higher = tier + 1; higher <= lastTier; higher++) {
            Build raised = build.raisedTo(tree, higher);
            builds.putIfAbsent(raised.label(), raised);
        }
    }

    /** The builds a tower enters a pair with: bare, and each of its families bought whole. */
    static List<Build> forPairs(TowerFactory.Type type) {
        List<Build> builds = of(type);
        List<Build> wholes = builds.stream()
                .filter(build -> build.role().equals(FULL) && build.node().isEmpty() && !build.owned().isEmpty()).toList();
        int top = wholes.stream().mapToInt(BenchBuilds::tierOf).max().orElse(0);
        List<Build> ends = new ArrayList<>(List.of(builds.getFirst()));
        wholes.stream().filter(build -> tierOf(build) == top).forEach(ends::add);
        return ends;
    }

    /**
     * Every way {@code builds} hold of buying a tower whole to its top tier: each side of a fork with each cluster's
     * first member, then with one other member in turn.
     */
    static List<Build> tops(List<Build> builds) {
        List<Build> wholes = builds.stream().filter(build -> build.role().equals(FULL)).toList();
        int top = wholes.stream().mapToInt(build -> Family.of(build).tier()).max().orElse(0);
        return wholes.stream().filter(build -> Family.of(build).tier() == top).toList();
    }

    /**
     * The climb to {@code top}, one of {@link #tops}: the bare tower, then each tier bought whole on the same side of
     * the fork and with the same cluster member, from the tier that has them.
     */
    static List<Build> climbTo(List<Build> builds, Build top) {
        Family end = Family.of(top);
        Map<Family, Build> wholes = new LinkedHashMap<>();
        builds.stream().filter(build -> build.role().equals(FULL)).forEach(build -> wholes.putIfAbsent(Family.of(build), build));
        List<Build> climb = new ArrayList<>(List.of(builds.getFirst()));
        for (int tier = 0; tier <= end.tier(); tier++) {
            climb.add(Stream.of(new Family(end.side(), tier, end.member()), new Family("", tier, end.member()),
                            new Family(end.side(), tier, ""), new Family("", tier, ""))
                    .filter(wholes::containsKey).map(wholes::get).findFirst().orElseThrow());
        }
        return climb;
    }

    /** What a whole build's label says: the side of the fork it took, the tier it ends with, the cluster member it took in place of the first. */
    private record Family(String side, int tier, String member) {

        static Family of(Build full) {
            String[] parts = full.label().split(SEPARATOR);
            int at = parts[1].chars().allMatch(Character::isDigit) ? 1 : 2;
            return new Family(at == 1 ? "" : parts[1], Integer.parseInt(parts[at]), parts.length > at + 1 ? parts[at + 1] : "");
        }
    }

    /** The tier a full build is bought up to, which ends its label. */
    private static int tierOf(Build full) {
        return Integer.parseInt(full.label().substring(full.label().lastIndexOf(SEPARATOR) + 1));
    }

    private static String label(String... parts) {
        return Arrays.stream(parts).filter(part -> !part.isEmpty()).collect(Collectors.joining(SEPARATOR));
    }

    private static int tierOf(UpgradeTree tree, UpgradeCluster cluster) {
        return tree.node(cluster.memberIds().getFirst()).orElseThrow().tier();
    }

    /**
     * The clusters' members a whole build takes in place of the first, one at a time, after a build that takes every
     * first: a member that comes after another cluster's is no picking of its own, it comes with that one.
     */
    static List<Map<UpgradeCluster, String>> pickings(UpgradeTree tree) {
        List<Map<UpgradeCluster, String>> pickings = new ArrayList<>();
        pickings.add(Map.of());
        for (UpgradeCluster cluster : tree.clusters()) {
            cluster.memberIds().stream().skip(1).filter(member -> !comesWithAnother(tree, member))
                    .forEach(member -> pickings.add(Map.of(cluster, member)));
        }
        return pickings;
    }

    /**
     * {@code picks} with each cluster they leave out taking its first member that comes after what is picked, so a
     * build that takes a member also takes the follow-ups behind it.
     */
    static Map<UpgradeCluster, String> followed(UpgradeTree tree, Map<UpgradeCluster, String> picks) {
        Map<UpgradeCluster, String> all = new LinkedHashMap<>(picks);
        for (UpgradeCluster cluster : tree.clusters()) {
            if (!all.containsKey(cluster)) {
                cluster.memberIds().stream().filter(id -> tree.node(id).flatMap(node -> comesAfter(tree, node))
                                .map(before -> isPicked(tree, all, before)).orElse(true))
                        .findFirst().ifPresent(id -> all.put(cluster, id));
            }
        }
        return all;
    }

    /**
     * Whether {@code member} comes after a member of another cluster, not of the fork: a build takes it with that member,
     * never on its own.
     */
    private static boolean comesWithAnother(UpgradeTree tree, String member) {
        return tree.node(member).flatMap(node -> comesAfter(tree, node)).isPresent();
    }

    /**
     * The member of another cluster, not of the fork, that {@code node} comes after, the nearest on its way: the fork
     * side it may also sit behind is a family of its own, and a node that any member of a cluster leads to comes after
     * none of them.
     */
    private static Optional<UpgradeNode> comesAfter(UpgradeTree tree, UpgradeNode node) {
        return tree.pathTo(node).reversed().stream()
                .filter(before -> tree.clusters().stream()
                        .anyMatch(cluster -> tree.memberBehind(node, cluster).filter(before.id()::equals).isPresent()))
                .findFirst();
    }

    /** Whether {@code member} is the member {@code picks} give its cluster, its first where they name none. */
    private static boolean isPicked(UpgradeTree tree, Map<UpgradeCluster, String> picks, UpgradeNode member) {
        return tree.clusterOf(member).map(cluster -> picks.getOrDefault(cluster, cluster.memberIds().getFirst()))
                .filter(member.id()::equals).isPresent();
    }

    /**
     * Every node up to {@code maxTier} but {@code without}, each cluster and the fork giving the member {@code picks}
     * names or its first.
     */
    private static Set<String> candidates(UpgradeTree tree, int maxTier, Map<UpgradeCluster, String> picks,
                                          String without) {
        Set<String> ids = new LinkedHashSet<>();
        for (UpgradeNode node : tree.nodes()) {
            boolean picked = tree.clusterOf(node)
                    .map(cluster -> picks.getOrDefault(cluster, cluster.memberIds().getFirst()).equals(node.id()))
                    .orElse(true);
            if (node.tier() <= maxTier && picked && !node.id().equals(without) && !STRATEGY_ONLY.contains(node.id())) {
                ids.add(node.id());
            }
        }
        return ids;
    }

    /** Buys what a tower of {@code type} can of {@code wanted}, in the order it is offered, gates waived. */
    private static Resolved resolve(TowerFactory.Type type, Set<String> wanted) {
        GameEngine engine = BenchLane.idleEngine();
        int before = engine.getGameWorld().economy().getCredits();
        Tower tower = Turn.place(engine, type, BenchLane.SUBJECT).orElseThrow();
        boolean bought = true;
        while (bought) {
            bought = false;
            for (UpgradeNode node : tower.offeredUpgrades()) {
                if (wanted.contains(node.id()) && tower.buyUpgrade(node)) {
                    bought = true;
                    break;
                }
            }
        }
        return new Resolved(tower.upgrades().owned().stream().map(UpgradeNode::id).toList(),
                before - engine.getGameWorld().economy().getCredits());
    }
}
