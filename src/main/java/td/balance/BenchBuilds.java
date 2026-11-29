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
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The builds of a tower the bench measures, read off its upgrade tree, so a new tier, node, cluster or tower is
 * measured with no change here: the bare tower; every node alone on the nodes it needs ({@code line}) against those
 * nodes without it; every tier bought whole ({@code full}), one family for each side of a fork and one for each other
 * member of a cluster; the bare tower and every whole tier again at the XP of each higher tier ({@code raised}), as a
 * player has it who stops buying while the XP climbs; every node taken out of the whole tier it sits in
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
    static final Set<String> STRATEGY_ONLY = Set.of("mortar.flare");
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
        int lastTier = tree.tiers().size() - 1;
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
            List<Map<UpgradeCluster, String>> pickings = new ArrayList<>();
            pickings.add(Map.of());
            for (UpgradeCluster cluster : tree.clusters()) {
                cluster.memberIds().stream().skip(1).forEach(member -> pickings.add(Map.of(cluster, member)));
            }
            for (Map<UpgradeCluster, String> picking : pickings) {
                Map<UpgradeCluster, String> picks = new LinkedHashMap<>(picking);
                fork.ifPresent(sides -> picks.put(sides, family));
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

    /** The builds a tower enters a team with: bare, then each tier bought whole by its first family and members. */
    static List<Build> forTeams(TowerFactory.Type type) {
        List<Build> builds = of(type);
        Map<Integer, Build> wholes = new TreeMap<>();
        builds.stream().filter(build -> build.role().equals(FULL) && build.node().isEmpty())
                .forEach(build -> wholes.putIfAbsent(tierOf(build), build));
        List<Build> ends = new ArrayList<>(List.of(builds.getFirst()));
        ends.addAll(wholes.values());
        return ends;
    }

    /** Every build label of {@code builds} that weighs {@code node} in the role {@code role}. */
    static Stream<Build> weighing(List<Build> builds, String role, String node) {
        return builds.stream().filter(build -> build.role().equals(role) && build.node().equals(node));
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
