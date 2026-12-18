package td.ui.sheet;

import td.term.Term;
import td.ui.render.ColorRole;
import td.ui.render.IconFace;
import td.ui.render.SheetLine.Glyph;

import java.util.Optional;

/**
 * The mark a term wears where it stands alone: a stat's glyph in its tone or the face of what it belongs to, any
 * other term's face.
 *
 * @param face painted in place of the glyph where there is one
 */
public record TermMark(Glyph glyph, Optional<ColorRole> tone, Optional<IconFace> face) {

    public static TermMark of(Term term) {
        return StatLooks.statOf(term).map(StatLooks::of)
                .map(look -> new TermMark(look.glyph(), look.tone(), look.face()))
                .orElseGet(() -> ofFace(TermLooks.faceOf(term)));
    }

    public static TermMark ofFace(IconFace face) {
        return new TermMark(Glyph.DOT, Optional.empty(), Optional.of(face));
    }
}
