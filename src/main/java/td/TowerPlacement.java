package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardGeometry;
import td.cell.Cell;
import td.cell.CellGrid;
import td.cell.CellHighlight;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * Placement mode and the click highlight shared by placing and selecting. The grid is supplied,
 * since each level load replaces it. The highlight is published whole for the frame build to read.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class TowerPlacement {

    private static final Logger LOG = LoggerFactory.getLogger(TowerPlacement.class);

    private final GameWorld gameWorld;
    private final Supplier<CellGrid> cellGrid;

    private Optional<Placing> placing = Optional.empty();
    private volatile CellHighlight highlight = CellHighlight.none();

    public TowerPlacement(GameWorld gameWorld, Supplier<CellGrid> cellGrid) {
        this.gameWorld = gameWorld;
        this.cellGrid = cellGrid;
    }

    public boolean isPlacing() {
        return this.placing.isPresent();
    }

    public void start(TowerFactory.Type t, float r) {
        this.placing = Optional.of(new Placing(t, r, OptionalInt.empty()));
    }

    /**
     * Starts placing a tower a saved game held: the click that builds it charges today's price as any other, and the
     * tower is bought for {@code paid}, the price the saved game paid, or today's when the save kept none.
     */
    public void startRebuilding(TowerFactory.Type t, OptionalInt paid) {
        this.placing = Optional.of(new Placing(t, 0f, paid));
    }

    public void cancel() {
        this.placing = Optional.empty();
        this.unHighlightCell();
    }

    public void unSelectTower() {
        this.unHighlightCell();
    }

    /** Any thread: the highlighted cell as last published. */
    public CellHighlight highlight() {
        return this.highlight;
    }

    /** Drops the highlight if it is on the cell at grid ({@code x}, {@code y}), whose tower just went. */
    public void cellCleared(int x, int y) {
        if (this.highlight.isOn(x, y)) {
            this.unHighlightCell();
        }
    }

    /** Drops placement mode and the highlight, for use before a possibly smaller grid replaces the grid. */
    public void reset() {
        this.placing = Optional.empty();
        this.unHighlightCell();
    }

    private void unHighlightCell() {
        this.highlight = CellHighlight.none();
    }

    public void highlightCell(int boardX, int boardY) {
        BoardGeometry board = this.gameWorld.getBoard();
        if (board.containsPixel(boardX, boardY)) {
            int price = this.placing.map(p -> this.gameWorld.towers().priceOf(p.type())).orElse(0);
            float range = this.placing.map(Placing::range).orElse(0f);
            this.highlight = CellHighlight.place(board.cellX(boardX), board.cellY(boardY), range, price);
        } else {
            this.unHighlightCell();
        }
    }

    /**
     * A click while placing builds on a free cell, or selects the tower already there. Placing ends with it, unless
     * the cash was short: then placing goes on, so the click after the cash comes in builds.
     *
     * @return the tower selected by the click: the one on the clicked cell, or the one it built; else empty
     */
    public Optional<Tower> mouseClicked(int boardX, int boardY) {
        Optional<Placing> wasPlacing = this.placing;
        this.placing = Optional.empty();
        BoardGeometry board = this.gameWorld.getBoard();
        if (!board.containsPixel(boardX, boardY)) {
            return Optional.empty();
        }
        int cellX = board.cellX(boardX);
        int cellY = board.cellY(boardY);
        Cell cell = this.cellGrid.get().at(cellX, cellY);
        Optional<Tower> selected = cell.tower()
                .or(() -> wasPlacing.flatMap(placed -> this.build(placed, cell, cellX, cellY)));
        selected.ifPresent(_ -> this.highlight = CellHighlight.select(cellX, cellY));
        return selected;
    }

    /** Builds the tower being placed on a free cell, if the cash is there; short of it, placing goes on. */
    private Optional<Tower> build(Placing placed, Cell cell, int cellX, int cellY) {
        TowerFactory.Type type = placed.type();
        if (!cell.buildable()) {
            LOG.info("Tower placement rejected: cell ({},{}) is not buildable", cellX, cellY);
            return Optional.empty();
        }
        int price = this.gameWorld.towers().priceOf(type);
        if (!this.gameWorld.economy().doPay(price)) {
            LOG.info("Tower placement rejected: not enough credits for {} (need {}, have {})",
                    type, price, this.gameWorld.economy().getCredits());
            this.placing = Optional.of(placed);
            return Optional.empty();
        }
        Tower tower = TowerFactory.createTower(type, this.gameWorld, cellX, cellY, placed.paid().orElse(price));
        this.gameWorld.towers().add(tower);
        cell.setTower(tower);
        cell.setBuildable(false);
        LOG.info("Tower placed: {} at ({},{}), credits left={}", type, cellX, cellY, this.gameWorld.economy().getCredits());
        return Optional.of(tower);
    }

    /**
     * The tower being placed and its range, which only mean something together, and what a tower a saved game held
     * was bought for.
     */
    private record Placing(TowerFactory.Type type, float range, OptionalInt paid) {
    }
}
