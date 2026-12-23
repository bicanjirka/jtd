package td.ui.sheet;

import td.ui.paint.TermIconPainter;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * Where a group of terms puts its caption and each term, a face and its title, in columns as many as the width holds;
 * a title too long for one column takes the next ones too. Pure.
 *
 * @param cells one box per term, in their order, relative to the group's top left
 */
record TermGroupLayout(List<Rectangle> cells) {

    /** How high the caption's line is. */
    static final int CAPTION = 17;
    /** Between a face and its title. */
    static final int TITLE_GAP = 5;
    static final int COLUMN_GAP = 6;
    static final int LINE_GAP = 4;
    /** The narrowest column: two of them fill a tooltip. */
    static final int LEAST_COLUMN = 100;

    TermGroupLayout {
        cells = cells.stream().map(Rectangle::new).toList();
    }

    /** Terms whose titles are {@code titles} px wide, in {@code width} px. */
    static TermGroupLayout of(List<Integer> titles, int width) {
        int columns = Math.max(1, (width + COLUMN_GAP) / (LEAST_COLUMN + COLUMN_GAP));
        int column = (width - (columns - 1) * COLUMN_GAP) / columns;
        int step = column + COLUMN_GAP;
        List<Rectangle> cells = new ArrayList<>();
        int at = 0;
        int line = 0;
        for (int title : titles) {
            int needs = TermIconPainter.GROUP + TITLE_GAP + title;
            int span = Math.min(columns, Math.ceilDiv(needs + COLUMN_GAP, step));
            if (at + span > columns) {
                at = 0;
                line++;
            }
            cells.add(new Rectangle(at * step, CAPTION + line * (TermIconPainter.GROUP + LINE_GAP),
                    span * step - COLUMN_GAP, TermIconPainter.GROUP));
            at += span;
        }
        return new TermGroupLayout(cells);
    }

    int height() {
        return this.cells.stream().mapToInt(cell -> cell.y + cell.height).max().orElse(CAPTION);
    }

    Rectangle cell(int index) {
        return new Rectangle(this.cells.get(index));
    }

    /** The term under {@code (x, y)}, relative to the group's top left; empty on the caption and between terms. */
    OptionalInt termAt(int x, int y) {
        return IntStream.range(0, this.cells.size()).filter(i -> this.cells.get(i).contains(x, y)).findFirst();
    }
}
