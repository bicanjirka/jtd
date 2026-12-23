package td.ui.sheet;

import td.ui.paint.TermIconPainter;
import td.ui.render.SheetLine.BandGroup;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * Where a band of groups puts each group's caption and each of its terms: a face with its title, in columns as many as
 * the group's width holds, a title too long for one taking the next ones too; or faces alone, side by side. Pure.
 *
 * @param captions one box per group, the line its caption and hairline stand on
 * @param cells    one box per term, group after group, relative to the band's top left
 */
record TermBandLayout(List<Rectangle> captions, List<Rectangle> cells, int height) {

    /** How high a caption's line is. */
    static final int CAPTION = 17;
    /** Between a face and its title. */
    static final int TITLE_GAP = 5;
    static final int COLUMN_GAP = 6;
    static final int LINE_GAP = 4;
    /** Between two faces with no titles. */
    static final int FACE_GAP = 3;
    /** The narrowest column of titles: two of them fill a tooltip. */
    static final int LEAST_COLUMN = 100;

    /** What a group's terms stand as: faces with titles beside them, faces alone, or faces with a label under each. */
    enum Stand {
        NAMED,
        BARE,
        LABELLED
    }

    /**
     * A group to place.
     *
     * @param parts  how many of the band's parts it takes
     * @param titles how wide each term's title is, in px; 0 where none stands beside its face
     */
    record Shape(boolean captioned, int parts, Stand stand, List<Integer> titles) {
    }

    TermBandLayout {
        captions = captions.stream().map(Rectangle::new).toList();
        cells = cells.stream().map(Rectangle::new).toList();
    }

    /** {@code groups} beside each other in {@code width} px, each keeping the room of one line when it holds nothing. */
    static TermBandLayout of(List<Shape> groups, int width) {
        int part = (width - (BandGroup.PARTS - 1) * COLUMN_GAP) / BandGroup.PARTS;
        List<Rectangle> captions = new ArrayList<>();
        List<Rectangle> cells = new ArrayList<>();
        int height = 0;
        int from = 0;
        for (Shape group : groups) {
            int left = from * (part + COLUMN_GAP);
            from += group.parts();
            int room = (from == BandGroup.PARTS ? width : from * (part + COLUMN_GAP) - COLUMN_GAP) - left;
            int top = group.captioned() ? CAPTION : 0;
            captions.add(new Rectangle(left, 0, room, top));
            int label = group.stand() == Stand.LABELLED ? TermIconPainter.LABEL : 0;
            List<Rectangle> own = group.stand() == Stand.NAMED ? named(group.titles(), room)
                    : bare(group.titles().size(), room, label);
            own.forEach(cell -> cell.translate(left, top));
            cells.addAll(own);
            int line = group.stand() == Stand.NAMED ? TermIconPainter.GROUP : TermIconPainter.ROW;
            height = Math.max(height, own.stream().mapToInt(cell -> cell.y + cell.height).max().orElse(top + line) + label);
        }
        return new TermBandLayout(captions, cells, height);
    }

    private static List<Rectangle> named(List<Integer> titles, int width) {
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
            cells.add(new Rectangle(at * step, line * (TermIconPainter.GROUP + LINE_GAP), span * step - COLUMN_GAP,
                    TermIconPainter.GROUP));
            at += span;
        }
        return cells;
    }

    private static List<Rectangle> bare(int count, int width, int label) {
        int step = TermIconPainter.ROW + FACE_GAP;
        int perLine = Math.max(1, (width + FACE_GAP) / step);
        return IntStream.range(0, count).mapToObj(i -> new Rectangle(i % perLine * step, i / perLine * (step + label),
                TermIconPainter.ROW, TermIconPainter.ROW)).toList();
    }

    Rectangle caption(int group) {
        return new Rectangle(this.captions.get(group));
    }

    Rectangle cell(int index) {
        return new Rectangle(this.cells.get(index));
    }

    /** The term under {@code (x, y)}, relative to the band's top left; empty on a caption and between terms. */
    OptionalInt termAt(int x, int y) {
        return IntStream.range(0, this.cells.size()).filter(i -> this.cells.get(i).contains(x, y)).findFirst();
    }
}
