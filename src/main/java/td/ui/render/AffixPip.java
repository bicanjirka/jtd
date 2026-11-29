package td.ui.render;

import td.term.Term;

/**
 * One affix's pip: its pictogram and the notches that show its tier.
 *
 * @param affix   the affix, whose key names its pictogram
 * @param notches one per tier step, {@code 0} for an untiered affix
 */
public record AffixPip(Term affix, int notches) {
}
