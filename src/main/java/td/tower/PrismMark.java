package td.tower;

import td.effect.EffectKind;
import td.term.Term;

/**
 * The mark a kind of tower leaves, as the light's Prism carries it, and the stacks of it the light adds. Vulnerable
 * adds fewer: each of its stacks is a large share. Declared in the order the Beacon's pane lists them.
 */
public enum PrismMark {
    SUNDER(EffectKind.SUNDERED, 2),
    CRACK(EffectKind.CRACKED, 2),
    UNRAVEL(EffectKind.UNRAVELED, 2),
    SINGE(EffectKind.SINGED, 2),
    VULNERABLE(EffectKind.VULNERABLE, 1),
    TOLL(EffectKind.TOLL, 2);

    private final Term term;
    private final int stacks;

    PrismMark(Term term, int stacks) {
        this.term = term;
        this.stacks = stacks;
    }

    /** What the mark is called: the effect it puts on. */
    public Term term() {
        return this.term;
    }

    /** The stacks the light adds as an enemy enters it. */
    public int stacks() {
        return this.stacks;
    }
}
