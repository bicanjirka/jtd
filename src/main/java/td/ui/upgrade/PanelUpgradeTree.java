package td.ui.upgrade;

import td.economy.EconomyListener;
import td.economy.EconomyState;
import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.GameKey;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.render.InfoSheet;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.sheet.ConfirmPopup;
import td.ui.sheet.TooltipLayer;
import td.ui.sheet.TooltipSpot;
import td.ui.tower.TowerSpriteFrameBuilder;
import td.ui.upgrade.UpgradeTreeLayout.Band;
import td.ui.upgrade.UpgradeTreeLayout.Shared;
import td.ui.upgrade.UpgradeTreeLayout.Showing;
import td.ui.upgrade.UpgradeTreeLayout.Spot;
import td.ui.upgrade.UpgradeTreePainter.Floor;
import td.ui.upgrade.UpgradeTreePainter.Highlight;
import td.ui.upgrade.UpgradeTreePainter.Mark;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The selected tower's whole upgrade tree, its tiers climbing from the bottom (see {@link UpgradeTreeLayout}), with the
 * tower's XP on the title line, every node in the look of its state. Hovering a node opens its sheet and marks what a
 * click does: a left click buys the node with every node it needs, all or nothing, or takes a cluster's other member
 * in the owned one's place; a right-click on an owned node asks to downgrade it with everything that depends on it. A
 * switch and a downgrade wait for the wave's end. A click on an open tier's numeral strip, or its digit key, buys its
 * singles. Replaces the wave preview while a tower is selected, and is always drawn whole, at one size: it neither
 * scrolls nor scales.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelUpgradeTree extends JPanel implements EconomyListener {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int HIT_SLACK = 2;
    /** Where the title line's XP ends, about as far in from the right as the title starts from the left. */
    private static final int TITLE_RIGHT = 10;

    private transient GameWorld context;
    private transient Tower tower;
    private boolean levelEnded = false;
    private transient TooltipLayer tooltips;
    private transient Map<UpgradeNode, UpgradeNodeState> states = Map.of();
    private transient Optional<UpgradeTreeLayout> layout = Optional.empty();
    private transient Optional<UpgradeNode> hovered = Optional.empty();
    private OptionalInt hoveredTier = OptionalInt.empty();
    private transient Optional<Shared> hoveredSlot = Optional.empty();
    private transient Optional<UpgradeHover> hover = Optional.empty();
    private transient Optional<ConfirmPopup> confirmation = Optional.empty();

    public PanelUpgradeTree() {
        this.setBackground(Hud.BACKGROUND);
        this.setBorder(HudControls.panelBorder("Upgrades"));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                PanelUpgradeTree.this.pointerAt(event.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent event) {
                PanelUpgradeTree.this.pointerAt(new Point(-1, -1));
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                PanelUpgradeTree.this.clicked(event);
            }
        };
        this.addMouseListener(mouse);
        this.addMouseMotionListener(mouse);
    }

    /** The selected tower's tree, so a short tree leaves the Info panel above the room it doesn't use. */
    @Override
    public Dimension getPreferredSize() {
        Insets insets = this.getInsets();
        float height = this.layout.map(UpgradeTreeLayout::height).orElse((float) UpgradeTreeLayout.HEIGHT);
        return new Dimension(UpgradeTreeLayout.WIDTH + insets.left + insets.right,
                (int) Math.ceil(height) + insets.top + insets.bottom);
    }

    /** The whole tree: it never shrinks, and the window is never shorter than the column needs for it. */
    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }

    /**
     * Each node's hover is a tooltip of what it is and what a click on it does now; a numeral strip's, of the singles
     * it buys; an empty shared slot's, of the pick it waits for.
     */
    public void setTooltips(TooltipLayer tooltips) {
        this.tooltips = tooltips;
        tooltips.watchSpots(this, point -> this.tower == null ? Optional.empty() : this.nodeAt(point)
                .map(node -> new TooltipSpot(new SheetTooltip(TooltipKey.of("upgrade", node.id()), this.sheetOf(node)),
                        this.anchorOf(node)))
                .or(() -> this.stripSpot(point))
                .or(() -> this.gateSpot(point))
                .or(() -> this.emptySlotAt(point).map(slot -> new TooltipSpot(new SheetTooltip(
                        TooltipKey.of("upgrade-slot", slot.cluster().name() + "@" + slot.spot().x()),
                        UpgradeSheetText.pickFirst(this.membersLeftToRight(slot))), this.anchorAt(slot.spot().y(),
                        slot.spot().size())))));
    }

    /** The tooltip of the numeral strip under {@code point}, while it buys singles. */
    private Optional<TooltipSpot> stripSpot(Point point) {
        return this.buttonAt(point).stream().mapToObj(this::stripSpotOf).findFirst();
    }

    /** The tooltip of {@code tier}'s numeral strip. */
    private TooltipSpot stripSpotOf(int tier) {
        List<UpgradeNode> offered = this.offeredSingles(tier);
        Band band = this.layout.orElseThrow().bandOf(tier);
        return new TooltipSpot(new SheetTooltip(TooltipKey.of("upgrade-singles", String.valueOf(tier)),
                UpgradeSheetText.singles(offered, String.valueOf(GameKey.singlesKey(tier)), !this.anyAffordable(offered))),
                this.anchorAt((band.top() + band.bottom()) / 2, band.bottom() - band.top()));
    }

    /** A locked tier's gate line, or its numeral strip: the gate's numbers, which the line has no room to write. */
    private Optional<TooltipSpot> gateSpot(Point point) {
        float x = point.x - this.originX();
        float y = point.y - this.getInsets().top;
        UpgradeTree tree = this.tower.upgradeTree();
        return this.layout.stream().flatMap(laid -> laid.bands().stream())
                .filter(band -> !tree.isOpen(band.tier(), this.tower, this.context))
                .filter(band -> UpgradeTreePainter.gateBox(band).contains(x, y)
                        || UpgradeTreePainter.stripBox(band).contains(x, y))
                .findFirst().map(band -> new TooltipSpot(new SheetTooltip(TooltipKey.of("upgrade-gate",
                        String.valueOf(band.tier())), UpgradeSheetText.gate(band.tier(),
                        this.tower.experience().xp(), tree.tiers().get(band.tier()).xp())),
                        this.anchorAt((band.top() + band.bottom()) / 2, band.bottom() - band.top())));
    }

    private List<String> membersLeftToRight(Shared slot) {
        return slot.bySide().keySet().stream().sorted(Comparator.comparingDouble(member -> this.layout
                .flatMap(laid -> laid.spotOf(member)).map(Spot::x).orElse(0f))).map(UpgradeNode::displayName).toList();
    }

    public void setGameWorld(GameWorld context) {
        this.context = context;
        this.context.economy().addEconomyListener(this);
    }

    public void setTower(Tower tower) {
        this.confirmation.ifPresent(ConfirmPopup::cancel);
        this.tower = tower;
        this.hovered = Optional.empty();
        this.hoveredTier = OptionalInt.empty();
        this.hoveredSlot = Optional.empty();
        this.layout = Optional.ofNullable(tower)
                .map(chosen -> UpgradeTreeLayout.of(chosen.upgradeTree(), UpgradeTreePlans.of(chosen.getType())));
        this.revalidate();
        this.refresh();
    }

    public void setLevelEnded(boolean ended) {
        this.levelEnded = ended;
        this.refresh();
    }

    /** May run on the game-loop thread. */
    @Override
    public void economyChanged(EconomyState state) {
        SwingUtilities.invokeLater(this::refresh);
    }

    /**
     * Buys {@code tier}'s singles ({@link UpgradeTree#singlesIn}) left to right as the panel shows them, each it is
     * offered and can pay for; a no-op without a tower, after the level's end, and for a tier the tree lacks.
     */
    public void buySingles(int tier) {
        if (this.tower == null || this.levelEnded || tier < 0 || tier >= this.tower.upgradeTree().tiers().size()) {
            return;
        }
        List<UpgradeNode> singles = this.tower.upgradeTree().singlesIn(tier);
        this.tower.buyEach(this.layout.map(laid -> laid.leftToRight(singles)).orElse(singles));
        this.refresh();
    }

    /**
     * Reads every node's state and the hovered node's path again. Also called from the render pulse, since XP and
     * gate progress change without economy events; an open node sheet follows.
     */
    public void refresh() {
        if (this.tower == null) {
            this.states = Map.of();
            this.hover = Optional.empty();
            this.repaint();
            return;
        }
        Map<UpgradeNode, UpgradeNodeState> next = new LinkedHashMap<>();
        UpgradeTree tree = this.tower.upgradeTree();
        for (int tier = 0; tier < tree.tiers().size(); tier++) {
            tree.tierNodeOf(tier).filter(own -> this.layout.flatMap(laid -> laid.spotOf(own)).isPresent())
                    .ifPresent(own -> next.put(own, UpgradeNodeState.of(own, this.tower, this.context)));
        }
        for (UpgradeNode node : tree.nodes()) {
            next.put(node, UpgradeNodeState.of(node, this.tower, this.context));
        }
        this.states = next;
        this.hover = this.hovered.filter(this::clickable)
                .map(node -> UpgradeHover.of(node, this.tower, this.context));
        this.repaint();
        if (this.tooltips != null) {
            this.tooltips.refreshButtons();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (this.tower == null || this.states.isEmpty()) {
            return;
        }
        this.layout.ifPresent(laid -> this.paintTree(g, laid));
    }

    private void paintTree(Graphics g, UpgradeTreeLayout laid) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.translate(this.originX(), this.getInsets().top);
            UpgradeTree tree = this.tower.upgradeTree();
            new UpgradeTreePainter(laid, tree, TowerSpriteFrameBuilder.bodyLookOf(this.tower),
                    this.tower.getType()).paint(g2, this.states, this.highlight(), this.showing(),
                    tree.highestOpenTier(this.tower, this.context), this.floors());
        } finally {
            g2.dispose();
        }
    }

    /** The border, then the tower's XP on its title line, at the right. */
    @Override
    protected void paintBorder(Graphics g) {
        super.paintBorder(g);
        if (this.tower == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Hud.CAPTION_FONT);
            FontMetrics metrics = g2.getFontMetrics();
            String xp = UpgradeSheetText.titleXp(this.tower.experience().xp());
            int width = metrics.stringWidth(xp);
            int x = this.getWidth() - TITLE_RIGHT - width;
            g2.setColor(Hud.BACKGROUND);
            g2.fillRect(x - 4, 0, width + 8, metrics.getHeight());
            g2.setColor(Hud.TEXT_DIM);
            g2.drawString(xp, x, metrics.getAscent());
        } finally {
            g2.dispose();
        }
    }

    /** Each tier's floor strip: its gate while locked, else its singles' button. */
    private List<Floor> floors() {
        UpgradeTree tree = this.tower.upgradeTree();
        int xp = this.tower.experience().xp();
        List<Floor> floors = new ArrayList<>();
        for (int tier = 0; tier < tree.tiers().size(); tier++) {
            if (!tree.isOpen(tier, this.tower, this.context)) {
                floors.add(new Floor.Gate(xp, tree.tiers().get(tier).xp()));
                continue;
            }
            List<UpgradeNode> offered = this.offeredSingles(tier);
            if (!offered.isEmpty()) {
                floors.add(new Floor.Singles(!this.anyAffordable(offered),
                        this.hoveredTier.equals(OptionalInt.of(tier))));
            } else if (this.allOwned(tree.singlesIn(tier))) {
                floors.add(new Floor.Bought());
            } else {
                floors.add(new Floor.Empty());
            }
        }
        return floors;
    }

    /** Whether the button would buy anything now: red only when the credits cover none of what it offers. */
    private boolean anyAffordable(List<UpgradeNode> offered) {
        return offered.stream().anyMatch(node -> this.context.economy().canPay(node.price()));
    }

    private boolean allOwned(List<UpgradeNode> singles) {
        return !singles.isEmpty()
                && singles.stream().allMatch(node -> this.states.get(node).look() == UpgradeNodeState.Look.OWNED);
    }

    /** {@code tier}'s singles on offer now, money aside, left to right. */
    private List<UpgradeNode> offeredSingles(int tier) {
        UpgradeTree tree = this.tower.upgradeTree();
        List<UpgradeNode> offered = tree.singlesIn(tier).stream()
                .filter(node -> tree.offers(node, this.tower, this.context)).toList();
        return this.layout.map(laid -> laid.leftToRight(offered)).orElse(offered);
    }

    private Highlight highlight() {
        return this.hoveredTier.stream().filter(_ -> !this.levelEnded).mapToObj(this::singlesHighlight).findFirst()
                .or(() -> this.hover.filter(_ -> this.hovered.isPresent()).map(this::nodeHighlight))
                .orElseGet(() -> new Highlight(Optional.empty(), Map.of(), this.hoveredSlot));
    }

    /** What the singles of {@code tier}'s strip would buy. */
    private Highlight singlesHighlight(int tier) {
        Map<UpgradeNode, Mark> marks = new HashMap<>();
        this.offeredSingles(tier).forEach(node -> marks.put(node, Mark.PATH));
        return new Highlight(Optional.empty(), marks, Optional.empty());
    }

    /** What a click on the hovered node, which would do {@code hover}, changes. */
    private Highlight nodeHighlight(UpgradeHover hover) {
        Map<UpgradeNode, Mark> marks = new HashMap<>();
        switch (hover) {
            case UpgradeHover.Buying buying -> {
                buying.path().locksOut().forEach(locked -> marks.put(locked, Mark.CRACK));
                buying.path().steps().forEach(step -> marks.put(step, Mark.PATH));
            }
            case UpgradeHover.Switching switching -> {
                marks.put(switching.change().from(), Mark.DROP);
                switching.change().sold().forEach(sold -> marks.put(sold, Mark.DROP));
                marks.put(switching.change().to(), Mark.PATH);
            }
            case UpgradeHover.Downgrading downgrading ->
                    downgrading.removal().removed().forEach(removed -> marks.put(removed, Mark.DROP));
        }
        return new Highlight(this.hovered, marks, Optional.empty());
    }

    /** What the shared slots show: the side of the cluster member hovered, else of the one owned. */
    private Showing showing() {
        return this.layout.map(laid -> laid.showing(node -> this.states.containsKey(node)
                && this.states.get(node).look() == UpgradeNodeState.Look.OWNED, this.hovered)).orElse(Showing.all());
    }


    private void pointerAt(Point point) {
        Optional<UpgradeNode> now = this.nodeAt(point);
        OptionalInt tier = now.isPresent() ? OptionalInt.empty() : this.buttonAt(point);
        Optional<Shared> slot = now.isPresent() ? Optional.empty() : this.emptySlotAt(point);
        if (now.equals(this.hovered) && tier.equals(this.hoveredTier) && slot.equals(this.hoveredSlot)) {
            return;
        }
        this.hovered = now;
        this.hoveredTier = tier;
        this.hoveredSlot = slot;
        this.hover = now.filter(this::clickable).map(node -> UpgradeHover.of(node, this.tower, this.context));
        this.repaint();
    }

    /** Whether a click on {@code node} can do anything: never after the level, never on a tier's granted node. */
    private boolean clickable(UpgradeNode node) {
        return this.tower != null && !this.levelEnded && !this.tower.upgradeTree().isGranted(node);
    }

    private void clicked(MouseEvent event) {
        OptionalInt strip = SwingUtilities.isLeftMouseButton(event) ? this.buttonAt(event.getPoint()) : OptionalInt.empty();
        strip.ifPresentOrElse(this::buySingles,
                () -> this.nodeAt(event.getPoint()).filter(this::clickable).ifPresent(node -> this.clicked(event, node)));
    }

    /** A click on {@code node}: a downgrade or a switch asks first, a purchase buys. */
    private void clicked(MouseEvent event, UpgradeNode node) {
        UpgradeNodeState.Look look = this.states.get(node).look();
        boolean allowed = UpgradeTree.changesAllowed(this.context);
        boolean settled = look == UpgradeNodeState.Look.OWNED || look == UpgradeNodeState.Look.SWITCHABLE;
        if (SwingUtilities.isRightMouseButton(event) && look == UpgradeNodeState.Look.OWNED && allowed) {
            this.askToDowngrade(node);
        } else if (SwingUtilities.isLeftMouseButton(event) && look == UpgradeNodeState.Look.SWITCHABLE && allowed) {
            this.askToSwitch(node);
        } else if (SwingUtilities.isLeftMouseButton(event) && !settled) {
            this.tower.buyPath(node);
            this.refresh();
        }
    }

    /**
     * The confirmation beside the node; the list and the refund are worked out again when it is confirmed. What all
     * refunds in full is nothing to ask about.
     */
    private void askToDowngrade(UpgradeNode node) {
        switch (UpgradeHover.of(node, this.tower, this.context)) {
            case UpgradeHover.Downgrading downgrading when downgrading.refund().isFull() -> {
                this.tower.downgrade(node);
                this.refresh();
            }
            case UpgradeHover.Downgrading downgrading -> this.askToDowngrade(node, downgrading);
            case UpgradeHover.Buying buying -> {
            }
            case UpgradeHover.Switching switching -> {
            }
        }
    }

    /** A switch that sells nothing back is nothing to ask about; one that does names what it sells. */
    private void askToSwitch(UpgradeNode member) {
        switch (UpgradeHover.of(member, this.tower, this.context)) {
            case UpgradeHover.Switching switching when switching.change().sold().isEmpty() -> {
                this.tower.switchTo(member);
                this.refresh();
            }
            case UpgradeHover.Switching switching -> this.askToSwitch(member, switching);
            case UpgradeHover.Buying buying -> {
            }
            case UpgradeHover.Downgrading downgrading -> {
            }
        }
    }

    private void askToSwitch(UpgradeNode member, UpgradeHover.Switching switching) {
        if (this.tooltips != null) {
            this.tooltips.closeAll();
        }
        this.confirmation.ifPresent(ConfirmPopup::cancel);
        Tower switched = this.tower;
        Rectangle anchor = SwingUtilities.convertRectangle(this, this.anchorOf(member),
                SwingUtilities.getRootPane(this).getLayeredPane());
        this.confirmation = Optional.of(ConfirmPopup.open(SwingUtilities.getRootPane(this).getLayeredPane(), anchor,
                UpgradeSheetText.switchConfirmation(switching), UpgradeSheetText.switchButton(switching),
                ConfirmPopup.IRREVERSIBLE,
                () -> {
                    this.confirmation = Optional.empty();
                    if (!this.levelEnded) {
                        switched.switchTo(member);
                    }
                    this.refresh();
                },
                () -> this.confirmation = Optional.empty()));
    }

    private void askToDowngrade(UpgradeNode node, UpgradeHover.Downgrading downgrading) {
        if (this.tooltips != null) {
            this.tooltips.closeAll();
        }
        this.confirmation.ifPresent(ConfirmPopup::cancel);
        Tower downgraded = this.tower;
        Rectangle anchor = SwingUtilities.convertRectangle(this, this.anchorOf(node),
                SwingUtilities.getRootPane(this).getLayeredPane());
        this.confirmation = Optional.of(ConfirmPopup.open(SwingUtilities.getRootPane(this).getLayeredPane(), anchor,
                UpgradeSheetText.downgradeConfirmation(downgrading, downgraded.upgradeTree()),
                UpgradeSheetText.downgradeButton(downgrading), ConfirmPopup.IRREVERSIBLE,
                () -> {
                    this.confirmation = Optional.empty();
                    if (!this.levelEnded) {
                        downgraded.downgrade(node);
                    }
                    this.refresh();
                },
                () -> this.confirmation = Optional.empty()));
    }

    private InfoSheet sheetOf(UpgradeNode node) {
        UpgradeOffer offer = UpgradeOffer.of(node, this.tower, this.context);
        UpgradeTree tree = this.tower.upgradeTree();
        if (tree.isGranted(node)) {
            return UpgradeSheetText.granted(offer, tree.isHeld(node, this.tower.experience().xp(),
                    this.tower.upgrades()));
        }
        if (this.levelEnded) {
            return UpgradeSheetText.hover(offer);
        }
        return UpgradeSheetText.hover(offer, UpgradeHover.of(node, this.tower, this.context), this.tower.upgradeTree());
    }

    private Optional<UpgradeNode> nodeAt(Point point) {
        if (this.tower == null || this.layout.isEmpty()) {
            return Optional.empty();
        }
        float x = point.x - this.originX();
        float y = point.y - this.getInsets().top;
        Showing showing = this.showing();
        return this.layout.flatMap(laid -> laid.nodeAt(x, y, HIT_SLACK, showing));
    }

    /** The shared slot under {@code point} that stands empty, its cluster's pick not made yet. */
    private Optional<Shared> emptySlotAt(Point point) {
        if (this.tower == null || this.layout.isEmpty()) {
            return Optional.empty();
        }
        float x = point.x - this.originX();
        float y = point.y - this.getInsets().top;
        Showing showing = this.showing();
        return this.layout.flatMap(laid -> laid.emptySlotAt(x, y, HIT_SLACK, showing));
    }

    /** The tier whose singles' button is under {@code point}, while it shows. */
    private OptionalInt buttonAt(Point point) {
        if (this.tower == null || this.levelEnded) {
            return OptionalInt.empty();
        }
        float x = point.x - this.originX();
        float y = point.y - this.getInsets().top;
        return this.layout.stream().flatMap(laid -> laid.bands().stream())
                .filter(band -> UpgradeTreePainter.stripBox(band).contains(x, y)
                        && this.tower.upgradeTree().isOpen(band.tier(), this.tower, this.context)
                        && !this.offeredSingles(band.tier()).isEmpty())
                .mapToInt(Band::tier).findFirst();
    }

    /**
     * The panel's left edge, level with {@code node}: what opens from a node opens over the board, never over the
     * tree, where it would sit on the nodes the pointer goes to next.
     */
    private Rectangle anchorOf(UpgradeNode node) {
        Rectangle bounds = this.boundsOf(node);
        return new Rectangle(0, bounds.y, 0, bounds.height);
    }

    /** The panel's left edge, level with a span of {@code height} centred at {@code y}. */
    private Rectangle anchorAt(float y, float height) {
        return new Rectangle(0, Math.round(this.getInsets().top + y - height / 2), 0, Math.round(height));
    }

    private Rectangle boundsOf(UpgradeNode node) {
        return this.layout.flatMap(laid -> laid.spotOf(node)).map(spot -> {
            float size = spot.size();
            return new Rectangle(Math.round(this.originX() + spot.x() - size / 2),
                    Math.round(this.getInsets().top + spot.y() - size / 2), Math.round(size), Math.round(size));
        }).orElseGet(() -> new Rectangle(0, this.getHeight() / 2, 0, 0));
    }

    /** The tree's left edge: centred, on a whole pixel so its lines stay sharp. */
    private int originX() {
        return (this.getWidth() - UpgradeTreeLayout.WIDTH) / 2;
    }
}
