package td.ui.sheet;

import td.ui.paint.TermIconPainter;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * Where a row of key figures puts each: the first at the left edge, the last up to the right one, the same room between
 * every two. Pure.
 *
 * @param cells one box per figure, in their order, relative to the row's top left
 */
record KeyFigureLayout(List<Rectangle> cells) {

    KeyFigureLayout {
        cells = cells.stream().map(Rectangle::new).toList();
    }

    /** Figures {@code widths} px wide, in {@code width} px. */
    static KeyFigureLayout of(List<Integer> widths, int width) {
        int spare = width - widths.stream().mapToInt(Integer::intValue).sum();
        int between = Math.max(0, spare / Math.max(1, widths.size() - 1));
        List<Rectangle> cells = new ArrayList<>();
        int x = 0;
        for (int needed : widths) {
            cells.add(new Rectangle(x, 0, needed, TermIconPainter.ROW));
            x += needed + between;
        }
        return new KeyFigureLayout(cells);
    }

    Rectangle cell(int index) {
        return new Rectangle(this.cells.get(index));
    }

    /** The figure under {@code (x, y)}, relative to the row's top left; empty between figures. */
    OptionalInt figureAt(int x, int y) {
        return IntStream.range(0, this.cells.size()).filter(i -> this.cells.get(i).contains(x, y)).findFirst();
    }
}
