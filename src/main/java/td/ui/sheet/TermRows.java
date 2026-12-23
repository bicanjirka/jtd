package td.ui.sheet;

import td.term.TermText;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;

import java.awt.Color;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/** Writes the lines of running text whose mentions of the game's terms open them. */
final class TermRows {

    /** A space no line ends at. */
    private static final String HELD = "\u00A0";
    /** The space between a number and its unit. */
    private static final Pattern UNIT = Pattern.compile("(?<=\\d) (?=(?:s|cells?)\\b)");

    private final SheetDocumentWriter writer;
    private final SheetMarks marks;

    TermRows(SheetDocumentWriter writer, SheetMarks marks) {
        this.writer = writer;
        this.marks = marks;
    }

    /** Text that explains, dim and small. */
    void prose(SheetLine.Prose prose) {
        this.spans(prose.text(), Hud.TEXT_PROSE, this.writer::small);
    }

    /** Text that states, bright, after its glyph where it has one. */
    void sentence(SheetLine.Sentence sentence) {
        sentence.glyph().ifPresent(glyph -> {
            this.marks.glyph(glyph, sentence.tone());
            this.writer.text(" ");
        });
        this.spans(sentence.text(), Hud.FOREGROUND, this.writer::text);
    }

    /** Plain runs in {@code color} through {@code pen}, each mention as its face then its title in the face's ink. */
    private void spans(TermText text, Color color, BiConsumer<String, Color> pen) {
        for (TermText.Span span : text.spans()) {
            switch (span) {
                case TermText.Plain run -> pen.accept(UNIT.matcher(run.text()).replaceAll(HELD), color);
                case TermText.Mention mention -> {
                    this.writer.hovering(new HoverRun.MentionRun(mention));
                    pen.accept(mention.term().title().replace(' ', HELD.charAt(0)), this.markOf(mention));
                    this.writer.hoverEnds();
                }
            }
        }
    }

    /** Writes the mention's mark and answers the ink its title takes. */
    private Color markOf(TermText.Mention mention) {
        return StatLooks.statOf(mention.term()).map(StatLooks::of).map(stat -> {
            this.marks.markOfTitle(stat.glyph(), stat.tone(), stat.face());
            return stat.word();
        }).orElseGet(() -> {
            IconFace face = TermLooks.faceOf(mention.term());
            this.marks.faceOfTitle(face);
            return TermIconPainter.ink(face.tone());
        });
    }
}
