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
import td.ui.paint.TowerMarks;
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
import java.awt.Graphics2D;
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
 * down to the first that is, and a spell the level has not opened yet shows neither. The place of a spell no tower casts
 * is kept by the grey silhouette of the tower that would, where there is room for it. The bar is as wide as its tiles and
 * hidden while it has none. It shows what the engine published and never reads the engine.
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
    /** The border and the silhouette of a place no tower fills: fainter than any spell that waits. */
    private static final Color VACANT_GREY = Hud.BORDER_DISABLED;
    /** The spells only one fork of a tower casts, and that fork's look. */
    private static final Map<SpellLook, TowerLook> FORKS = Map.of(SpellLook.STORM_CLOUD, TowerLook.STORMCALLER,
            SpellLook.EFFIGY, TowerLook.HEXER);

    private final HudToggleButton[] tiles = new HudToggleButton[MOST_SLOTS];
    private final transient TileMark[] marks = new TileMark[MOST_SLOTS];
    private final boolean[] flashing = new boolean[MOST_SLOTS];
    private final Timer[] flashEnds = new Timer[MOST_SLOTS];
    private transient SpellBar shown = SpellBar.empty();
    private boolean roomForVacant = true;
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
        this.shown = bar;
        for (int i = 0; i < slots.size() && i < before.size(); i++) {
            if (slots.get(i).source().equals(before.get(i).source())
                    && slots.get(i).refusals() > before.get(i).refusals()) {
                this.startFlash(i);
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            this.showSlot(i, slots.get(i));
        }
        this.showTiles();
        repaint();
    }

    /** How wide the bar is with every place kept. */
    int wholeWidth() {
        int tiles = this.shown.slots().size();
        return tiles == 0 ? 0 : tiles * (ICON_SIZE + PanelToolbar.TILE_GAP) - PanelToolbar.TILE_GAP;
    }

    /** Whether there is room for the places no tower fills; without it only the spells there are stand in the bar. */
    void keepVacant(boolean room) {
        if (room != this.roomForVacant) {
            this.roomForVacant = room;
            this.showTiles();
        }
    }

    private void showTiles() {
        List<SpellBar.Slot> slots = this.shown.slots();
        boolean changed = isVisible() == slots.isEmpty();
        for (int i = 0; i < MOST_SLOTS; i++) {
            boolean stands = i < slots.size() && (this.roomForVacant || slots.get(i).state() != SpellBar.State.EMPTY);
            changed |= this.tiles[i].isVisible() != stands;
            this.tiles[i].setVisible(stands);
        }
        setVisible(!slots.isEmpty());
        if (changed) {
            // Swing lays out again by itself only for what appears, not for what goes.
            revalidate();
        }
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
        TileMark mark = markOf(slot);
        if (!mark.equals(this.marks[i])) {
            this.marks[i] = mark;
            tile.setIcon(new PaintedIcon(ICON_SIZE, ICON_SIZE, mark::paint));
        }
        ControlFace face = ControlFace.tile(this.flashing[i] ? Hud.SHORT : mark.accent())
                .withChip(String.valueOf(slot.source().key())).withDimmed(slot.state() != SpellBar.State.READY);
        tile.setFace(switch (slot.state()) {
            case READY -> face.withTag(slot.endless() ? TileTag.endless() : TileTag.ofCount(slot.ready()));
            case WAITING -> slot.untilReady().map(wait -> face.withCountdown(countdownOf(wait)))
                    .orElseGet(() -> face.withTag(TileTag.ofCount(0)));
            case LOCKED, EMPTY -> face;
        });
    }

    private static TileCountdown countdownOf(SpellBar.Wait wait) {
        return new TileCountdown(wait.seconds(), wait.share());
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
                TermSheets.of(offer.spell(), offer.spell().describe(), locked))).or(() -> vacantTooltip(shownSlot.source()));
    }

    private static Optional<SheetTooltip> vacantTooltip(SpellSource source) {
        return switch (source) {
            case SpellSource.OfLevel _ -> Optional.empty();
            case SpellSource.OfTower tower -> {
                String name = tower.type().displayName();
                yield Optional.of(NamedTooltip.of(name + " spell", "No " + name + " on the board has a spell. "
                        + "It is bought among the tower's upgrades."));
            }
        };
    }

    private static TileMark markOf(SpellBar.Slot slot) {
        Optional<SpellLook> spell = slot.offering().map(offer -> SpellTermLooks.of(offer.spell()));
        return switch (slot.source()) {
            case SpellSource.OfLevel _ -> new OfSpell(spell.orElse(SpellLook.UNMARKED), LEVEL_ACCENT);
            case SpellSource.OfTower tower -> {
                TowerLook caster = TowerBodyLooks.lookFor(tower.type());
                yield spell.<TileMark>map(look -> new OfSpell(look, TowerLooks.color(FORKS.getOrDefault(look, caster))))
                        .orElseGet(() -> new Vacant(caster));
            }
        };
    }

    /** What a tile pictures, and the colour of its border. */
    private sealed interface TileMark {

        Color accent();

        void paint(Graphics2D g2);
    }

    /** A spell's mark, bordered in the colour of who casts it: a level's own violet, or its tower's, a fork's for a fork's. */
    private record OfSpell(SpellLook look, Color accent) implements TileMark {

        @Override
        public void paint(Graphics2D g2) {
            SpellTileMarks.paint(g2, this.look, ICON_SIZE);
        }
    }

    /** The place of a spell no tower casts: the silhouette of the tower that would. */
    private record Vacant(TowerLook caster) implements TileMark {

        @Override
        public Color accent() {
            return VACANT_GREY;
        }

        @Override
        public void paint(Graphics2D g2) {
            TowerMarks.paintSilhouette(g2, this.caster, VACANT_GREY, ICON_SIZE);
        }
    }
}
