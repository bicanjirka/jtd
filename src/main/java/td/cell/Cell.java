package td.cell;

import td.tower.Tower;

import java.util.Optional;

/**
 * One board square: pixel position, buildability and occupying tower. The highlight is not the cell's:
 * it is one {@link CellHighlight} for the whole board.
 * <p>
 * A path covering the cell and a tower occupying it share one buildability flag, so selling calls
 * {@code unSetTower()} and then {@code setBuildable(true)}.
 * <p>
 * Owned by the EDT, where placement and selling arrive, and read by the game-loop thread when it builds a
 * frame, so its state is one immutable value behind one volatile, replaced whole.
 */
public final class Cell {

    private final int x;
    private final int y;
    private volatile Occupancy occupancy = Occupancy.OPEN;

    public Cell(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public boolean hasTower() {
        return this.occupancy.tower().isPresent();
    }

    public void unSetTower() {
        if (this.hasTower()) {
            this.occupancy = Occupancy.OPEN;
        }
    }

    public Optional<Tower> tower() {
        return this.occupancy.tower();
    }

    /** Does nothing on an unbuildable cell. */
    public void setTower(Tower tower) {
        if (this.buildable()) {
            this.occupancy = new Occupancy(false, Optional.of(tower));
        }
    }

    public boolean buildable() {
        return this.occupancy.buildable();
    }

    /** Top-left corner in board pixels, not the grid index. */
    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    /** Sets buildability directly, bypassing the tower check. */
    public void setBuildable(boolean buildable) {
        Occupancy now = this.occupancy;
        this.occupancy = new Occupancy(buildable, now.tower());
    }

    /** The stored {@code tower} is what reads return, so a read allocates nothing. */
    private record Occupancy(boolean buildable, Optional<Tower> tower) {

        static final Occupancy OPEN = new Occupancy(true, Optional.empty());
    }
}
