package td.ui.hud;

import td.economy.EconomyListener;
import td.economy.EconomyState;
import td.economy.Refund;
import td.economy.SellRefund;
import td.term.TermText;
import td.tower.Tower;
import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.render.TowerSheet;
import td.ui.sheet.ConfirmPopup;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.RulesSheetText;
import td.ui.sheet.SheetPane;
import td.ui.sheet.TooltipLayer;
import td.ui.sheet.TowerSheetText;
import td.ui.upgrade.PanelUpgradeTree;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.Document;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.Serial;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The text pane under the tower toolbar: the selected tower's status and a sell button, the selected
 * enemy's sheet, the sheet of the tower being placed, plain text, or how the game is played while nothing
 * is selected. Each replaces the other, and shows from its top. Only a click changes it; a hover opens a
 * tooltip instead. Buying upgrades happens on {@link PanelUpgradeTree}.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelTowerInfo extends JPanel implements EconomyListener {

    private static final InfoSheet NO_SHEET = new InfoSheet(List.of());
    private static final InfoSheet RULES = RulesSheetText.sheet();
    /** Before the pane is laid out, the width the side panel gives it. */
    private static final int FALLBACK_TEXT_WIDTH = 170;
    private static final int MARGIN_X = 8;
    private static final int MARGIN_Y = 6;

    @Serial
    private static final long serialVersionUID = 1L;

    private final GlyphPainter glyphRenderer = new GlyphPainter();
    private final SheetPane sheetPane = new SheetPane();
    private final HudButton sellButton = new HudButton("Sell");

    private GameWorld context;
    private Tower selectedTower;
    private String lastText;
    private InfoSheet lastSheet = NO_SHEET;
    private int sheetWidth = 0;
    private boolean levelEnded = false;
    private Runnable onDeselected = () -> {
    };
    private TooltipLayer tooltips;

    public PanelTowerInfo() {
        this.layOut();
    }

    /** The loaded level's colour, in which a tower's XP fills. */
    void setVoice(Color voice) {
        this.glyphRenderer.setVoice(voice);
        this.sheetPane.repaint();
    }

    /** The layer whose tooltips this pane's mentions and icons open. */
    public void setTooltips(TooltipLayer layer) {
        this.tooltips = layer;
        layer.watch(this.sheetPane);
        layer.watchButton(this.sellButton, () -> Optional.ofNullable(this.selectedTower)
                .map(tower -> new SheetTooltip(TooltipKey.of("tower", "sell"), sellTooltip(tower.sellRefund().isFull()))));
    }

    /** "Sell for $120", or "Sell for $120 (full price)" for a tower no wave has run with, which sells for all it cost. */
    private static String sellText(Refund refund) {
        return "Sell for $" + refund.total() + (refund.isFull() ? " (full price)" : "");
    }

    private static InfoSheet sellTooltip(boolean inFull) {
        String why = inFull ? "No round has run with this tower yet, so selling it gives back all it cost."
                : "Selling gives back " + Math.round(SellRefund.SHARE * 100)
                        + "% of what a round has used, and all of what was bought since the last round ran.";
        return new InfoSheet(List.of(
                new SheetLine.Title(SheetLine.Glyph.CASH, Palette.TERM_STATUS_CASH, "Sell", ""),
                new SheetLine.Prose(TermText.of(why))));
    }

    public void setTower(Tower t) {
        this.selectedTower = t;
        this.updateSellButton();
        if (t != null) {
            this.replaceSheet(TowerSheetText.status(t.inspect()));
        }
    }

    public boolean hasSelectedTower() {
        return this.selectedTower != null;
    }

    public void setExternalText(String s) {
        this.closeTooltips();
        this.sellButton.setVisible(false);
        this.setText(s);
    }

    /** An enemy's or a shop tower's sheet, in place of any tower status. */
    public void showSheet(InfoSheet sheet) {
        this.sellButton.setVisible(false);
        this.replaceSheet(sheet);
    }

    InfoSheet shownSheet() {
        return this.lastSheet;
    }

    /** The document the sheet is shown in: a sheet written over the one shown keeps it. */
    Document sheetDocument() {
        return this.sheetPane.getDocument();
    }

    /** Skips an identical sheet, as {@link #setText} does. */
    private void replaceSheet(InfoSheet sheet) {
        if (sheet.equals(this.lastSheet)) {
            return;
        }
        boolean another = this.lastSheet.lines().isEmpty() || sheet.lines().isEmpty()
                || !this.lastSheet.lines().getFirst().equals(sheet.lines().getFirst());
        this.lastSheet = sheet;
        this.lastText = null;
        if (another) {
            this.closeTooltips();
        }
        this.layOutSheet();
        if (!another && this.tooltips != null) {
            this.tooltips.sheetChanged(this.sheetPane, sheet);
        }
    }

    /**
     * Values align to the pane's current width, so a scrollbar coming or going, which changes that
     * width, lays the sheet out again.
     */
    private void layOutSheet() {
        this.sheetWidth = this.textWidth();
        this.sheetPane.show(this.lastSheet, this.glyphRenderer, this.sheetWidth);
    }

    private void closeTooltips() {
        if (this.tooltips != null) {
            this.tooltips.closeAll();
        }
    }

    private void textPaneResized() {
        if (!this.lastSheet.equals(NO_SHEET) && this.textWidth() != this.sheetWidth) {
            this.layOutSheet();
        }
    }

    private int textWidth() {
        int width = this.sheetPane.getWidth() - this.sheetPane.getInsets().left - this.sheetPane.getInsets().right;
        return width > 0 ? width : FALLBACK_TEXT_WIDTH;
    }

    public void onDeselected(Runnable listener) {
        this.onDeselected = listener;
    }

    /** After a level ends, a selected tower's stats stay visible but selling is disabled. */
    public void setLevelEnded(boolean ended) {
        this.levelEnded = ended;
        this.updateSellButton();
    }

    private void updateSellButton() {
        this.sellButton.setVisible(this.selectedTower != null);
        if (this.selectedTower != null) {
            this.sellButton.setEnabled(!this.levelEnded);
            this.sellButton.setText(sellText(this.selectedTower.sellRefund()));
        }
    }

    /**
     * The selected tower's sheet, built with the frame; shown only while that tower is still selected.
     */
    public void showTowerSheet(TowerSheet sheet) {
        if (this.selectedTower != null && sheet.x() == this.selectedTower.getX()
                && sheet.y() == this.selectedTower.getY()) {
            this.replaceSheet(sheet.sheet());
        }
    }

    /**
     * Skips identical text, since resetting a {@code JTextPane} moves its caret and scroll.
     */
    private void setText(String s) {
        if (Objects.equals(s, this.lastText)) {
            return;
        }
        this.lastText = s;
        this.lastSheet = NO_SHEET;
        this.replaceText(s);
    }

    /**
     * A fresh document, so no style of a previous sheet carries over, read from the top: resetting
     * the text otherwise leaves the caret, and the scroll, at the end.
     */
    private void replaceText(String text) {
        this.sheetPane.setStyledDocument(new DefaultStyledDocument());
        this.sheetPane.setText(text);
        this.sheetPane.setCaretPosition(0);
    }

    /** Lets go of the tower, and shows how the game is played until something else is to be shown. */
    public void unselectTower() {
        this.selectedTower = null;
        this.updateSellButton();
        this.closeTooltips();
        this.replaceSheet(RULES);
    }

    public void setGameWorld(GameWorld context) {
        this.context = context;
        this.context.economy().addEconomyListener(this);
    }

    /** Sells the selected tower as a click on Sell does, while Sell shows and is enabled. */
    public void sellSelected() {
        if (this.sellButton.isVisible() && this.sellButton.isEnabled()) {
            this.sellCurrentTower();
        }
    }

    private void sellCurrentTower() {
        if (this.selectedTower != null) {
            this.context.towers().sell(this.selectedTower);
            this.unselectTower();
            this.onDeselected.run();
        }
    }

    /** May run on the game-loop thread. The sheet itself comes with the frame, with what only a live tower shows. */
    public void economyChanged(EconomyState state) {
        SwingUtilities.invokeLater(this::updateSellButton);
    }

    /** The sheet in a borderless scroll pane filling the panel, and the Sell button under it. */
    private void layOut() {
        this.setLayout(new GridBagLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setBorder(HudControls.panelBorder("Info"));
        this.setForeground(Hud.FOREGROUND);
        this.setMaximumSize(new Dimension(200, Integer.MAX_VALUE));
        this.setMinimumSize(new Dimension(200, 150));
        this.setPreferredSize(new Dimension(200, 300));

        JScrollPane scroll = new JScrollPane(this.sheetPane);
        scroll.setBackground(Hud.BACKGROUND);
        scroll.setBorder(null);
        scroll.setForeground(Hud.FOREGROUND);
        this.sheetPane.setBackground(Hud.BACKGROUND);
        this.sheetPane.setBorder(new EmptyBorder(MARGIN_Y, MARGIN_X, MARGIN_Y, MARGIN_X));
        this.sheetPane.setForeground(Hud.FOREGROUND);
        this.sheetPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent evt) {
                PanelTowerInfo.this.textPaneResized();
            }
        });
        GridBagConstraints fill = new GridBagConstraints();
        fill.gridx = 0;
        fill.gridy = 0;
        fill.fill = GridBagConstraints.BOTH;
        fill.weightx = 0.01;
        fill.weighty = 0.01;
        this.add(scroll, fill);

        this.sellButton.setForeground(ConfirmPopup.IRREVERSIBLE);
        this.sellButton.setFace(ControlFace.button().withChip(GameKey.SELL.chip()));
        this.sellButton.addActionListener(_ -> this.sellCurrentTower());
        GridBagConstraints sell = row(1);
        sell.insets = new Insets(0, MARGIN_X, MARGIN_Y, MARGIN_X);
        this.add(this.sellButton, sell);
    }

    /** A full-width row under the sheet. */
    private static GridBagConstraints row(int gridy) {
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = gridy;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.anchor = GridBagConstraints.WEST;
        row.weightx = 0.01;
        return row;
    }

}
