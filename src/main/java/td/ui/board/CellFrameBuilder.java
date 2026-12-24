package td.ui.board;

import td.cell.Cell;
import td.cell.CellGrid;
import td.cell.CellHighlight;
import td.economy.EconomyLedger;
import td.ui.render.AimDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.CellDraw;
import td.ui.render.CellGridDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.SpellLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Describes the placement or selection highlight on its cell, and the dev panel's cell grid. */
final class CellFrameBuilder {

    /** How long the arms of the cross over a refused cell are, in cells. */
    private static final float CROSS_CELLS = 0.36f;

    private CellFrameBuilder() {
    }

    /**
     * {@code null} when nothing is highlighted, or the highlight names a cell of a grid since replaced.
     * {@code economy} decides whether a placement hover is affordable.
     */
    static CellDraw build(CellHighlight highlight, CellGrid grid, EconomyLedger economy) {
        if (highlight.kind() == CellHighlight.Kind.NONE || !grid.contains(highlight.cellX(), highlight.cellY())) {
            return null;
        }
        Cell cell = grid.at(highlight.cellX(), highlight.cellY());
        return new CellDraw(cell.getX(), cell.getY(), highlight.kind(), cell.buildable(), highlight.rangeCells(),
                economy.canPay(highlight.price()));
    }

    /** The cross over a cell where no tower can stand, as an aim that casts nothing shows it, over what stands there. */
    static List<PlacedDraw> refusal(CellDraw cell, int scale) {
        if (cell.highlight() != CellHighlight.Kind.PLACE || Placing.of(cell) != Placing.BLOCKED) {
            return List.of();
        }
        float x = cell.x() + scale / 2f;
        float y = cell.y() + scale / 2f;
        AimSignDraw cross = new AimSignDraw(SpellLook.UNMARKED,
                List.of(new AimDraw.Cross(new AimDraw.Circle(x, y, scale * CROSS_CELLS))));
        return List.of(PlacedDraw.of(cross, y));
    }

    /** The dev panel's cell grid while it is {@code shown}: blocked means unbuildable with no tower on it. */
    static Optional<CellGridDraw> grid(CellGrid cells, boolean shown) {
        if (!shown) {
            return Optional.empty();
        }
        List<CellGridDraw.BlockedCell> blocked = new ArrayList<>();
        for (int x = 0; x < cells.width(); x++) {
            for (int y = 0; y < cells.height(); y++) {
                Cell cell = cells.at(x, y);
                if (!cell.buildable() && !cell.hasTower()) {
                    blocked.add(new CellGridDraw.BlockedCell(cell.getX(), cell.getY()));
                }
            }
        }
        return Optional.of(new CellGridDraw(blocked));
    }
}
