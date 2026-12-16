package td.ui.upgrade;

import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.BuyTileLook;
import td.ui.paint.EffectLooks;
import td.ui.paint.Hud;
import td.ui.paint.Symbols;
import td.ui.paint.TermIconPainter;
import td.ui.render.EffectLook;
import td.ui.render.IconFace;
import td.ui.sheet.TermLooks;
import td.ui.upgrade.UpgradeHighlight.Mark;
import td.ui.upgrade.UpgradeNodeState.Look;
import td.ui.upgrade.UpgradeTreeLayout.Badge;
import td.ui.upgrade.UpgradeTreeLayout.Spot;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;

/**
 * Paints a node in the look of its state, with its price tag: a circle for one that changes a number, a square for
 * one that adds an ability. Also a shared slot still empty, and the badge of a node another one needs. Glyphs take
 * the tower's colour; prices stay neutral.
 */
final class TreeNodePainter {

    private static final Color NODE_FILL = new Color(22, 22, 24);
    private static final Color TAG_FILL = new Color(16, 16, 18);
    private static final Color LOCKED_BORDER = new Color(58, 58, 61);
    private static final Color LOCKED_INK = new Color(78, 78, 82);
    private static final Color NEED_BORDER = new Color(88, 88, 92);
    private static final Color NEED_INK = new Color(119, 119, 123);
    private static final Color BUY_BORDER = new Color(163, 163, 167);
    private static final Color SHORT_BORDER = new Color(122, 122, 126);
    private static final Color OTHER_BORDER = new Color(74, 74, 77);
    private static final Color OTHER_INK = new Color(102, 102, 106);
    private static final Color HATCH = new Color(35, 35, 37);
    private static final Color HATCH_FILL = new Color(22, 22, 23);
    private static final float HOVER_BORDER = 0.35f;
    private static final Font LINE_NUMERAL_FONT = Hud.font(Font.BOLD, Hud.MICRO);
    private static final float REFUND_COIN = 13f;

    private final UpgradeTree tree;
    private final TowerFactory.Type type;
    private final Color tower;

    TreeNodePainter(UpgradeTree tree, TowerFactory.Type type, Color tower) {
        this.tree = tree;
        this.type = type;
        this.tower = tower;
    }

    void paintNode(Graphics2D g, UpgradeNode node, Spot spot, UpgradeNodeState state, UpgradeHighlight highlight) {
        Look look = state.look();
        boolean hovered = highlight.hovered().filter(node::equals).isPresent();
        boolean round = !state.ability();
        Shape box = shapeOf(spot, 0f, round);
        Color fill = look == Look.OWNED ? Hud.mix(NODE_FILL, this.tower, Hud.SELECTED_TINT) : NODE_FILL;
        g.setColor(fill);
        g.fill(box);
        if (look == Look.SWITCHABLE) {
            paintHatch(g, box, spot);
        }
        float inset = round ? 8.5f : 6f;
        float size = spot.size() - 2 * inset;
        Color ink = this.inkOf(look);
        boolean tierNode = this.tree.tierNodeOf(node.tier()).filter(node::equals).isPresent();
        if (tierNode) {
            g.setColor(ink);
            UpgradeTreeInk.centred(g, UpgradeTier.numeralOf(node.tier()), UpgradeTreeInk.NUMERAL_FONT, spot.x(),
                    spot.y() + 5.5f);
        } else {
            this.paintGlyph(g, node, spot.x() - size / 2, spot.y() - size / 2, size, ink,
                    look == Look.SWITCHABLE ? HATCH_FILL : fill);
        }
        IconFace face = TermLooks.faceOfLine(this.type, this.tree.artNodeOf(node), this.tree.levelOf(node));
        if (!tierNode && !face.numeral().isEmpty()) {
            g.setColor(ink);
            g.setFont(LINE_NUMERAL_FONT);
            float right = spot.x() + spot.size() / 2 - (round ? 8f : 4f);
            g.drawString(face.numeral(), right - g.getFontMetrics().stringWidth(face.numeral()),
                    spot.y() - spot.size() / 2 + 10.5f);
        }
        Color border = this.borderOf(look);
        g.setColor(hovered ? Hud.mix(border, UpgradeTreeInk.WHITE, HOVER_BORDER) : border);
        float width = look == Look.OWNED ? BuyTileLook.BORDER_TAKEN : BuyTileLook.BORDER;
        g.setStroke(new BasicStroke(width));
        g.draw(shapeOf(spot, -width / 2, round));
        if (highlight.is(node, Mark.PATH) || highlight.is(node, Mark.DROP)) {
            Color edge = highlight.is(node, Mark.PATH) ? UpgradeTreeInk.WHITE : UpgradeTreeInk.DROP;
            g.setColor(Hud.withAlpha(edge, 0.35f));
            g.setStroke(new BasicStroke(5f));
            g.draw(shapeOf(spot, 3.5f, round));
            g.setColor(edge);
            g.setStroke(new BasicStroke(2f));
            g.draw(shapeOf(spot, 3f, round));
        }
        if (highlight.is(node, Mark.CRACK)) {
            paintCracks(g, spot);
        }
        if (state.unused()) {
            Symbols.coin(g, EffectLooks.color(EffectLook.REFUND_COIN), spot.x() + spot.size() / 2 - 1f,
                    spot.y() - spot.size() / 2 + 1f, REFUND_COIN, 0f);
        }
        if (look == Look.OWNED || node.price() > 0) {
            this.paintTag(node, g, spot, look);
        }
    }

