package td.ui.hud;

import td.term.TermText;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;

import java.util.ArrayList;
import java.util.List;

/** The tooltip of a control or a figure that is no term: its name, and what there is to say of it, a paragraph each. */
final class NamedTooltip {

    private NamedTooltip() {
    }

    static SheetTooltip of(String name, List<String> paragraphs) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Title(SheetLine.Glyph.CHEVRON, Palette.TERM_STATUS_WAVE, name, ""));
        paragraphs.forEach(paragraph -> lines.add(new SheetLine.Prose(TermText.of(paragraph))));
        return new SheetTooltip(TooltipKey.of("named", name), new InfoSheet(lines));
    }

    static SheetTooltip of(String name, String what) {
        return of(name, List.of(what));
    }
}
