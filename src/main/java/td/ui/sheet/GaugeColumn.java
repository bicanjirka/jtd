package td.ui.sheet;

/**
 * Where a gauge row puts its gauge: in a column from where a right column of stat rows starts to the line's end, so
 * every gauge of a sheet starts at one place; and how wide a gauge's cells are. Pure.
 *
 * @param left  where the gauge starts, from the line's start
 * @param width how wide the gauge may be
 */
record GaugeColumn(int left, int width) {

    /** The widest a cell is, when a gauge's cells fit at that width. */
    static final int CELL_MOST = 22;

    /** The column of a line {@code lineWidth} wide. */
    static GaugeColumn of(int lineWidth) {
        int left = Math.round(lineWidth / 2f + SheetDocumentWriter.COLUMN_GAP / 2f);
        return new GaugeColumn(left, Math.max(0, lineWidth - left));
    }

    /** How wide each of {@code count} cells is: {@link #CELL_MOST}, or narrower so that all of them fit. */
    int cell(int count) {
        return count <= 0 ? CELL_MOST : Math.max(1, Math.min(CELL_MOST, this.width / count));
    }

    /** How long a bar is that shows {@code share} of the most it could ever be. */
    int bar(float share) {
        return Math.round(this.width * Math.clamp(share, 0f, 1f));
    }
}