    /** A shared slot before its cluster's pick: a dashed outline holding a question mark. */
    static void paintEmptySlot(Graphics2D g, Spot spot, boolean hovered) {
        Shape box = shapeOf(spot, -0.5f, false);
        g.setColor(NODE_FILL);
        g.fill(box);
        g.setColor(hovered ? Hud.mix(NEED_BORDER, UpgradeTreeInk.WHITE, HOVER_BORDER) : NEED_BORDER);
        g.setStroke(UpgradeTreeInk.dashed(1f, 4f, 3f));
        g.draw(box);
        g.setColor(hovered ? NEED_INK.brighter() : NEED_INK);
        UpgradeTreeInk.centred(g, "?", UpgradeTreeInk.NUMERAL_FONT, spot.x(), spot.y() + 5.5f);
    }

    /** The need's glyph in a small circle on the needing node's corner, lit as a link would be. */
    void paintBadge(Graphics2D g, Badge badge, Map<UpgradeNode, UpgradeNodeState> states, UpgradeHighlight highlight) {
        boolean met = UpgradeNodeState.anyOwned(badge.from().nodes(), states);
        Color ring = met ? this.tower : NEED_INK;
        if (highlight.any(badge.to(), Mark.DROP) || highlight.any(badge.from(), Mark.DROP)) {
            ring = UpgradeTreeInk.DROP;
        } else if (highlight.any(badge.to(), Mark.PATH) || highlight.any(badge.from(), Mark.PATH)) {
            ring = UpgradeTreeInk.WHITE;
        }
        float r = UpgradeTreeLayout.BADGE;
        Shape circle = new Ellipse2D.Float(badge.x() - r, badge.y() - r, 2 * r, 2 * r);
        g.setColor(TAG_FILL);
        g.fill(circle);
        g.setColor(ring);
        g.setStroke(new BasicStroke(ring == UpgradeTreeInk.WHITE ? 2f : 1f));
        g.draw(circle);
        UpgradeNode source = badge.from().nodes().stream().filter(node -> states.get(node).look() == Look.OWNED)
                .findFirst().orElse(badge.from().nodes().getFirst());
        this.paintGlyph(g, source, badge.x() - 5.5f, badge.y() - 5.5f, 11f, met ? this.tower : NEED_INK, TAG_FILL);
    }

