package td.ui.upgrade;

import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.BuyTileLook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Where every node of a tree sits on the Upgrades panel, in pixels, {@value #WIDTH} wide, from the tower's
 * hand-made {@link UpgradeTreePlan}: a band per tier, bottom up, each one or more rows of nodes with its numeral and its
 * singles' key in a strip at its left. The gap under a band holds that tier's gate line
 * while it is locked, high in the gap; below it, in the channel just above the next band down, a link runs. A link leaves the top of what a node needs,
 * runs in the channel above that row and climbs into the node's bottom; a cluster's frame stands in for its members where the rule names the cluster or
 * all of them share one need. A need more than a tier below is a badge on a top corner instead. Nodes that come after
 * different members of one cluster may share a slot, since only one of them can ever be bought: the slot shows the
 * node of the member picked, or hovered, and stands empty before either. The members of a cluster that follows another
 * may stand so, one slot each, unframed: a hidden follow-up shows only once its parent is picked. A tier's own node
 * the tree does not give leaves its place empty. Pure.
 *
 * @param bands  every tier's band, tier 0 first
 * @param spots  each node's place
 * @param frames a cluster's frame around its members
 * @param links  a need to what needs it, as a path
 * @param badges a need more than a tier below, on the corner of what needs it
 * @param shared every slot more than one node shares
 * @param height the whole design's height
 */
public record UpgradeTreeLayout(List<Band> bands, Map<UpgradeNode, Spot> spots, List<Frame> frames, List<Link> links,
                         List<Badge> badges, List<Shared> shared, float height) {

    public static final int WIDTH = 400;
    /** The height the panel asks for before it knows its tree: five one-row tiers fit it. */
    static final int HEIGHT = 320;
    static final float NODE = BuyTileLook.SIZE;
    /** From a cluster's member to the next. */
    static final float PITCH = 49f;
    static final float ROW = 56f;
    static final float BAND_X = 8f;
    static final float NUMERAL_WIDTH = 20f;
    static final float BODY_X = BAND_X + NUMERAL_WIDTH + 2f;
    static final float FRAME_PAD = 5f;
    static final float BADGE = 8f;

    /** The margin above, below and between the bands: room for a gate's line and a link's channel. */
    static final float GAP = 6f;
    private static final float TOP = GAP;
    /** From a band's bottom down to its gate's line. */
    private static final float GATE_DROP = 2f;
    /** From a row's top up to the channel its links run along. */
    private static final float CHANNEL_RISE = 1f;
    /** From a row's top to its nodes' centre: the channel a link runs in sits above the nodes. */
    private static final float NODE_DROP = 30f;
    /** A frame's name, over its top edge, that an outgoing link keeps clear of: roughly its width per letter. */
    private static final float LABEL_LETTER = 5.8f;
    private static final float LABEL_PAD = 13f;

    /** A tier's band: its rows. */
    record Band(int tier, float top, float bottom) {

        /** The line of this tier's gate, in the gap under the band. */
        float gateY() {
            return this.bottom + GATE_DROP;
        }
    }

    /** One node's centre, size, and the top of the row it stands in. */
    record Spot(float x, float y, float size, float rowTop) {

        boolean contains(float px, float py, float slack) {
            return Math.abs(px - this.x) <= this.size / 2 + slack && Math.abs(py - this.y) <= this.size / 2 + slack;
        }
    }

    /** A box by its edges. */
    record Box(float left, float top, float right, float bottom) {
    }

    /** A cluster's frame around its members, named at its top edge. */
    record Frame(UpgradeCluster cluster, Box box, float rowTop) {
    }

    /** One end of a link or a badge: a node, or a cluster's frame standing for all its members. */
    record End(List<UpgradeNode> nodes, Optional<UpgradeCluster> cluster, Box box, float rowTop) {

        End {
            nodes = List.copyOf(nodes);
        }

        float left() {
            return this.box.left();
        }

        float top() {
            return this.box.top();
        }

        float right() {
            return this.box.right();
        }

        float bottom() {
            return this.box.bottom();
        }

        float x() {
            return (this.box.left() + this.box.right()) / 2;
        }

        float y() {
            return (this.box.top() + this.box.bottom()) / 2;
        }

        int tier() {
            return this.nodes.getFirst().tier();
        }
    }

    record Point(float x, float y) {
    }

    /** {@code from} needed by {@code to}, drawn along {@code path}. */
    record Link(End from, End to, List<Point> path) {

        Link {
            path = List.copyOf(path);
        }
    }

    /** {@code from} needed by {@code to}, shown as a small circle centred at ({@code x}, {@code y}). */
    record Badge(End from, End to, float x, float y) {
    }

    /**
     * A slot that nodes behind different members of {@code cluster} share.
     *
     * @param bySide each member of the cluster to the node the slot shows for it
     */
    record Shared(Spot spot, UpgradeCluster cluster, Map<UpgradeNode, UpgradeNode> bySide) {

        Shared {
            bySide = Map.copyOf(bySide);
        }

        /** The member that decides the slot: the hovered one of the cluster, else the one owned. */
        Optional<UpgradeNode> pick(Predicate<UpgradeNode> owned, Optional<UpgradeNode> hovered) {
            return hovered.filter(this.bySide::containsKey)
                    .or(() -> this.bySide.keySet().stream().filter(owned).findFirst());
        }
    }

    /**
     * What the shared slots show now.
     *
     * @param hidden the nodes whose slot shows another member's node, or none
     * @param empty  the shared slots whose cluster has no member picked
     */
    record Showing(Set<UpgradeNode> hidden, List<Shared> empty) {

        Showing {
            hidden = Set.copyOf(hidden);
            empty = List.copyOf(empty);
        }

        static Showing all() {
            return new Showing(Set.of(), List.of());
        }

        boolean shows(UpgradeNode node) {
            return !this.hidden.contains(node);
        }

        /** Whether any of {@code end}'s nodes shows. */
        boolean shows(End end) {
            return end.nodes().stream().anyMatch(this::shows);
        }
    }

    public UpgradeTreeLayout {
        bands = List.copyOf(bands);
        // In the order they were laid, which is the order they are painted in: where two marks overlap, the same one
        // is on top every run.
        spots = Collections.unmodifiableMap(new LinkedHashMap<>(spots));
        frames = List.copyOf(frames);
        links = List.copyOf(links);
        badges = List.copyOf(badges);
        shared = List.copyOf(shared);
    }

    /**
     * {@code tree} laid out by {@code plan}. Throws when the plan names a node or cluster the tree lacks, places one
     * twice or in another tier, places a cluster's member apart but in no shared slot, leaves one out, or has another
     * number of tiers.
     */
    static UpgradeTreeLayout of(UpgradeTree tree, UpgradeTreePlan plan) {
        return new Builder(tree, plan).build();
    }

    Optional<Spot> spotOf(UpgradeNode node) {
        return Optional.ofNullable(this.spots.get(node));
    }

    /**
     * What each shared slot shows when {@code owned} says what the tower owns and {@code hovered} is under the
     * pointer: the node of the member hovered, else of the member owned, else nothing.
     */
    Showing showing(Predicate<UpgradeNode> owned, Optional<UpgradeNode> hovered) {
        Set<UpgradeNode> hidden = new HashSet<>();
        List<Shared> empty = new ArrayList<>();
        for (Shared slot : this.shared) {
            Optional<UpgradeNode> pick = slot.pick(owned, hovered);
            if (pick.isEmpty()) {
                empty.add(slot);
            }
            slot.bySide().forEach((side, node) -> {
                if (pick.filter(side::equals).isEmpty()) {
                    hidden.add(node);
                }
            });
        }
        return new Showing(hidden, empty);
    }

    /** The node {@code showing} shows at design point ({@code x}, {@code y}), within {@code slack} of its box. */
    Optional<UpgradeNode> nodeAt(float x, float y, float slack, Showing showing) {
        return this.spots.entrySet().stream().filter(entry -> showing.shows(entry.getKey()))
                .filter(entry -> entry.getValue().contains(x, y, slack)).map(Map.Entry::getKey).findFirst();
    }

    /** The empty shared slot at design point ({@code x}, {@code y}), within {@code slack} of its box. */
    Optional<Shared> emptySlotAt(float x, float y, float slack, Showing showing) {
        return showing.empty().stream().filter(slot -> slot.spot().contains(x, y, slack)).findFirst();
    }

    /** {@code nodes} by where they sit, left to right, the lower row first where two share a column. */
    List<UpgradeNode> leftToRight(List<UpgradeNode> nodes) {
        return nodes.stream().sorted(Comparator.comparingDouble((UpgradeNode node) -> this.spots.get(node).x())
                .thenComparing(node -> -this.spots.get(node).y())).toList();
    }

    Band bandOf(int tier) {
        return this.bands.get(tier);
    }

    private static final class Builder {

        private final UpgradeTree tree;
        private final UpgradeTreePlan plan;
        private final Map<UpgradeNode, Spot> spots = new LinkedHashMap<>();
        private final Map<UpgradeCluster, Frame> frames = new LinkedHashMap<>();
        private final List<Band> bands = new ArrayList<>();
        /** The cluster members the plan places one by one rather than as their cluster. */
        private final List<UpgradeNode> apart = new ArrayList<>();

        Builder(UpgradeTree tree, UpgradeTreePlan plan) {
            this.tree = tree;
            this.plan = plan;
        }

        UpgradeTreeLayout build() {
            int tiers = this.tree.tiers().size();
            if (this.plan.tiers().size() != tiers) {
                throw new IllegalArgumentException("The plan has " + this.plan.tiers().size() + " tiers, the tree "
                        + tiers);
            }
            float y = TOP;
            Band[] placed = new Band[tiers];
            for (int tier = tiers - 1; tier >= 0; tier--) {
                List<UpgradeTreePlan.Row> rows = this.plan.tiers().get(tier).rows();
                float bottom = y + rows.size() * ROW;
                placed[tier] = new Band(tier, y, bottom);
                for (int r = 0; r < rows.size(); r++) {
                    this.placeRow(tier, rows.get(r), y + (rows.size() - 1 - r) * ROW);
                }
                y = bottom + GAP;
            }
            this.bands.addAll(List.of(placed));
            for (UpgradeNode node : this.tree.nodes()) {
                if (!this.spots.containsKey(node)) {
                    throw new IllegalArgumentException("The plan leaves out " + node.id());
                }
            }
            List<Shared> shared = this.shared();
            for (UpgradeNode member : this.apart) {
                if (shared.stream().noneMatch(slot -> slot.bySide().containsValue(member))) {
                    throw new IllegalArgumentException(member.id() + " is placed apart from its cluster");
                }
            }
            List<Link> links = new ArrayList<>();
            List<Badge> badges = new ArrayList<>();
            for (Need need : this.needs()) {
                if (need.to().tier() - need.from().tier() >= 2) {
                    badges.add(badgeOn(need, badges.stream().filter(badge -> badge.to().equals(need.to())).count()));
                } else {
                    links.add(new Link(need.from(), need.to(), pathOf(need.from(), need.to())));
                }
            }
            return new UpgradeTreeLayout(this.bands, this.spots, List.copyOf(this.frames.values()), links, badges,
                    shared, y - GAP + TOP);
        }

        /**
         * Every slot more than one node is placed at. Throws unless the nodes there come after different members of
         * one cluster.
         */
        private List<Shared> shared() {
            Map<Spot, List<UpgradeNode>> bySpot = new LinkedHashMap<>();
            this.spots.forEach((node, spot) -> bySpot.computeIfAbsent(spot, _ -> new ArrayList<>()).add(node));
            List<Shared> shared = new ArrayList<>();
            bySpot.forEach((spot, nodes) -> {
                if (nodes.size() > 1) {
                    shared.add(this.sharedOf(spot, nodes));
                }
            });
            return shared;
        }

        private Shared sharedOf(Spot spot, List<UpgradeNode> nodes) {
            Map<UpgradeNode, UpgradeNode> bySide = new LinkedHashMap<>();
            Set<UpgradeCluster> clusters = new HashSet<>();
            for (UpgradeNode node : nodes) {
                Supplier<IllegalArgumentException> unshared = () -> new IllegalArgumentException(sharers(nodes)
                        + " share a slot but don't each come after a different member of one cluster");
                UpgradeNode side = this.tree.branchOf(node).orElseThrow(unshared);
                if (bySide.putIfAbsent(side, node) != null) {
                    throw unshared.get();
                }
                clusters.add(this.tree.clusterOf(side).orElseThrow());
            }
            if (clusters.size() != 1) {
                throw new IllegalArgumentException(sharers(nodes) + " share a slot but come after different clusters");
            }
            return new Shared(spot, clusters.iterator().next(), bySide);
        }

        private static String sharers(List<UpgradeNode> nodes) {
            return String.join(" and ", nodes.stream().map(UpgradeNode::id).toList());
        }

        /**
         * The {@code before}-th badge on a node's top-left corner, and on to its right; a frame's go on its top-right
         * corner and on to its left, clear of its name.
         */
        private static Badge badgeOn(Need need, long before) {
            float step = before * (2 * BADGE + 1f);
            End to = need.to();
            float x = to.cluster().isPresent() ? to.right() - 1f - step : to.left() + 1f + step;
            return new Badge(need.from(), to, x, to.top() + 1f);
        }

        private void placeRow(int tier, UpgradeTreePlan.Row row, float rowTop) {
            float centre = rowTop + NODE_DROP;
            for (UpgradeTreePlan.Slot slot : row.slots()) {
                float x = slot.x();
                if (!slot.cluster()) {
                    this.nodeOf(slot.key(), tier).ifPresent(node -> {
                        if (this.tree.clusterOf(node).isPresent()) {
                            this.apart.add(node);
                        }
                        this.put(node, x, centre, rowTop);
                    });
                    continue;
                }
                UpgradeCluster cluster = this.tree.clusters().stream().filter(c -> c.name().equals(slot.key()))
                        .findFirst().or(() -> this.tree.fork().filter(c -> c.name().equals(slot.key())))
                        .orElseThrow(() -> new IllegalArgumentException("No cluster " + slot.key()));
                List<String> members = cluster.memberIds();
                for (int i = 0; i < members.size(); i++) {
                    this.put(this.memberOf(members.get(i), tier), x + i * PITCH, centre, rowTop);
                }
                float half = NODE / 2 + FRAME_PAD;
                this.frames.put(cluster, new Frame(cluster, new Box(x - half, centre - half,
                        x + (members.size() - 1) * PITCH + half, centre + half), rowTop));
            }
        }

        /** The node {@code id} placed in {@code tier}; empty for the tier's own node where the tree gives none. */
        private Optional<UpgradeNode> nodeOf(String id, int tier) {
            return id.equals(UpgradeTree.tierNodeId(tier)) ? this.tree.tierNodeOf(tier)
                    : Optional.of(this.memberOf(id, tier));
        }

        /** The upgrade {@code id}, which the plan places in {@code tier}. */
        private UpgradeNode memberOf(String id, int tier) {
            UpgradeNode node = this.tree.node(id).orElseThrow(() -> new IllegalArgumentException("No node " + id));
            if (node.tier() != tier) {
                throw new IllegalArgumentException(id + " is placed in tier " + tier + " but sits in " + node.tier());
            }
            return node;
        }

        private void put(UpgradeNode node, float x, float y, float rowTop) {
            if (this.spots.putIfAbsent(node, new Spot(x, y, NODE, rowTop)) != null) {
                throw new IllegalArgumentException("The plan places " + node.id() + " twice");
            }
        }

        /** A need of one node or frame by another, in the order the tree declares the needing nodes. */
        private record Need(End from, End to) {
        }

        /**
         * Every need to draw: a node's each, from the frame of a cluster when the rule takes any of its members, and
         * into its own cluster's frame when every member shares it; a need two ends share is drawn once.
         */
        private List<Need> needs() {
            Set<Need> needs = new LinkedHashSet<>();
            for (UpgradeNode node : this.tree.nodes()) {
                Set<String> mentioned = node.requires().mentionedNodes();
                if (mentioned.isEmpty()) {
                    continue;
                }
                End to = this.tree.clusterOf(node).filter(this.frames::containsKey)
                        .filter(cluster -> this.allShare(cluster, mentioned))
                        .map(this::endOf).orElseGet(() -> this.endOf(node));
                boolean either = node.requires().requiredNodes().size() < mentioned.size();
                Optional<UpgradeCluster> named = either ? this.clusterOfAll(mentioned) : Optional.empty();
                named.ifPresentOrElse(cluster -> needs.add(new Need(this.endOf(cluster), to)), () -> mentioned.stream().map(id -> this.tree.node(id).orElseThrow()).filter(this.spots::containsKey)
                        .sorted(Comparator.comparingDouble(before -> this.spots.get(before).x()))
                        .forEach(before -> needs.add(new Need(this.endOf(before), to))));
            }
            return List.copyOf(needs);
        }

        private boolean allShare(UpgradeCluster cluster, Set<String> mentioned) {
            return cluster.memberIds().stream().allMatch(id -> this.tree.node(id).orElseThrow().requires()
                    .mentionedNodes().equals(mentioned));
        }

        /** The placed cluster whose members are exactly {@code ids}. */
        private Optional<UpgradeCluster> clusterOfAll(Set<String> ids) {
            return this.frames.keySet().stream().filter(cluster -> Set.copyOf(cluster.memberIds()).equals(ids))
                    .findFirst();
        }

        private End endOf(UpgradeNode node) {
            Spot spot = this.spots.get(node);
            float half = spot.size() / 2;
            return new End(List.of(node), Optional.empty(), new Box(spot.x() - half, spot.y() - half,
                    spot.x() + half, spot.y() + half), spot.rowTop());
        }

        private End endOf(UpgradeCluster cluster) {
            Frame frame = this.frames.get(cluster);
            return new End(cluster.memberIds().stream().map(id -> this.tree.node(id).orElseThrow()).toList(),
                    Optional.of(cluster), frame.box(), frame.rowTop());
        }

        /**
         * Side to side within a row; else up from the source's top into the channel above its row, across, and up
         * into the target's bottom. From a frame the path keeps clear of its name, heading for the target where the
         * frame allows.
         */
        private static List<Point> pathOf(End from, End to) {
            if (Math.abs(from.y() - to.y()) < 1f) {
                boolean rightward = from.x() < to.x();
                return List.of(new Point(rightward ? from.right() : from.left(), from.y()),
                        new Point(rightward ? to.left() : to.right(), to.y()));
            }
            float x = from.cluster().map(cluster -> {
                float clear = from.left() + cluster.name().length() * LABEL_LETTER + LABEL_PAD;
                return Math.clamp(to.x(), Math.min(clear, from.right() - 8f), from.right() - 8f);
            }).orElse(from.x());
            // The middle of a cluster of two falls between two pixels, where no node stands.
            if (Math.abs(x - to.x()) < 1f) {
                return List.of(new Point(x, from.top()), new Point(x, to.bottom()));
            }
            float channel = from.rowTop() - CHANNEL_RISE;
            return List.of(new Point(x, from.top()), new Point(x, channel), new Point(to.x(), channel),
                    new Point(to.x(), to.bottom()));
        }
    }
}
