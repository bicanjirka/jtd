package td.tower.upgrade;

import td.stat.StatModifiers;
import td.tower.TowerStat;
import td.tower.UpgradeHolder;
import td.tower.proc.HitBonus;
import td.tower.proc.Proc;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * One tower type's upgrades as a stack of tiers that climbs from the bottom, its clusters and its fork.
 * {@link #offered(UpgradeHolder, GameWorld)} is the query every caller shares.
 * <p>
 * A node needs its tier open and the nodes it comes after owned. A cluster's members exclude each other; what comes
 * after a member hides while another member is the active one. A tier that has a bonus, a perk or mechanics has a
 * node of its own ({@link #tierNodeOf(int)}) that carries them, tier 0 as any other. It is granted: the tower holds it
 * once its XP opens the tier, tier 0's from the start, and it is never bought, sold or saved.
 */
public final class UpgradeTree {

    private static final String TIER_PREFIX = "tier.";
    private static final UpgradeTree NONE = new UpgradeTree(List.of(UpgradeTier.open()), List.of(), List.of(),
            Optional.empty());

    private final List<UpgradeTier> tiers;
    private final List<UpgradeNode> nodes;
    private final List<UpgradeCluster> clusters;
    private final Optional<UpgradeCluster> fork;
    private final List<Optional<UpgradeNode>> tierNodes;
    private final int lastGivingTier;
    private final Map<String, UpgradeNode> byId;
    private final Map<String, UpgradeCluster> clusterByMember;
    private final Map<String, String> branchMember;
    private final Map<String, Set<String>> mentionedBefore;

    /**
     * Rejects a tier 0 that is not open from the start, duplicate node ids, a node outside the tiers or before a node it comes after, a cluster member missing
     * or in two clusters, a cluster whose members differ in tier or price, and a node that comes
     * after itself through other nodes, on which every walk back along prerequisites would never end.
     */
    private UpgradeTree(List<UpgradeTier> tiers, List<UpgradeNode> nodes, List<UpgradeCluster> clusters,
                        Optional<UpgradeCluster> fork) {
        if (tiers.isEmpty() || tiers.getFirst().xp() != 0) {
            throw new IllegalArgumentException("Tier 0 is open from the start: " + tiers);
        }
        this.tiers = List.copyOf(tiers);
        this.nodes = List.copyOf(nodes);
        this.clusters = List.copyOf(clusters);
        this.fork = fork;
        List<Optional<UpgradeNode>> own = new ArrayList<>();
        for (int tier = 0; tier < tiers.size(); tier++) {
            UpgradeTier gate = tiers.get(tier);
            own.add(gate.gives() ? Optional.of(tierNode(tier, gate)) : Optional.empty());
        }
        this.tierNodes = List.copyOf(own);
        Map<String, UpgradeNode> ids = new LinkedHashMap<>();
        for (UpgradeNode node : this.nodes) {
            if (ids.containsKey(node.id())) {
                throw new IllegalArgumentException("Duplicate upgrade node id: " + node.id());
            }
            ids.put(node.id(), node);
            if (node.tier() >= tiers.size()) {
                throw new IllegalArgumentException("Upgrade node " + node.id() + " sits above the top tier");
            }
        }
        for (Optional<UpgradeNode> tierNode : this.tierNodes) {
            tierNode.filter(node -> ids.containsKey(node.id())).ifPresent(node -> {
                throw new IllegalArgumentException("Upgrade node id taken by a tier's own node: " + node.id());
            });
        }
        this.byId = Map.copyOf(ids);
        int topNode = this.nodes.stream().mapToInt(UpgradeNode::tier).max().orElse(0);
        this.lastGivingTier = IntStream.range(0, tiers.size()).filter(t -> this.tierNodes.get(t).isPresent())
                .reduce(topNode, Math::max);
        this.clusterByMember = this.clustersByMember();
        Set<String> acyclic = new HashSet<>();
        for (UpgradeNode node : this.nodes) {
            this.rejectCycleFrom(node, new LinkedHashSet<>(), acyclic);
            for (String before : node.requires().mentionedNodes()) {
                this.node(before).filter(required -> required.tier() > node.tier()).ifPresent(_ -> {
                    throw new IllegalArgumentException("Upgrade node " + node.id() + " comes after " + before
                            + ", a tier above it");
                });
            }
        }
        this.mentionedBefore = this.mentionedClosures();
        this.branchMember = this.branchMembers();
    }

    /** The id of {@code tier}'s own node, under which a tower's mechanic catalogue lists what the tier brings. */
    public static String tierNodeId(int tier) {
        return TIER_PREFIX + tier;
    }

    /** {@code gate}'s own node at {@code tier}, carrying its bonus, its perks and its hit bonuses. */
    private static UpgradeNode tierNode(int tier, UpgradeTier gate) {
        UpgradeNode node = UpgradeNode.of(tierNodeId(tier), UpgradeTier.nameOf(tier), 0).inTier(tier)
                .withModifiers(gate.bonus());
        for (Proc perk : gate.perks()) {
            node = node.withProc(perk);
        }
        for (HitBonus bonus : gate.hitBonuses()) {
            node = node.withHitBonus(bonus);
        }
        return node;
    }

    public static UpgradeTree none() {
        return NONE;
    }

    /** {@code nodes} on the standard tiers, with no cluster and no fork. */
    public static UpgradeTree of(UpgradeNode... nodes) {
        return of(List.of(nodes));
    }

    public static UpgradeTree of(List<UpgradeNode> nodes) {
        return new UpgradeTree(UpgradeTier.standard(), nodes, List.of(), Optional.empty());
    }

    /** {@code nodes} in declaration order on {@code tiers}, with {@code clusters} and no fork. */
    public static UpgradeTree of(List<UpgradeTier> tiers, List<UpgradeNode> nodes, List<UpgradeCluster> clusters) {
        return new UpgradeTree(tiers, nodes, clusters, Optional.empty());
    }

    /** {@link #of(List, List, List)} with {@code sides} as its fork ({@link #withFork(UpgradeCluster)}). */
    public static UpgradeTree forked(List<UpgradeTier> tiers, List<UpgradeNode> nodes, UpgradeCluster sides,
                                     List<UpgradeCluster> clusters) {
        return new UpgradeTree(tiers, nodes, clusters, Optional.of(sides));
    }

    public UpgradeTree withCluster(UpgradeCluster cluster) {
        List<UpgradeCluster> next = new ArrayList<>(this.clusters);
        next.add(cluster);
        return new UpgradeTree(this.tiers, this.nodes, next, this.fork);
    }

    /**
     * This tree with {@code sides} as its fork: a cluster like any other, bought and switched as one, whose pick is the
     * tower's identity. The balance tools take each side as a build family, and a line after a side shows its art.
     */
    public UpgradeTree withFork(UpgradeCluster sides) {
        return new UpgradeTree(this.tiers, this.nodes, this.clusters, Optional.of(sides));
    }

    public UpgradeTree withTiers(List<UpgradeTier> next) {
        return new UpgradeTree(next, this.nodes, this.clusters, this.fork);
    }

    /** Every upgrade in declaration order, the fork's sides included, the tiers' own nodes not. */
    public List<UpgradeNode> nodes() {
        return this.nodes;
    }

    public List<UpgradeTier> tiers() {
        return this.tiers;
    }

    public List<UpgradeCluster> clusters() {
        return this.clusters;
    }

    public Optional<UpgradeCluster> fork() {
        return this.fork;
    }

    /**
     * {@code tier}'s own node, which carries what the tier gives, granted with its XP. Empty for a tier that gives
     * nothing and outside the tiers.
     */
    public Optional<UpgradeNode> tierNodeOf(int tier) {
        return tier < 0 || tier >= this.tierNodes.size() ? Optional.empty() : this.tierNodes.get(tier);
    }

    /**
     * The highest tier that gives the tower something of its own or holds a node to buy; 0 when none above tier 0 does.
     * A tier above it opens with the tower's XP and changes nothing it holds or may buy.
     */
    public int lastGivingTier() {
        return this.lastGivingTier;
    }

    /** Whether {@code node} is a tier's own node, which the tower holds by its XP and never buys. */
    public boolean isGranted(UpgradeNode node) {
        return this.tierNodeOf(node.tier()).filter(node::equals).isPresent();
    }

    /** Whether a tower with {@code xp} that owns {@code owned} holds {@code node}: owns it, or earned its tier. */
    public boolean isHeld(UpgradeNode node, int xp, UpgradeState owned) {
        return this.isGranted(node) ? this.tiersEarned(xp) >= node.tier() : owned.owns(node.id());
    }

    /** The upgrade with {@code id}; empty for an id outside this tree and for a tier's own node. */
    public Optional<UpgradeNode> node(String id) {
        return Optional.ofNullable(this.byId.get(id));
    }

    /** The cluster or fork {@code node} is a member of. */
    public Optional<UpgradeCluster> clusterOf(UpgradeNode node) {
        return Optional.ofNullable(this.clusterByMember.get(node.id()));
    }

    public boolean isForkSide(UpgradeNode node) {
        return this.fork.filter(sides -> sides.contains(node.id())).isPresent();
    }

    /** The member of an earlier cluster whose branch {@code node} belongs to: what it hides behind. */
    public Optional<UpgradeNode> branchOf(UpgradeNode node) {
        return this.branchMemberOf(node).flatMap(this::node);
    }

    /** Whether {@code node} comes after a cluster member {@code owned} has not picked, so the panel leaves it out. */
    public boolean isHidden(UpgradeNode node, UpgradeState owned) {
        return this.branchMemberOf(node).filter(member -> !owned.owns(member)).isPresent();
    }

    private Optional<String> branchMemberOf(UpgradeNode node) {
        return Optional.ofNullable(this.branchMember.get(node.id()));
    }

    /** Whether another member of {@code node}'s cluster is the active one in {@code owned}. */
    private boolean isClusterTaken(UpgradeNode node, UpgradeState owned) {
        return this.clusterOf(node).filter(cluster -> cluster.isTaken(owned)).isPresent();
    }

    /** Whether switching picks and downgrading are allowed now: only between waves, and until the level is over. */
    public static boolean changesAllowed(GameWorld context) {
        return !context.waves().clock().out() && !context.economy().isClosed();
    }

    /** Whether {@code tower} has the XP of every tier up to {@code tier}, or playtesting waives it. */
    public boolean xpMet(int tier, UpgradeHolder tower, GameWorld context) {
        if (context.playtestRules().upgradeGatesIgnored()) {
            return true;
        }
        int xp = tower.experience().xp();
        for (int t = 1; t <= tier && t < this.tiers.size(); t++) {
            if (xp < this.tiers.get(t).xp()) {
                return false;
            }
        }
        return tier < this.tiers.size();
    }

    /** Whether {@code tier} and every tier below it are open for {@code tower}. */
    public boolean isOpen(int tier, UpgradeHolder tower, GameWorld context) {
        // Allocation-free: offered() runs for every tower on every frame build.
        return tier >= 0 && this.xpMet(tier, tower, context);
    }

    /** The highest tier open for {@code tower}: 0 at least. */
    public int highestOpenTier(UpgradeHolder tower, GameWorld context) {
        int tier = 0;
        while (tier + 1 < this.tiers.size() && this.isOpen(tier + 1, tower, context)) {
            tier++;
        }
        return tier;
    }

    /**
     * How many tiers above tier 0 a tower with {@code xp} has opened, counting up from tier I while each has its XP.
     * Only earned XP counts, never playtesting's waiver: a tier's bonus is what the tower earns.
     */
    public int tiersEarned(int xp) {
        int earned = 0;
        while (earned + 1 < this.tiers.size() && xp >= this.tiers.get(earned + 1).xp()) {
            earned++;
        }
        return earned;
    }

    /** {@link #tiersEarned(int)} up to {@link #lastGivingTier()}: what a tower holds by its tiers moves only with it. */
    public int tiersHeld(int xp) {
        return Math.min(this.tiersEarned(xp), this.lastGivingTier);
    }

    /**
     * Every node whose stats a tower with {@code xp} that owns {@code owned} holds: the own node of each tier it has
     * earned, then its other owned nodes in purchase order. Only earned XP counts, so playtesting's waiver never grants
     * a tier's bonus.
     */
    public List<UpgradeNode> heldNodes(int xp, UpgradeState owned) {
        List<UpgradeNode> held = new ArrayList<>(this.earnedTierNodes(xp));
        held.addAll(owned.owned());
        return held;
    }

    /** The own node of every tier a tower with {@code xp} has earned, tier 0's first: it holds that one from 0 XP. */
    public List<UpgradeNode> earnedTierNodes(int xp) {
        List<UpgradeNode> earned = new ArrayList<>();
        int top = this.tiersEarned(xp);
        for (int tier = 0; tier <= top; tier++) {
            this.tierNodes.get(tier).ifPresent(earned::add);
        }
        return earned;
    }

    /**
     * Every hit bonus of {@link #heldNodes}, in their order: the earned tiers' own nodes' first, then the owned nodes'.
     * Every reader of a tower's hit bonuses takes them here, so a tier's reach the shot as a bought node's do.
     */
    public List<HitBonus> heldHitBonuses(int xp, UpgradeState owned) {
        List<HitBonus> held = new ArrayList<>();
        for (UpgradeNode node : this.heldNodes(xp, owned)) {
            held.addAll(node.effects().hitBonuses());
        }
        return held;
    }

    /** What {@link #heldNodes} add to the tower's own stats. */
    public StatModifiers<TowerStat> heldModifiers(int xp, UpgradeState owned) {
        return this.heldNodes(xp, owned).stream().map(node -> node.effects().modifiers())
                .reduce(StatModifiers.none(), StatModifiers::plus);
    }

    /**
     * What {@code tower} may buy now, money aside: every node whose tier is open, whose prerequisites are owned and
     * whose cluster is free, by tier and then declaration order.
     */
    public List<UpgradeNode> offered(UpgradeHolder tower, GameWorld context) {
        List<UpgradeNode> offered = new ArrayList<>();
        for (int tier = 0; tier < this.tiers.size(); tier++) {
            for (int i = 0; i < this.nodes.size(); i++) {
                UpgradeNode node = this.nodes.get(i);
                if (node.tier() == tier && this.isOffered(node, tower, context)) {
                    offered.add(node);
                }
            }
        }
        return offered;
    }

    /** Whether {@code node} is one of {@link #offered}: the check a purchase makes. */
    public boolean offers(UpgradeNode node, UpgradeHolder tower, GameWorld context) {
        return this.byId.get(node.id()) == node && this.isOffered(node, tower, context);
    }

    private boolean isOffered(UpgradeNode node, UpgradeHolder tower, GameWorld context) {
        UpgradeState owned = tower.upgrades();
        if (owned.owns(node.id())) {
            return false;
        }
        return this.isOpen(node.tier(), tower, context) && !this.isClusterTaken(node, owned)
                && !this.isHidden(node, owned) && node.requires().isSatisfied(tower, context);
    }

    /**
     * {@code target} preceded by every node a tower must own first, in the order to buy them: the line before it,
     * taking the cheaper side of an either-or.
     */
    public List<UpgradeNode> pathTo(UpgradeNode target) {
        Set<UpgradeNode> line = new LinkedHashSet<>();
        this.collectPath(target, line);
        return List.copyOf(line);
    }

    /**
     * What buying {@code target} for {@code tower} takes now: every unowned node it needs first, judged in buy order as
     * if the earlier ones were owned. It never makes a cluster's
     * pick off the target's own line.
     */
    public UpgradePath planPath(UpgradeNode target, UpgradeHolder tower, GameWorld context) {
        return PathPlanner.plan(this, target, tower, context);
    }

    /**
     * What downgrading {@code node} takes from {@code tower}: replays the owned nodes in purchase order without it,
     * dropping each whose prerequisites, cluster or tier now fail.
     */
    public UpgradeRemoval removalFor(UpgradeNode node, UpgradeHolder tower, GameWorld context) {
        UpgradeState owned = tower.upgrades();
        if (!owned.owns(node.id())) {
            return new UpgradeRemoval(node, List.of(), owned);
        }
        UpgradeState kept = UpgradeState.none();
        List<UpgradeNode> removed = new ArrayList<>();
        for (UpgradeNode next : owned.owned()) {
            if (!next.id().equals(node.id()) && this.holds(next, tower, kept, context)) {
                kept = kept.with(next);
            } else {
                removed.add(next);
            }
        }
        return new UpgradeRemoval(node, removed, kept);
    }

    /**
     * What switching {@code to}'s cluster or fork to it takes: the member {@code tower} owns now gives its place to
     * {@code to}, each owned follow-up that no longer holds gives its place to its counterpart, and every other owned
     * node that no longer holds is sold. Empty unless another member is owned, and when {@code to} would not hold
     * where that member stands.
     */
    public Optional<UpgradeSwitch> switchFor(UpgradeNode to, UpgradeHolder tower, GameWorld context) {
        UpgradeState owned = tower.upgrades();
        if (owned.owns(to.id()) || this.byId.get(to.id()) != to) {
            return Optional.empty();
        }
        return this.clusterOf(to)
                .flatMap(cluster -> owned.owned().stream().filter(node -> cluster.contains(node.id())).findFirst())
                .flatMap(from -> SwitchPlanner.plan(this, from, to, tower, context));
    }

    /** Whether {@code node}, owned, still holds on top of {@code kept}; XP never drops, so it is not asked. */
    boolean holds(UpgradeNode node, UpgradeHolder tower, UpgradeState kept, GameWorld context) {
        return node.requires().isSatisfied(tower, kept, context) && !this.isClusterTaken(node, kept);
    }

    /** {@code tier}'s singles: its nodes in no cluster, in declaration order. */
    public List<UpgradeNode> singlesIn(int tier) {
        return this.nodes.stream().filter(node -> node.tier() == tier && !this.clusterByMember.containsKey(node.id()))
                .toList();
    }

    /**
     * Whether no purchase can bring {@code node} to {@code owned} any more: it is unowned and another member of its
     * cluster is the active one, or a node it needs is locked out.
     */
    public boolean isLockedOut(UpgradeNode node, UpgradeState owned) {
        if (owned.owns(node.id())) {
            return false;
        }
        return this.isClusterTaken(node, owned) || node.requires().lockedOut(id -> this.node(id).map(needed -> this.isLockedOut(needed, owned)).orElse(true));
    }

    /** The nodes {@code after} locks out that {@code before} did not, in declaration order. */
    public List<UpgradeNode> newlyLockedOut(UpgradeState before, UpgradeState after) {
        return this.nodes.stream()
                .filter(node -> this.isLockedOut(node, after) && !this.isLockedOut(node, before))
                .toList();
    }

    /** {@code owned}'s upgrades grouped by line, in the order each line's first node was bought. */
    public List<UpgradeLine> lines(UpgradeState owned) {
        Map<UpgradeNode, List<UpgradeNode>> lines = new LinkedHashMap<>();
        for (UpgradeNode node : owned.owned()) {
            lines.computeIfAbsent(this.firstOf(node), _ -> new ArrayList<>()).add(node);
        }
        return lines.entrySet().stream().map(line -> {
            UpgradeNode tip = line.getValue().stream()
                    .max((a, b) -> Integer.compare(this.levelOf(a), this.levelOf(b))).orElseThrow();
            return new UpgradeLine(line.getKey(), line.getValue(), this.levelOf(tip), this.artNodeOf(tip));
        }).toList();
    }

    /**
     * The node whose art {@code node} shows: a cluster member's, a node that asks for one, or a line's first node its own, a later step its line's
     * first, and a line that starts after a fork's side that side's.
     */
    public UpgradeNode artNodeOf(UpgradeNode node) {
        if (node.ownArt() || this.clusterByMember.containsKey(node.id())) {
            return node;
        }
        UpgradeNode first = this.firstOf(node);
        return this.nodes.stream().filter(this::isForkSide)
                .filter(side -> first.requires().requiredNodes().contains(side.id())).findFirst().orElse(first);
    }

    /** The node that starts {@code node}'s line: back along the node it comes after, while there is one. */
    public UpgradeNode firstOf(UpgradeNode node) {
        return this.previousInLine(node).map(this::firstOf).orElse(node);
    }

    /** How far along its line {@code node} is: 1 for a line's first node. */
    public int levelOf(UpgradeNode node) {
        return this.previousInLine(node).map(before -> this.levelOf(before) + 1).orElse(1);
    }

    /**
     * The highest-tier node {@code node} comes after, the fork's sides aside: their column says it already. A node
     * that comes after one of several is after none of them in particular, so it is no line's step.
     */
    public Optional<UpgradeNode> previousInLine(UpgradeNode node) {
        if (!node.requires().mentionedNodes().equals(node.requires().requiredNodes())) {
            return Optional.empty();
        }
        return this.nodes.stream()
                .filter(candidate -> node.requires().requiredNodes().contains(candidate.id()) && !this.isForkSide(candidate))
                .reduce((previous, candidate) -> candidate.tier() >= previous.tier() ? candidate : previous);
    }

    /** Every owned cluster member, in purchase order, with the members of its cluster it is not. */
    public List<UpgradeDecision> decisions(UpgradeState owned) {
        List<UpgradeDecision> decisions = new ArrayList<>();
        for (UpgradeNode node : owned.owned()) {
            this.clusterOf(node).ifPresent(cluster -> decisions.add(new UpgradeDecision(node, cluster.memberIds()
                    .stream().filter(id -> !id.equals(node.id())).map(this.byId::get).toList())));
        }
        return decisions;
    }

    private List<UpgradeCluster> allClusters() {
        List<UpgradeCluster> all = new ArrayList<>();
        this.fork.ifPresent(all::add);
        all.addAll(this.clusters);
        return all;
    }

    private Map<String, UpgradeCluster> clustersByMember() {
        Map<String, UpgradeCluster> byMember = new HashMap<>();
        for (UpgradeCluster cluster : this.allClusters()) {
            UpgradeNode first = this.memberOf(cluster.memberIds().getFirst());
            for (String id : cluster.memberIds()) {
                UpgradeNode member = this.memberOf(id);
                if (byMember.containsKey(id)) {
                    throw new IllegalArgumentException("Cluster member missing or in two clusters: " + id);
                }
                byMember.put(id, cluster);
                if (member.tier() != first.tier() || member.price() != first.price()) {
                    throw new IllegalArgumentException("A cluster's members share a tier and a price: " + cluster);
                }
            }
        }
        return Map.copyOf(byMember);
    }

    private UpgradeNode memberOf(String id) {
        return this.node(id).orElseThrow(
                () -> new IllegalArgumentException("Cluster member missing or in two clusters: " + id));
    }

    private void rejectCycleFrom(UpgradeNode node, Set<String> walking, Set<String> acyclic) {
        if (acyclic.contains(node.id())) {
            return;
        }
        if (!walking.add(node.id())) {
            throw new IllegalArgumentException("Upgrade nodes require each other: " + String.join(" -> ", walking)
                    + " -> " + node.id());
        }
        node.requires().mentionedNodes().stream().flatMap(id -> this.node(id).stream())
                .forEach(required -> this.rejectCycleFrom(required, walking, acyclic));
        walking.remove(node.id());
        acyclic.add(node.id());
    }

    private void collectPath(UpgradeNode node, Set<UpgradeNode> path) {
        for (String id : node.requires().requiredNodes().stream().sorted().toList()) {
            this.node(id).ifPresent(required -> this.collectPath(required, path));
        }
        path.add(node);
    }

    /** Each node's every node it may come after, on both sides of an either-or, walked back to the start. */
    private Map<String, Set<String>> mentionedClosures() {
        Map<String, Set<String>> closures = new HashMap<>();
        for (UpgradeNode node : this.nodes) {
            Set<String> closure = new HashSet<>();
            List<String> walk = new ArrayList<>(node.requires().mentionedNodes());
            while (!walk.isEmpty()) {
                String id = walk.removeLast();
                if (closure.add(id)) {
                    this.node(id).ifPresent(before -> walk.addAll(before.requires().mentionedNodes()));
                }
            }
            closures.put(node.id(), Set.copyOf(closure));
        }
        return Map.copyOf(closures);
    }

    /** For each node behind exactly one member of a cluster, the member of the lowest such cluster (the fork first). */
    private Map<String, String> branchMembers() {
        List<UpgradeCluster> byTier = this.allClusters().stream()
                .sorted((a, b) -> Integer.compare(this.tierOf(a), this.tierOf(b))).toList();
        Map<String, String> members = new HashMap<>();
        for (UpgradeNode node : this.nodes) {
            byTier.stream().flatMap(cluster -> this.memberBehind(node, cluster).stream()).findFirst()
                    .ifPresent(member -> members.put(node.id(), member));
        }
        return Map.copyOf(members);
    }

    /**
     * The one member of {@code cluster} {@code node} comes after; empty for a member, or for none or several: a node
     * that either of two members leads to comes after neither.
     */
    public Optional<String> memberBehind(UpgradeNode node, UpgradeCluster cluster) {
        if (cluster.contains(node.id())) {
            return Optional.empty();
        }
        Set<String> before = this.mentionedBefore.get(node.id());
        List<String> behind = cluster.memberIds().stream().filter(before::contains).toList();
        return behind.size() == 1 ? Optional.of(behind.getFirst()) : Optional.empty();
    }

    private int tierOf(UpgradeCluster cluster) {
        return this.byId.get(cluster.memberIds().getFirst()).tier();
    }
}
