package td.ui.hud;

import td.dev.CellReadout;
import td.dev.DevControls;
import td.ui.control.HudButton;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevParts.toggle;
import static td.ui.hud.DevParts.widthFollowsPanel;
import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Board row: the cell grid, the cell under the pointer and the one last clicked, the status line
 * every control answers on, whether the Sound row shows, and the help.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevBoardSection implements CellReadout {

    private final HudToggleButton cellGridToggle = toggle("Cell grid");
    private final HudToggleButton soundRowToggle = toggle("Sound row");
    private final JLabel pointerCell = label("");
    private final JLabel clickedCell = label("");
    private final JLabel status = label(" ");
    private final JComponent component;

    private long shownReport;
    private Consumer<Boolean> onCellGrid = _ -> {
    };
    private Consumer<Boolean> onSoundRow = _ -> {
    };
    private Consumer<String> onInfoText = _ -> {
    };

    DevBoardSection(DevShortcuts shortcuts) {
        this.cellGridToggle.addActionListener(_ -> this.onCellGrid.accept(this.cellGridToggle.isSelected()));
        this.soundRowToggle.addItemListener(_ -> this.onSoundRow.accept(this.soundRowToggle.isSelected()));
        widthFollowsPanel(this.status);
        this.pointerCell.setForeground(DevParts.MUTED);
        this.clickedCell.setForeground(DevParts.MUTED);
        this.clearPointerCell();
        this.clickedCell.setText("Clicked  -");
        HudButton help = button("? Help", () -> this.onInfoText.accept(DevHelpText.of(shortcuts)));
        this.status.setForeground(Hud.FOREGROUND);
        JPanel boardRow = new JPanel(new GridBagLayout());
        boardRow.setOpaque(false);
        boardRow.add(row(this.cellGridToggle, this.pointerCell, this.clickedCell));
        GridBagConstraints statusCell = new GridBagConstraints();
        statusCell.weightx = 1.0;
        statusCell.fill = GridBagConstraints.HORIZONTAL;
        statusCell.insets = new Insets(0, DevParts.CONTROL_GAP, 0, DevParts.CONTROL_GAP);
        boardRow.add(this.status, statusCell);
        boardRow.add(row(this.soundRowToggle), new GridBagConstraints());
        boardRow.add(help, new GridBagConstraints());
        this.component = boardRow;

        shortcuts.bind("Board", alt(KeyEvent.VK_G), "cell grid", this.cellGridToggle);
        shortcuts.bind("Board", altShift(KeyEvent.VK_O), "show or hide the Sound row", this.soundRowToggle);
        shortcuts.bind("Board", alt(KeyEvent.VK_H), "this help", help);
    }

    JComponent component() {
        return this.component;
    }

    /** Called with whether the cell grid should show. */
    void onCellGrid(Consumer<Boolean> listener) {
        this.onCellGrid = listener;
    }

    /** Called with whether the Sound row should show. */
    void onSoundRow(Consumer<Boolean> listener) {
        this.onSoundRow = listener;
    }

    /** Has the Sound row show, if it does not yet. */
    void showSoundRow() {
        this.soundRowToggle.setSelected(true);
    }

    /** Called with the help, for the info pane. */
    void onInfoText(Consumer<String> listener) {
        this.onInfoText = listener;
    }

    boolean isCellGridOn() {
        return this.cellGridToggle.isSelected();
    }

    void showMessage(String message) {
        this.status.setText(message);
    }

    /** Shows what a queued change turned out to do, once the game loop has run it. */
    void showReport(DevControls.Report report) {
        if (report.serial() == this.shownReport) {
            return;
        }
        this.shownReport = report.serial();
        this.showMessage(report.text());
    }

    @Override
    public void showPointerCell(int cellX, int cellY) {
        this.pointerCell.setText("Pointer  " + cellX + ", " + cellY);
    }

    @Override
    public void clearPointerCell() {
        this.pointerCell.setText("Pointer  -");
    }

    @Override
    public void showClickedCell(int cellX, int cellY) {
        this.clickedCell.setText("Clicked  " + cellX + ", " + cellY);
    }
}
