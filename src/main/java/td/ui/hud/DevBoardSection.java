package td.ui.hud;

import td.dev.CellReadout;
import td.ui.control.HudToggleButton;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;

import java.awt.event.KeyEvent;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.PanelParts.label;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.toggle;

/** The dev panel's Board section: the cell grid, the cell under the pointer and the one last clicked. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevBoardSection implements CellReadout {

    private static final String NOWHERE = "–";

    private final HudToggleButton cellGridToggle = toggle("Cell grid");
    private final JLabel cells = label("");
    private final JComponent component;

    private String pointed = NOWHERE;
    private String clicked = NOWHERE;
    private Runnable onCellGrid = () -> {
    };

    DevBoardSection(DevShortcuts shortcuts) {
        this.cellGridToggle.addActionListener(_ -> this.onCellGrid.run());
        this.cells.setForeground(PanelParts.MUTED);
        this.showCells();
        this.component = row(this.cellGridToggle, this.cells);

        shortcuts.bind("Board", alt(KeyEvent.VK_G), "cell grid", this.cellGridToggle);
    }

    JComponent component() {
        return this.component;
    }

    /** Called as the cell grid is switched on or off. */
    void onCellGrid(Runnable listener) {
        this.onCellGrid = listener;
    }

    boolean isCellGridOn() {
        return this.cellGridToggle.isSelected();
    }

    private void showCells() {
        this.cells.setText("Pointer " + this.pointed + " · Clicked " + this.clicked);
    }

    @Override
    public void showPointerCell(int cellX, int cellY) {
        this.pointed = cellX + ", " + cellY;
        this.showCells();
    }

    @Override
    public void clearPointerCell() {
        this.pointed = NOWHERE;
        this.showCells();
    }

    @Override
    public void showClickedCell(int cellX, int cellY) {
        this.clicked = cellX + ", " + cellY;
        this.showCells();
    }
}
