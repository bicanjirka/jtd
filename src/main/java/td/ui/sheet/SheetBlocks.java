package td.ui.sheet;

import td.ui.paint.Hud;
import td.ui.render.SheetLine;
import td.ui.sheet.InfoSheetDocument.Pen;

import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Which lines of a sheet share columns: its stat rows, two beside each other on a wide pane, their glosses aligned on a narrow one. */
final class SheetBlocks {

    /** The least text width that splits a run of stat rows into two columns; a tooltip is narrower. */
    static final int TWO_COLUMN_WIDTH = 360;
    /** The least room between a label and its value where glosses have a column. */
    private static final int LEAST_VALUE_GAP = 6;

    private SheetBlocks() {
    }

    /** {@code lines} as the blocks they are written in. */
    static List<Block> of(List<SheetLine> lines, Pen pen) {
        return pen.width() >= TWO_COLUMN_WIDTH ? wideBlocksOf(lines) : narrowBlocksOf(lines, pen);
    }

    /** One block per line, the stat rows of each run with their glosses in a column of their own where it has the room. */
    private static List<Block> narrowBlocksOf(List<SheetLine> lines, Pen pen) {
        List<Block> blocks = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            int end = i + 1;
            while (!isGap(lines.get(i)) && end < lines.size() && (isGap(lines.get(end)) || lines.get(end).statRow().isPresent())) {
                end++;
            }
            List<SheetLine> run = lines.subList(i, end);
            int gloss = glossColumn(run.stream().flatMap(line -> line.statRow().stream()).toList(), pen);
            run.forEach(line -> blocks.add(line.statRow().filter(_ -> gloss > 0).<Block>map(row -> new Block.Glossed(row, gloss))
                    .orElseGet(() -> new Block.Line(line))));
            i = end;
        }
        return blocks;
    }

    private static boolean isGap(SheetLine line) {
        return line.equals(new SheetLine.Gap());
    }

    /** How wide a column the glosses of {@code rows} take; 0 where none has one, or a row has no room beside it. */
    private static int glossColumn(List<SheetLine.Row> rows, Pen pen) {
        Font small = pen.metrics().getFont().deriveFont((float) Hud.CAPTION);
        int gloss = rows.stream().mapToInt(row -> StatRows.glossWidth(row, small)).max().orElse(0);
        int stated = rows.stream().mapToInt(row -> StatRows.statedWidth(row, pen.metrics(), LEAST_VALUE_GAP)).max().orElse(0);
        boolean fits = stated + SheetDocumentWriter.GLOSS_GAP + gloss <= pen.width() - SheetDocumentWriter.EDGE_MARGIN;
        return fits ? gloss : 0;
    }

    private static List<Block> wideBlocksOf(List<SheetLine> lines) {
        List<Block> blocks = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            Run run = twoColumnRunAt(lines, i);
            if (run.rows().size() < 2) {
                blocks.add(new Block.Line(lines.get(i)));
                i++;
                continue;
            }
            blocks.addAll(columns(run.rows()));
            i = run.end();
        }
        return blocks;
    }

    /** The stat rows of a run, and the index of the line after its last row. */
    private record Run(List<SheetLine.Row> rows, int end) {
    }

    /**
     * The run of stat rows from {@code start} on, across the gaps between them, that takes two columns on a wide pane:
     * none from a gap, which sets the run apart from what is above it, and it stops at a row that says what it means after its value.
     */
    private static Run twoColumnRunAt(List<SheetLine> lines, int start) {
        List<SheetLine.Row> rows = new ArrayList<>();
        int end = start;
        for (int i = start; i < lines.size(); i++) {
            Optional<SheetLine.Row> row = lines.get(i).statRow().filter(stat -> stat.meaning().isEmpty());
            if (row.isEmpty() && (rows.isEmpty() || !isGap(lines.get(i)))) {
                break;
            }
            if (row.isPresent()) {
                rows.add(row.get());
                end = i + 1;
            }
        }
        return new Run(rows, end);
    }

    /** {@code rows} in two columns, the left one the longer, filled down first: one block per line. */
    private static List<Block> columns(List<SheetLine.Row> rows) {
        int left = (rows.size() + 1) / 2;
        List<Block> lines = new ArrayList<>();
        for (int i = 0; i < left; i++) {
            lines.add(new Block.Columns(rows.get(i), left + i < rows.size() ? Optional.of(rows.get(left + i))
                    : Optional.empty()));
        }
        return lines;
    }

    /** What a paragraph or two of a sheet show: one line, or two stat rows of a run side by side in two columns. */
    sealed interface Block {

        /** Whether it shows {@code line}. */
        boolean holds(SheetLine line);

        record Line(SheetLine line) implements Block {

            @Override
            public boolean holds(SheetLine shown) {
                return this.line.equals(shown);
            }
        }

        /** A stat row in a run whose glosses share a column {@code gloss} px wide. */
        record Glossed(SheetLine.Row row, int gloss) implements Block {

            @Override
            public boolean holds(SheetLine shown) {
                return this.row.equals(shown);
            }
        }

        /** A row of the left column, and the row of the right one beside it, which the last of an odd run lacks. */
        record Columns(SheetLine.Row left, Optional<SheetLine.Row> right) implements Block {

            @Override
            public boolean holds(SheetLine shown) {
                return this.left.equals(shown) || this.right.filter(shown::equals).isPresent();
            }
        }
    }
}
