package td.ui.upgrade;

import td.tower.TowerFactory;
import td.tower.UpgradeOffers;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.paint.Hud;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;
import td.ui.upgrade.UpgradeNodeState.Look;
import td.ui.upgrade.UpgradeTreeLayout.Band;
import td.ui.upgrade.UpgradeTreeLayout.Frame;
import td.ui.upgrade.UpgradeTreeLayout.Link;
import td.ui.upgrade.UpgradeTreeLayout.Shared;
import td.ui.upgrade.UpgradeTreeLayout.Showing;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Map;

/**
 * Paints one tower's upgrade tree at the pixels of {@link UpgradeTreeLayout}, bottom layer first: each tier's band
 * and a locked tier's gate, the links, the cluster frames, the empty shared slots, every node, the frames' names and
 * the badges. A locked tier's layers are faded.
 */
final class UpgradeTreePainter {

    private static final float LOCKED_ALPHA = 0.55f;

    private final UpgradeTreeLayout layout;
    private final UpgradeTree tree;
    private final TierBandPainter bands;
    private final TreeNodePainter nodes;

    /** {@code offers} says what each tier's free node gives, which its glyph shows. */
    UpgradeTreePainter(UpgradeTreeLayout layout, UpgradeTree tree, TowerLook look, TowerFactory.Type type,
                       UpgradeOffers offers) {
        Color tower = TowerLooks.color(look);
        this.layout = layout;
        this.tree = tree;
        this.bands = new TierBandPainter(tower);
        this.nodes = new TreeNodePainter(tree, type, tower, offers);
    }

    /**
     * Paints the whole tree: the tiers up to {@code openTier} are open, {@code floors} says each tier's strip and gate
     * by tier, {@code showing} what the shared slots show.
     */
    void paint(Graphics2D g, Map<UpgradeNode, UpgradeNodeState> states, UpgradeHighlight highlight, Showing showing,
               int openTier, List<TierFloor> floors) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        List<Link> links = this.layout.links().stream()
                .filter(link -> showing.shows(link.from()) && showing.shows(link.to())).toList();
        for (Band band : this.layout.bands()) {
            TierFloor floor = floors.get(band.tier());
            faded(g, band.tier() > openTier, () -> this.bands.paintBand(g, band, band.tier() <= openTier, floor));
            switch (floor) {
                case TierFloor.Gate gate -> TierBandPainter.paintGate(g, band, gate);
                case TierFloor.Singles _, TierFloor.Bought _, TierFloor.Empty _ -> {
                }
            }
        }
        links.forEach(link -> TreeLinkPainter.paintLink(g, link, states, highlight));
        List<Frame> frames = this.layout.frames().stream().filter(frame -> frame.cluster().memberIds().stream()
                .anyMatch(id -> showing.shows(this.tree.node(id).orElseThrow()))).toList();
        for (Frame frame : frames) {
            faded(g, this.tierOf(frame) > openTier, () -> TreeLinkPainter.paintFrame(g, frame, this.taken(frame, states)));
        }
        for (Shared slot : showing.empty()) {
            int tier = slot.bySide().values().iterator().next().tier();
            boolean hovered = highlight.slot().filter(slot::equals).isPresent();
            faded(g, tier > openTier, () -> TreeNodePainter.paintEmptySlot(g, slot.spot(), hovered));
        }
        this.layout.spots().forEach((node, spot) -> {
            if (showing.shows(node)) {
                this.nodes.paintNode(g, node, spot, states.get(node), highlight);
            }
        });
        for (Frame frame : frames) {
            faded(g, this.tierOf(frame) > openTier, () -> TreeLinkPainter.paintFrameName(g, frame));
        }
        this.layout.badges().stream().filter(badge -> showing.shows(badge.from()) && showing.shows(badge.to()))
                .forEach(badge -> this.nodes.paintBadge(g, badge, states, highlight));
    }

    /** The tower's XP on the panel's title line, ending at {@code right}, over the border it interrupts. */
    static void paintTitleXp(Graphics2D g, String xp, int right) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(Hud.CAPTION_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int width = metrics.stringWidth(xp);
        int x = right - width;
        g.setColor(Hud.BACKGROUND);
        g.fillRect(x - 4, 0, width + 8, metrics.getHeight());
        g.setColor(Hud.TEXT_DIM);
        g.drawString(xp, x, metrics.getAscent());
    }

    private int tierOf(Frame frame) {
        return this.tree.node(frame.cluster().memberIds().getFirst()).orElseThrow().tier();
    }

    /** Whether one of the cluster's members is owned. */
    private boolean taken(Frame frame, Map<UpgradeNode, UpgradeNodeState> states) {
        return frame.cluster().memberIds().stream().map(id -> this.tree.node(id).orElseThrow())
                .anyMatch(member -> states.get(member).look() == Look.OWNED);
    }

    /** {@code paint} at the locked tiers' alpha when {@code locked}. */
    private static void faded(Graphics2D g, boolean locked, Runnable paint) {
        if (!locked) {
            paint.run();
            return;
        }
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, LOCKED_ALPHA));
        try {
            paint.run();
        } finally {
            g.setComposite(was);
        }
    }
}
