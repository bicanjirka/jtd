package td.ui.tower;

import td.cell.CellHighlight;
import td.tower.Tower;

import java.util.List;
import java.util.Optional;

/**
 * The cell of the tower the player has selected, read once from the highlight a frame is built with.
 *
 * @param made   whether a tower is selected at all
 * @param boardX the selected cell's left edge, in board pixels
 * @param boardY the selected cell's top edge, in board pixels
 */
public record TowerSelection(boolean made, int boardX, int boardY) {

    private static final TowerSelection NONE = new TowerSelection(false, 0, 0);

    static TowerSelection none() {
        return NONE;
    }

    /** What {@code highlight} selects on a board of {@code scale} pixels a cell; none unless it is the selection outline. */
    public static TowerSelection of(CellHighlight highlight, int scale) {
        return highlight.kind() == CellHighlight.Kind.SELECT
                ? new TowerSelection(true, highlight.cellX() * scale, highlight.cellY() * scale) : NONE;
    }

    /** Whether {@code tower} stands on the selected cell. */
    boolean isOn(Tower tower) {
        return this.made && tower.getBoardX() == this.boardX && tower.getBoardY() == this.boardY;
    }

    /** The selected tower among {@code towers}, if one stands on the selected cell. */
    public Optional<Tower> among(List<Tower> towers) {
        if (!this.made) {
            return Optional.empty();
        }
        for (Tower tower : towers) {
            if (this.isOn(tower)) {
                return Optional.of(tower);
            }
        }
        return Optional.empty();
    }
}
