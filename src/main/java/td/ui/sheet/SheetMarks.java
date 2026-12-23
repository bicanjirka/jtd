package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.TermIconPainter;
import td.ui.render.ColorRole;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;

import java.util.Optional;

/** The small picture before a row's words: a term's face, or a glyph in its tone. */
final class SheetMarks {

    /** As wide as a face, so the words after either start at one edge. */
    private static final int GLYPH_BOX = TermIconPainter.MENTION;
    /** Between a mark and the title it is never parted from. */
    private static final int TITLE_GAP = 3;
    private static final float GLYPH_SIZE = 4.2f;

    private final SheetDocumentWriter writer;
    private final GlyphPainter renderer;

    SheetMarks(SheetDocumentWriter writer, GlyphPainter renderer) {
        this.writer = writer;
        this.renderer = renderer;
    }

    /** A face where there is one, else the glyph in its tone. */
    void mark(SheetLine.Glyph glyph, Optional<ColorRole> tone, Optional<IconFace> face) {
        face.ifPresentOrElse(this::face, () -> this.glyph(glyph, tone));
    }

    /** {@link #mark} with the room before its title in the icon itself: a space there would let a line end between them. */
    void markOfTitle(SheetLine.Glyph glyph, Optional<ColorRole> tone, Optional<IconFace> face) {
        face.ifPresentOrElse(this::faceOfTitle, () -> this.glyph(glyph, tone, TITLE_GAP));
    }

    /** {@link #face} with the room before its title in the icon itself. */
    void faceOfTitle(IconFace face) {
        this.face(face, TITLE_GAP);
    }

    void glyph(SheetLine.Glyph glyph, Optional<ColorRole> tone) {
        this.glyph(glyph, tone, 0);
    }

    /** A face as small as one named in running text. */
    void face(IconFace face) {
        this.face(face, 0);
    }

    private void glyph(SheetLine.Glyph glyph, Optional<ColorRole> tone, int after) {
        this.writer.icon(new PaintedIcon(GLYPH_BOX + after, GLYPH_BOX, g2 -> {
            g2.translate(-after / 2.0, 0);
            this.renderer.paintRowGlyph(g2, glyph, tone, GLYPH_SIZE);
        }));
    }

    private void face(IconFace face, int after) {
        this.writer.icon(new PaintedIcon(TermIconPainter.MENTION + after, TermIconPainter.MENTION, g2 -> {
            g2.translate(-(TermIconPainter.MENTION + after) / 2.0, -TermIconPainter.MENTION / 2.0);
            this.renderer.paintFace(g2, face, TermIconPainter.MENTION);
        }));
    }
}
