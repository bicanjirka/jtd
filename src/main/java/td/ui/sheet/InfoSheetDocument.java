package td.ui.sheet;

import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;

import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.StyledDocument;

import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lays an {@link InfoSheet} out as a styled document: one paragraph per line, written by the line's family of rows.
 * On a pane wide enough, a run of stat rows with no meaning after them takes two columns, filled down the left one
 * first, so a tall sheet leaves the room under it free. A sheet that differs from the one shown in some lines only is
 * written over those.
 */
final class InfoSheetDocument {

    /** The least text width that splits a run of stat rows into two columns; a tooltip is narrower. */
    static final int TWO_COLUMN_WIDTH = 360;

    /** {@code sheet} written with {@code pen} into a document of its own, its magazine's row making {@code shift}. */
    static WrittenSheet of(InfoSheet sheet, Pen pen, Optional<MagazineShift> shift) {
        StyledDocument doc = new DefaultStyledDocument();
        SheetDocumentWriter writer = new SheetDocumentWriter(doc, 0, pen.width(), pen.metrics());
        SheetBlockWriter lines = new SheetBlockWriter(writer, pen.renderer(), shift);
        List<Block> blocks = blocksOf(sheet.lines(), isWide(pen));
        List<Integer> starts = new ArrayList<>();
        for (Block block : blocks) {
            starts.add(writer.position());
            lines.write(block);
        }
        writer.finishDocument();
        List<WrittenBlock> written = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            int end = i + 1 < blocks.size() ? starts.get(i + 1) : doc.getLength();
            written.add(new WrittenBlock(blocks.get(i), end - starts.get(i)));
        }
        return new WrittenSheet(doc, written, pen, shift);
    }

    /**
     * {@code sheet} written over {@code before}'s document where it has as many blocks, each block that changed in
     * place, so the paragraphs of the rest stay laid out; else into a document of its own.
     */
    static WrittenSheet over(WrittenSheet before, InfoSheet sheet, Pen pen, Optional<MagazineShift> shift) {
        List<Block> blocks = blocksOf(sheet.lines(), isWide(pen));
        if (!before.pen().writesLike(pen) || blocks.size() != before.blocks().size()) {
            return of(sheet, pen, shift);
        }
        StyledDocument doc = before.document();
        List<SheetLine.MagazineRow> moved = shift.equals(before.shift()) ? List.of()
                : Stream.of(shift, before.shift()).flatMap(Optional::stream).map(MagazineShift::after).toList();
        List<WrittenBlock> written = new ArrayList<>(before.blocks());
        int start = doc.getLength();
        // From the last block up, so a block's new length leaves where the blocks above it start as it was.
        for (int i = written.size() - 1; i >= 0; i--) {
            WrittenBlock old = written.get(i);
            start -= old.length();
            Block block = blocks.get(i);
            if (block.equals(old.block()) && moved.stream().noneMatch(block::holds)) {
                continue;
            }
            remove(doc, start, old.length());
            SheetDocumentWriter writer = new SheetDocumentWriter(doc, start, pen.width(), pen.metrics());
            new SheetBlockWriter(writer, pen.renderer(), shift).write(block);
            boolean last = i == written.size() - 1;
            if (last) {
                writer.finishDocument();
            } else {
                writer.finish();
                writer.mendTabsAt(writer.position(), blocks.get(i + 1));
            }
            written.set(i, new WrittenBlock(block, writer.position() - start));
        }
        return new WrittenSheet(doc, written, pen, shift);
    }

    private static boolean isWide(Pen pen) {
        return pen.width() >= TWO_COLUMN_WIDTH;
    }

    private static void remove(StyledDocument doc, int start, int length) {
        try {
            doc.remove(start, length);
        } catch (BadLocationException e) {
            throw new IllegalStateException("A block of the sheet lies outside its document", e);
        }
    }

    /** {@code lines} as the blocks they are written in. */
    private static List<Block> blocksOf(List<SheetLine> lines, boolean wide) {
        List<Block> blocks = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            Run run = wide ? twoColumnRunAt(lines, i) : new Run(List.of(), i);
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
            boolean goesOn = switch (lines.get(i)) {
                case SheetLine.Row row when row.meaning().isEmpty() -> {
                    rows.add(row);
                    end = i + 1;
                    yield true;
                }
                case SheetLine.Gap gap -> !rows.isEmpty();
                case SheetLine.Row _, SheetLine.EnemyHeader _, SheetLine.TowerHeader _, SheetLine.Title _,
                     SheetLine.HealthBar _, SheetLine.StatTitle _, SheetLine.Prose _, SheetLine.IconRow _,
                     SheetLine.AbilityRow _, SheetLine.FillRow _, SheetLine.CastRow _, SheetLine.CountRow _, SheetLine.MagazineRow _,
                     SheetLine.IconTitle _,
                     SheetLine.Sentence _, SheetLine.Divider _ -> false;
            };
            if (!goesOn) {
                break;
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

    /**
     * A sheet as written into its document: each block of it and how many characters it takes, so that a later sheet
     * which differs in some blocks is written over those alone, and Swing lays out only their paragraphs again.
     *
     * @param shift the move its magazine's row was written with
     */
    record WrittenSheet(StyledDocument document, List<WrittenBlock> blocks, Pen pen, Optional<MagazineShift> shift) {

        WrittenSheet {
            blocks = List.copyOf(blocks);
        }
    }

    /** What a sheet is written with: the painter of its art, its text width and the pane's font. */
    record Pen(GlyphPainter renderer, int width, FontMetrics metrics) {

        /** Whether {@code other} writes every line as this one does. */
        boolean writesLike(Pen other) {
            return this.renderer == other.renderer && this.width == other.width
                    && this.metrics.getFont().equals(other.metrics.getFont());
        }
    }

    /** What a paragraph or two of a sheet show: one line, or two stat rows of a run side by side in two columns. */
    sealed interface Block {

        /** Whether it stands in two columns. */
        boolean paired();

        /** Whether it shows {@code line}. */
        boolean holds(SheetLine line);

        record Line(SheetLine line) implements Block {

            @Override
            public boolean paired() {
                return false;
            }

            @Override
            public boolean holds(SheetLine shown) {
                return this.line.equals(shown);
            }
        }

        /** A row of the left column, and the row of the right one beside it, which the last of an odd run lacks. */
        record Columns(SheetLine.Row left, Optional<SheetLine.Row> right) implements Block {

            @Override
            public boolean paired() {
                return true;
            }

            @Override
            public boolean holds(SheetLine shown) {
                return this.left.equals(shown) || this.right.filter(shown::equals).isPresent();
            }
        }
    }

    /** A block as written: how many characters it took, with its last newline, but for the sheet's last block. */
    record WrittenBlock(Block block, int length) {
    }
}
