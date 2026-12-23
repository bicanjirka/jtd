package td.ui.sheet;

import td.ui.render.GaugeReadout;
import td.ui.render.InfoSheet;
import td.ui.sheet.SheetBlocks.Block;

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
 * first, so a tall sheet leaves the room under it free; on a narrower one the values of a run stand under each other, and
 * so do the units after them. A sheet that differs from the one shown in some lines only is
 * written over those.
 */
final class InfoSheetDocument {

    /** {@code sheet} written with {@code pen} into a document of its own, its magazine's row making {@code shift}. */
    static WrittenSheet of(InfoSheet sheet, Pen pen, Optional<MagazineShift> shift) {
        StyledDocument doc = new DefaultStyledDocument();
        SheetDocumentWriter writer = new SheetDocumentWriter(doc, 0, pen.width(), pen.metrics());
        SheetBlockWriter lines = new SheetBlockWriter(writer, pen.renderer(), shift);
        List<Block> blocks = SheetBlocks.of(sheet.lines(), pen);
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
        List<Block> blocks = SheetBlocks.of(sheet.lines(), pen);
        if (!before.pen().writesLike(pen) || blocks.size() != before.blocks().size()) {
            return of(sheet, pen, shift);
        }
        StyledDocument doc = before.document();
        List<GaugeReadout.Shells> moved = shift.equals(before.shift()) ? List.of()
                : Stream.of(shift, before.shift()).flatMap(Optional::stream).map(MagazineShift::after).toList();
        List<WrittenBlock> written = new ArrayList<>(before.blocks());
        int start = doc.getLength();
        // From the last block up, so a block's new length leaves where the blocks above it start as it was.
        for (int i = written.size() - 1; i >= 0; i--) {
            WrittenBlock old = written.get(i);
            start -= old.length();
            Block block = blocks.get(i);
            if (block.equals(old.block()) && block.shells().filter(moved::contains).isEmpty()) {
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

    private static void remove(StyledDocument doc, int start, int length) {
        try {
            doc.remove(start, length);
        } catch (BadLocationException e) {
            throw new IllegalStateException("A block of the sheet lies outside its document", e);
        }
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

    /** A block as written: how many characters it took, with its last newline, but for the sheet's last block. */
    record WrittenBlock(Block block, int length) {
    }
}
