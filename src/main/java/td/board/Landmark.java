package td.board;

/**
 * One thing that stands or lies on a level's board, as data: its kind and the cells it takes, a block of them from
 * {@code x, y} on. No tower is built on a cell of it; how it looks is its place's. A cell beyond the board's edge takes
 * nothing from the board: there it is skyline.
 */
public record Landmark(LandmarkKind kind, int x, int y, int wide, int tall) {

    public Landmark {
        if (wide < 1 || tall < 1) {
            throw new IllegalArgumentException("A landmark takes at least 1 cell, not " + wide + " by " + tall);
        }
    }

    /** One of {@code kind} on the cell {@code x, y}. */
    public static Landmark at(LandmarkKind kind, int x, int y) {
        return new Landmark(kind, x, y, 1, 1);
    }

    /** This from its cell on over {@code wide} by {@code tall} cells. */
    public Landmark over(int wide, int tall) {
        return new Landmark(this.kind, this.x, this.y, wide, tall);
    }

    /** Whether the cell {@code cellX, cellY} is one of its own. */
    public boolean takes(int cellX, int cellY) {
        return cellX >= this.x && cellX < this.x + this.wide && cellY >= this.y && cellY < this.y + this.tall;
    }
}
