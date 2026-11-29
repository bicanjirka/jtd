package td.path;

/**
 * A grid-cell coordinate, for authoring and cell sets; pixel positions are {@link Vec2}. Not
 * bounded to the board: corners may sit off-screen so enemies walk in.
 */
public record Point(int x, int y) {

    /** This cell's centre in board pixels, on a board of {@code scale} pixels a cell. */
    public Vec2 centre(int scale) {
        return new Vec2((this.x + 0.5) * scale, (this.y + 0.5) * scale);
    }
}
