package td.tower.mortar;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** Double Crack: every shell's share of Crack is worth so many times the stacks it was, whatever made them. */
public final class DoubleCrackMechanic implements MortarMechanic {

    public static final int FACTOR = 2;

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withCrackTimes(FACTOR));
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.CRACKED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every shell's share of ").plus(EffectKind.CRACKED)
                .plus(" is worth " + TermNumbers.times(FACTOR) + " the stacks: " + CrackingShellsMechanic.STACKS * FACTOR
                        + " stacks, " + MortarSpec.DEEP_CRACK_STACKS * FACTOR + " with Deep Crack");
    }
}
