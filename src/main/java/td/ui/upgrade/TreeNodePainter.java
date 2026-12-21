package td.ui.upgrade;

import td.term.TermText;
import td.tower.NodeWords;
import td.tower.TowerFactory;
import td.tower.UpgradeOffers;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.BuyTileLook;
import td.ui.paint.EffectLooks;
import td.ui.paint.Hud;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.paint.TermIconPainter;
import td.ui.render.EffectLook;
import td.ui.render.IconFace;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.TermLooks;
import td.ui.sheet.TermMark;
import td.ui.upgrade.UpgradeHighlight.Mark;
import td.ui.upgrade.UpgradeNodeState.Look;
import td.ui.upgrade.UpgradeTreeLayout.Badge;
import td.ui.upgrade.UpgradeTreeLayout.Spot;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.Optional;

/**
 * Paints a node in the look of its state, with its price tag: a circle for one that changes a number, a square for
 * one that adds an ability, a rhombus for a tier's free node, marked with what it gives. Also a shared slot still
 * empty, and the badge of a node another one needs. Glyphs take the tower's colour; prices stay neutral.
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
    /** How far a rhombus's points reach past the half of a node's box: drawn as wide, it would look the smaller. */
    private static final float RHOMBUS_REACH = 4f;
    /** A row glyph's size for its box's side: its shapes reach about this share of their box. */
    private static final float ROW_GLYPH_SHARE = 0.42f;
    /** How far past its box a node's picture reaches: a rhombus's points, a hovered path's glow, the refund coin. */
    private static final float STAMP_MARGIN = 14f;

    private final UpgradeTree tree;
    private final TowerFactory.Type type;
    private final Color tower;
    private final UpgradeOffers offers;

    TreeNodePainter(UpgradeTree tree, TowerFactory.Type type, Color tower, UpgradeOffers offers) {
        this.tree = tree;
        this.type = type;
        this.tower = tower;
        this.offers = offers;
    }

    /** A node's outline: what it says of the node before any glyph does. */
    private enum Outline {
        /** It changes a number. */
        ROUND,
        /** It adds an ability. */
        SQUARE,
        /** A tier's own node, free with the tier. */
        RHOMBUS
    }

    /**
     * Paints {@code node} as a kept picture: a tree is painted whole whenever anything on it changes, and most of its
     * nodes look as they did the paint before.
     */
    void paintNode(Graphics2D g, UpgradeNode node, Spot spot, UpgradeNodeState state, UpgradeHighlight highlight) {
        boolean free = this.tree.isGranted(node);
        TermMark glyph = free ? this.markOf(node) : TermMark.ofFace(this.faceOf(node));
        Pointed pointed = new Pointed(highlight.hovered().filter(node::equals).isPresent(),
                Optional.ofNullable(highlight.marks().get(node)));
        Spot centred = new Spot(0f, 0f, spot.size(), spot.rowTop() - spot.y());
        Stamps.paint(g, new NodeLook(state, new Ink(glyph, this.tower), spot.size(), pointed), spot.x(), spot.y(),
                spot.size() / 2 + STAMP_MARGIN, picture -> {
                    picture.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    this.paintNodeAt(picture, node, centred, state, highlight, glyph);
                });
    }

    /** What a node's picture shows besides its state: its glyph in the tower's colour. */
    private record Ink(TermMark glyph, Color tower) {
    }

    /** Whether the pointer is on a node, and what the hovered node marks on it. */
    private record Pointed(boolean hovered, Optional<Mark> mark) {
    }

    /** All a node's picture depends on: two nodes with equal looks paint alike. */
    private record NodeLook(UpgradeNodeState state, Ink ink, float size, Pointed pointed) {
    }

    private void paintNodeAt(Graphics2D g, UpgradeNode node, Spot spot, UpgradeNodeState state,
                             UpgradeHighlight highlight, TermMark glyph) {
        Look look = state.look();
        boolean hovered = highlight.hovered().filter(node::equals).isPresent();
        boolean free = this.tree.isGranted(node);
        Outline outline = free ? Outline.RHOMBUS : state.ability() ? Outline.SQUARE : Outline.ROUND;
        Shape box = shapeOf(spot, 0f, outline);
        Color fill = look == Look.OWNED ? Hud.mix(NODE_FILL, this.tower, Hud.SELECTED_TINT) : NODE_FILL;
        g.setColor(fill);
        g.fill(box);
        if (look == Look.SWITCHABLE) {
            paintHatch(g, box, spot);
        }
        float inset = switch (outline) {
            case ROUND -> 8.5f;
            case SQUARE -> 6f;
            case RHOMBUS -> 10.5f;
        };
        float size = spot.size() - 2 * inset;
        Color ink = this.inkOf(look);
        Color under = look == Look.SWITCHABLE ? HATCH_FILL : fill;
        this.paintMark(g, glyph, spot, size, ink, under);
        IconFace face = this.faceOf(node);
        if (!free && !face.numeral().isEmpty()) {
            g.setColor(ink);
            g.setFont(LINE_NUMERAL_FONT);
            float right = spot.x() + spot.size() / 2 - (outline == Outline.ROUND ? 8f : 4f);
            g.drawString(face.numeral(), right - g.getFontMetrics().stringWidth(face.numeral()),
                    spot.y() - spot.size() / 2 + 10.5f);
        }
        Color border = this.borderOf(look);
        g.setColor(hovered ? Hud.mix(border, UpgradeTreeInk.WHITE, HOVER_BORDER) : border);
        float width = look == Look.OWNED ? BuyTileLook.BORDER_TAKEN : BuyTileLook.BORDER;
        g.setStroke(new BasicStroke(width));
        g.draw(shapeOf(spot, -width / 2, outline));
        if (highlight.is(node, Mark.PATH) || highlight.is(node, Mark.DROP)) {
            Color edge = highlight.is(node, Mark.PATH) ? UpgradeTreeInk.WHITE : UpgradeTreeInk.DROP;
            g.setColor(Hud.withAlpha(edge, 0.35f));
            g.setStroke(new BasicStroke(5f));
            g.draw(shapeOf(spot, 3.5f, outline));
            g.setColor(edge);
            g.setStroke(new BasicStroke(2f));
            g.draw(shapeOf(spot, 3f, outline));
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
        Shape box = shapeOf(spot, -0.5f, Outline.SQUARE);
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
        this.paintGlyph(g, this.faceOf(source), badge.x() - 5.5f, badge.y() - 5.5f, 11f, met ? this.tower : NEED_INK,
                TAG_FILL);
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

    /** A free node's glyph: its tower's own art for it where the tower has a row for it, else what it gives. */
    private TermMark markOf(UpgradeNode node) {
        IconFace own = this.faceOf(node);
        return TermLooks.hasOwnTierArt(this.type, this.tree.artNodeOf(node)) ? TermMark.ofFace(own)
                : markOf(this.offers.wordsOf(node), own);
    }

    /**
     * What a free node gives, for its glyph: the first term its words name, else its first stat, else its own art.
     * The words name what a mechanic or perk is about before what it touches.
     */
    private static TermMark markOf(NodeWords words, IconFace own) {
        return words.sentences().stream().flatMap(text -> text.spans().stream())
                .filter(TermText.Mention.class::isInstance).map(TermText.Mention.class::cast)
                .findFirst().map(mention -> TermMark.of(mention.term()))
                .or(() -> words.stats().stream().findFirst().map(bonus -> TermMark.of(bonus.stat())))
                .orElseGet(() -> TermMark.ofFace(own));
    }

    /** {@code mark} centred in {@code spot}, its face or glyph {@code size} across. */
    private void paintMark(Graphics2D g, TermMark mark, Spot spot, float size, Color ink, Color fill) {
        mark.face().ifPresentOrElse(
                face -> this.paintGlyph(g, face, spot.x() - size / 2, spot.y() - size / 2, size, ink, fill), () -> {
                    Graphics2D glyph = (Graphics2D) g.create();
                    try {
                        glyph.translate(spot.x(), spot.y());
                        GlyphPainter.paintGlyph(glyph, mark.glyph(), ink, size * ROW_GLYPH_SHARE);
                    } finally {
                        glyph.dispose();
                    }
                });
    }

    /** The face of the line {@code node} belongs to, at the level it brings the line to. */
    private IconFace faceOf(UpgradeNode node) {
        return TermLooks.faceOfLine(this.type, this.tree.artNodeOf(node), this.tree.levelOf(node));
    }

    private void paintGlyph(Graphics2D g, IconFace face, float x, float y, float size, Color ink, Color fill) {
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

    /** The node's {@code outline} grown by {@code grow} on every side. */
    private static Shape shapeOf(Spot spot, float grow, Outline outline) {
        float size = spot.size() + 2 * grow;
        float left = spot.x() - size / 2;
        float top = spot.y() - size / 2;
        float corner = BuyTileLook.CORNER + grow;
        return switch (outline) {
            case ROUND -> new Ellipse2D.Float(left, top, size, size);
            case SQUARE -> new RoundRectangle2D.Float(left, top, size, size, corner, corner);
            case RHOMBUS -> {
                // Grown along its sides' normals, as the other outlines are.
                float reach = spot.size() / 2 + RHOMBUS_REACH + grow * (float) Math.sqrt(2);
                Path2D.Float rhombus = new Path2D.Float();
                rhombus.moveTo(spot.x(), spot.y() - reach);
                rhombus.lineTo(spot.x() + reach, spot.y());
                rhombus.lineTo(spot.x(), spot.y() + reach);
                rhombus.lineTo(spot.x() - reach, spot.y());
                rhombus.closePath();
                yield rhombus;
            }
        };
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