    /** The price on the node's bottom edge, or a tick once owned. */
    private void paintTag(UpgradeNode node, Graphics2D g, Spot spot, Look look) {
        BuyTileLook.paintTag(g, spot.x(), spot.y() + spot.size() / 2, node.price(), switch (look) {
            case OWNED -> BuyTileLook.Tone.OWNED;
            case BUYABLE -> BuyTileLook.Tone.BUYABLE;
            case SHORT_OF_CASH -> BuyTileLook.Tone.SHORT_OF_CASH;
            case NEEDS_PREVIOUS, SWITCHABLE, TIER_LOCKED, LOCKED_OUT -> BuyTileLook.Tone.UNAVAILABLE;
        }, this.tower);
    }

    private void paintGlyph(Graphics2D g, UpgradeNode node, float x, float y, float size, Color ink, Color fill) {
        IconFace face = TermLooks.faceOfLine(this.type, this.tree.artNodeOf(node), this.tree.levelOf(node));
        Graphics2D symbol = (Graphics2D) g.create();
        try {
            symbol.translate(x, y);
            float k = size / TermIconPainter.ROW;
            symbol.scale(k, k);
            TermIconPainter.paintBareSymbol(symbol, face, TermIconPainter.ROW, ink, fill);
        } finally {
            symbol.dispose();
        }
    }

    private static void paintHatch(Graphics2D g, Shape box, Spot spot) {
        Graphics2D hatch = (Graphics2D) g.create();
        try {
            hatch.clip(box);
            hatch.setColor(HATCH_FILL);
            hatch.fill(box);
            hatch.setColor(HATCH);
            hatch.setStroke(new BasicStroke(2.5f));
            float left = spot.x() - spot.size() / 2;
            float top = spot.y() - spot.size() / 2;
            for (float d = -spot.size(); d < spot.size(); d += 5f) {
                hatch.draw(new Line2D.Float(left + d, top + spot.size(), left + d + spot.size(), top));
            }
        } finally {
            hatch.dispose();
        }
    }

    private static void paintCracks(Graphics2D g, Spot spot) {
        float left = spot.x() - spot.size() / 2;
        float top = spot.y() - spot.size() / 2;
        float size = spot.size();
        g.setColor(UpgradeTreeInk.DROP);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Float crack = new Path2D.Float();
        crack.moveTo(left + size * 0.15f, top + size * 0.05f);
        crack.lineTo(left + size * 0.45f, top + size * 0.45f);
        crack.lineTo(left + size * 0.35f, top + size * 0.6f);
        crack.lineTo(left + size * 0.7f, top + size * 0.95f);
        crack.moveTo(left + size * 0.45f, top + size * 0.45f);
        crack.lineTo(left + size * 0.85f, top + size * 0.3f);
        g.draw(crack);
    }

    /** The node's outline grown by {@code grow} on every side: a circle for a stat, a square for an ability. */
    private static Shape shapeOf(Spot spot, float grow, boolean round) {
        float size = spot.size() + 2 * grow;
        float left = spot.x() - size / 2;
        float top = spot.y() - size / 2;
        float corner = BuyTileLook.CORNER + grow;
        return round ? new Ellipse2D.Float(left, top, size, size)
                : new RoundRectangle2D.Float(left, top, size, size, corner, corner);
    }

    private Color borderOf(Look look) {
        return switch (look) {
            case OWNED -> this.tower;
            case BUYABLE -> BUY_BORDER;
            case SHORT_OF_CASH -> SHORT_BORDER;
            case NEEDS_PREVIOUS -> NEED_BORDER;
            case SWITCHABLE -> OTHER_BORDER;
            case TIER_LOCKED, LOCKED_OUT -> LOCKED_BORDER;
        };
    }

    private Color inkOf(Look look) {
        return switch (look) {
            case OWNED, BUYABLE -> this.tower;
            case SHORT_OF_CASH -> Hud.mix(this.tower, NODE_FILL, 0.35f);
            case NEEDS_PREVIOUS -> NEED_INK;
            case SWITCHABLE -> OTHER_INK;
            case TIER_LOCKED, LOCKED_OUT -> LOCKED_INK;
        };
    }
}
