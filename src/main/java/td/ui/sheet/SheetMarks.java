package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.TermIconPainter;
import td.ui.render.ColorRole;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;

import java.util.Optional;

/** The small picture before a row's words: a term's face, or a glyph in its tone. */
final class SheetMarks {

    private static final int GLYPH_BOX = 11;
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

    void glyph(SheetLine.Glyph glyph, Optional<ColorRole> tone) {
        this.writer.icon(new PaintedIcon(GLYPH_BOX, GLYPH_BOX,
                g2 -> this.renderer.paintRowGlyph(g2, glyph, tone, GLYPH_SIZE)));
    }

    /** A face as small as one named in running text. */
    void face(IconFace face) {
        this.writer.icon(new PaintedIcon(TermIconPainter.MENTION, TermIconPainter.MENTION, g2 -> {
            g2.translate(-TermIconPainter.MENTION / 2.0, -TermIconPainter.MENTION / 2.0);
            this.renderer.paintFace(g2, face, TermIconPainter.MENTION);
        }));
    }
}
