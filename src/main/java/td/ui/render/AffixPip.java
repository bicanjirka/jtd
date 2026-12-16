package td.ui.render;

import td.term.Term;

/**
 * One affix's pip: its pictogram and the notches that show its strength.
 *
 * @param affix   the affix, whose key names its pictogram
 * @param notches one to three, {@code 0} for an affix that has one strength
 */
public record AffixPip(Term affix, int notches) {
}
