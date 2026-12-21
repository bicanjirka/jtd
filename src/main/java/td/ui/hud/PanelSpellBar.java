package td.ui.hud;

import td.spell.SpellBar;
import td.spell.SpellSource;
import td.tower.TowerFactory;
import td.ui.control.BuyTileLook;
import td.ui.control.ControlFace;
import td.ui.control.HudControls;
import td.ui.control.HudToggleButton;
import td.ui.control.PaintedIcon;
import td.ui.control.TileTag;
import td.ui.paint.Hud;
import td.ui.paint.SpellTileMarks;
import td.ui.paint.TowerLooks;
import td.ui.render.SheetTooltip;
import td.ui.render.SpellLook;
import td.ui.render.TooltipKey;
import td.ui.render.TowerLook;
import td.ui.sheet.TermSheets;
import td.ui.sheet.TooltipLayer;
import td.ui.tower.SpellTermLooks;
import td.ui.tower.TowerBodyLooks;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The spell bar: one tile per slot of the book, in the slots' order, drawn as a tower tile is. A tile wears its spell's
 * mark, its key on the chip and its count of ready charges on the tag; with none ready it is dimmed. The bar is as wide
 * as its tiles and hidden while it has none. It shows what the engine published and never reads the engine.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelSpellBar extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    /** The most slots a level can have: its two spells and one per tower type. */
    private static final int MOST_SLOTS = 2 + TowerFactory.Type.values().length;
    private static final int ICON_SIZE = Math.round(BuyTileLook.SIZE);
    private static final int TILE_GAP = 6;
    /** The spells only one fork of a tower casts, and that fork's look. */
    private static final Map<SpellLook, TowerLook> FORKS = Map.of(SpellLook.STORM_CLOUD, TowerLook.STORMCALLER,
            SpellLook.EFFIGY, TowerLook.HEXER);

    private final HudToggleButton[] tiles = new HudToggleButton[MOST_SLOTS];
    private final SpellLook[] looks = new SpellLook[MOST_SLOTS];
    private transient SpellBar shown = SpellBar.empty();
    private transient Consumer<SpellSource> onSpell = _ -> {
    };

    public PanelSpellBar() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setForeground(Hud.FOREGROUND);
        setBorder(HudControls.panelBorder("Spells"));
        int side = Math.round(BuyTileLook.SIZE);
        Dimension size = new Dimension(side, side + BuyTileLook.tagOverhang());
        for (int i = 0; i < MOST_SLOTS; i++) {
            HudToggleButton tile = new HudToggleButton();
            int slot = i;
            tile.addActionListener(_ -> this.pressed(slot));
            tile.setPreferredSize(size);
            tile.setMinimumSize(size);
            tile.setVisible(false);
            GridBagConstraints at = new GridBagConstraints();
            at.gridx = i;
            at.gridy = 0;
            at.insets = new Insets(0, 0, 0, TILE_GAP);
            add(tile, at);
            this.tiles[i] = tile;
        }
        setVisible(false);
    }

    /** What a press of a tile asks for: the spell of its slot. */
    public void onSpell(Consumer<SpellSource> spell) {
        this.onSpell = spell;
    }

    /** Each tile's hover is a tooltip of the spell it casts now. */
    public void setTooltips(TooltipLayer layer) {
        for (int i = 0; i < MOST_SLOTS; i++) {
            int slot = i;
            layer.watchButton(this.tiles[i], () -> this.tooltipOf(slot));
        }
    }

    /** Shows {@code bar}; a bar already shown changes nothing. */
    public void show(SpellBar bar) {
        if (bar == this.shown) {
            return;
        }
        List<SpellBar.Slot> slots = bar.slots();
        boolean sized = slots.size() != this.shown.slots().size();
        this.shown = bar;
        for (int i = 0; i < MOST_SLOTS; i++) {
            HudToggleButton tile = this.tiles[i];
            if (i < slots.size()) {
                this.showSlot(i, slots.get(i));
            }
            tile.setVisible(i < slots.size());
        }
        if (sized) {
            setVisible(!slots.isEmpty());
            revalidate();
        }
        repaint();
    }

    private void showSlot(int i, SpellBar.Slot slot) {
        HudToggleButton tile = this.tiles[i];
        SpellLook look = slot.offering().map(offer -> SpellTermLooks.of(offer.spell())).orElse(SpellLook.UNMARKED);
        if (look != this.looks[i] || tile.getIcon() == null) {
            this.looks[i] = look;
            tile.setIcon(new PaintedIcon(ICON_SIZE, ICON_SIZE, g2 -> SpellTileMarks.paint(g2, look, ICON_SIZE)));
        }
        ControlFace face = ControlFace.tile(TowerLooks.color(casterOf(slot.source(), look)))
                .withChip(String.valueOf(slot.source().key())).withDimmed(slot.state() != SpellBar.State.READY);
        tile.setFace(slot.state() == SpellBar.State.EMPTY ? face : face.withTag(TileTag.ofCount(slot.ready())));
    }

    /** The look of the tower that casts {@code spell}: a Burst's fork, where the spell is one fork's. */
    private static TowerLook casterOf(SpellSource source, SpellLook spell) {
        return switch (source) {
            case SpellSource.OfTower tower -> FORKS.getOrDefault(spell, TowerBodyLooks.lookFor(tower.type()));
        };
    }

    private void pressed(int slot) {
        this.tiles[slot].setSelected(false);
        if (slot < this.shown.slots().size()) {
            this.onSpell.accept(this.shown.slots().get(slot).source());
        }
    }

    private Optional<SheetTooltip> tooltipOf(int slot) {
        List<SpellBar.Slot> slots = this.shown.slots();
        if (slot >= slots.size()) {
            return Optional.empty();
        }
        SpellBar.Slot shownSlot = slots.get(slot);
        return shownSlot.offering().map(offer -> new SheetTooltip(TooltipKey.of("spell", shownSlot.source().word()),
                TermSheets.of(offer.spell(), offer.spell().describe(), List.of())));
    }
}
