package td.ui.hud;

import td.spell.SpellBar;
import td.spell.SpellSource;
import td.term.TermText;
import td.tower.TowerFactory;
import td.ui.control.BuyTileLook;
import td.ui.control.ControlFace;
import td.ui.control.HudToggleButton;
import td.ui.control.PaintedIcon;
import td.ui.control.TileCountdown;
import td.ui.control.TileTag;
import td.ui.paint.Hud;
import td.ui.paint.SpellTileMarks;
import td.ui.paint.TowerLooks;
import td.ui.render.SheetLine;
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
import javax.swing.Timer;

import java.awt.Color;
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
 * mark, its key on the chip and on the tag how many of its towers are ready; with none ready it is dimmed and counts
 * down to the first that is, and a spell the level has not opened yet or no tower is left to cast shows neither. The bar
 * is as wide as its tiles and hidden while it has none. It shows what the engine published and never reads the engine.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelSpellBar extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    /** The most slots a level can have: its two spells and one per tower type. */
    private static final int MOST_SLOTS = 2 + TowerFactory.Type.values().length;
    private static final int ICON_SIZE = Math.round(BuyTileLook.SIZE);
    /** How long a tile's border shows a press it could not take, or a cast the engine refused. */
    private static final int FLASH_MILLIS = 300;
    /** What a level's own spells wear, apart from every tower's colour. */
    private static final Color LEVEL_ACCENT = new Color(0xA05AE6);
    /** The spells only one fork of a tower casts, and that fork's look. */
    private static final Map<SpellLook, TowerLook> FORKS = Map.of(SpellLook.STORM_CLOUD, TowerLook.STORMCALLER,
            SpellLook.EFFIGY, TowerLook.HEXER);

    private final HudToggleButton[] tiles = new HudToggleButton[MOST_SLOTS];
    private final SpellLook[] looks = new SpellLook[MOST_SLOTS];
    private final boolean[] flashing = new boolean[MOST_SLOTS];
    private final Timer[] flashEnds = new Timer[MOST_SLOTS];
    private transient SpellBar shown = SpellBar.empty();
    private transient Consumer<SpellSource> onSpell = _ -> {
    };

    public PanelSpellBar() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setForeground(Hud.FOREGROUND);
        int side = Math.round(BuyTileLook.SIZE);
        Dimension size = new Dimension(side, side + BuyTileLook.tagOverhang());
        for (int i = 0; i < MOST_SLOTS; i++) {
            HudToggleButton tile = new HudToggleButton();
            int slot = i;
            tile.addActionListener(_ -> this.pressed(slot));
            tile.setPreferredSize(size);
            tile.setMinimumSize(size);
            tile.setVisible(false);
            Timer flashEnd = new Timer(FLASH_MILLIS, _ -> this.endFlash(slot));
            flashEnd.setRepeats(false);
            this.flashEnds[i] = flashEnd;
            GridBagConstraints at = new GridBagConstraints();
            at.gridx = i;
            at.gridy = 0;
            at.insets = new Insets(0, i == 0 ? 0 : PanelToolbar.TILE_GAP, 0, 0);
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

    /** Shows {@code bar}, flashing a tile whose cast the engine refused since; a bar already shown changes nothing. */
    public void show(SpellBar bar) {
        if (bar == this.shown) {
            return;
        }
        List<SpellBar.Slot> slots = bar.slots();
        List<SpellBar.Slot> before = this.shown.slots();
        boolean sized = slots.size() != before.size();
        this.shown = bar;
        for (int i = 0; i < slots.size() && i < before.size(); i++) {
            if (slots.get(i).source().equals(before.get(i).source())
                    && slots.get(i).refusals() > before.get(i).refusals()) {
                this.startFlash(i);
            }
        }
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

    /** Flashes {@code source}'s tile, for a press it could not take. */
    public void flash(SpellSource source) {
        List<SpellBar.Slot> slots = this.shown.slots();
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).source().equals(source)) {
                this.startFlash(i);
                this.showSlot(i, slots.get(i));
            }
        }
    }

    private void startFlash(int i) {
        this.flashing[i] = true;
        this.flashEnds[i].restart();
    }

    private void endFlash(int i) {
        this.flashing[i] = false;
        if (i < this.shown.slots().size()) {
            this.showSlot(i, this.shown.slots().get(i));
        }
    }

    private void showSlot(int i, SpellBar.Slot slot) {
        HudToggleButton tile = this.tiles[i];
        SpellLook look = slot.offering().map(offer -> SpellTermLooks.of(offer.spell())).orElse(SpellLook.UNMARKED);
        if (look != this.looks[i] || tile.getIcon() == null) {
            this.looks[i] = look;
            tile.setIcon(new PaintedIcon(ICON_SIZE, ICON_SIZE, g2 -> SpellTileMarks.paint(g2, look, ICON_SIZE)));
        }
        ControlFace face = ControlFace.tile(this.flashing[i] ? Hud.SHORT : accentOf(slot.source(), look))
                .withChip(String.valueOf(slot.source().key())).withDimmed(slot.state() != SpellBar.State.READY);
        tile.setFace(switch (slot.state()) {
            case READY -> face.withTag(TileTag.ofCount(slot.ready()));
            case WAITING -> slot.untilReady().map(wait -> face.withCountdown(countdownOf(wait)))
                    .orElseGet(() -> face.withTag(TileTag.ofCount(0)));
            case LOCKED, EMPTY -> face;
        });
    }

    private static TileCountdown countdownOf(SpellBar.Wait wait) {
        return new TileCountdown(wait.seconds(), wait.share());
    }

    /**
     * The colour of who casts {@code spell}: a level's own violet, or the look of the tower, a Burst's fork where the
     * spell is one fork's.
     */
    private static Color accentOf(SpellSource source, SpellLook spell) {
        return switch (source) {
            case SpellSource.OfLevel _ -> LEVEL_ACCENT;
            case SpellSource.OfTower tower -> TowerLooks.color(FORKS.getOrDefault(spell,
                    TowerBodyLooks.lookFor(tower.type())));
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
        List<SheetLine> locked = shownSlot.opensWith().stream().<SheetLine>mapToObj(round -> SheetLine.Sentence.of(
                TermText.of("locked until round " + round).asSentence())).toList();
        return shownSlot.offering().map(offer -> new SheetTooltip(TooltipKey.of("spell", shownSlot.source().word()),
                TermSheets.of(offer.spell(), offer.spell().describe(), locked)));
    }
}
