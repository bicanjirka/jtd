package td.ui.sheet;

import td.term.Term;
import td.term.TermText;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;

import java.util.ArrayList;
import java.util.List;

/** The tooltip sheets of terms. Pure. */
public final class TermSheets {

    private TermSheets() {
    }

    /** A mention's tooltip: its term's face and title, and what it means here; a stat's says what the stat does. */
    public static InfoSheet of(TermText.Mention mention) {
        return StatLooks.statOf(mention.term()).map(StatRowText::meaningSheet)
                .orElseGet(() -> of(mention.term(), mention.meaning(), List.of()));
    }

    /** {@code term}'s tooltip: its title line, {@code meaning} as a sentence, then {@code more}. */
    public static InfoSheet of(Term term, TermText meaning, List<SheetLine> more) {
        return of(TermLooks.faceOf(term), term, meaning, more);
    }

    /** The same, headed by {@code face}. */
    public static InfoSheet of(IconFace face, Term term, TermText meaning, List<SheetLine> more) {
        return headed(face, term.title(), meaning, more);
    }

    /** The same, titled {@code heading} rather than a term's title. */
    public static InfoSheet headed(IconFace face, String heading, TermText meaning, List<SheetLine> more) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.IconTitle(face, heading, face.tone(), ""));
        lines.add(SheetLine.Sentence.of(meaning.asSentence()));
        lines.addAll(more);
        return new InfoSheet(lines);
    }

    public static SheetLine.IconTitle title(Term term, String value) {
        IconFace face = TermLooks.faceOf(term);
        return new SheetLine.IconTitle(face, term.title(), face.tone(), value);
    }
}
