package td.ui.sheet;

import td.term.Term;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.TitledIcon;
import td.ui.render.TooltipKey;

import java.util.List;

/** Groups of terms with nothing live about them, each opening what its term means. Pure. */
final class TermGroups {

    private TermGroups() {
    }

    /** {@code terms} under {@code caption}; no line when there are none. */
    static List<SheetLine> of(String caption, List<Term> terms) {
        return titled(caption, terms.stream().map(TermGroups::titled).toList());
    }

    /** {@code terms} under {@code caption} across the whole line; no line when there are none. */
    static List<SheetLine> titled(String caption, List<TitledIcon> terms) {
        return terms.isEmpty() ? List.of() : List.of(SheetLine.TermBand.of(
                SheetLine.BandGroup.named(caption, SheetLine.BandGroup.PARTS, terms)));
    }

    private static TitledIcon titled(Term term) {
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(term), TooltipKey.ofTerm("term", term),
                TermSheets.of(term, term.describe(), List.of())), term.title());
    }
}
