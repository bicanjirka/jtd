package td.tower.mortar;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** Double Crack: every shell's share of Crack is worth so many times the stacks it was, whatever made them. */
public final class DoubleCrackMechanic implements MortarMechanic {

    private final int times;
    private final int deepStacks;

    /** Every share worth {@code times} its stacks; its text names what that makes of Deep Crack's {@code deepStacks}. */
    public DoubleCrackMechanic(int times, int deepStacks) {
        this.times = times;
        this.deepStacks = deepStacks;
    }

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withCrackTimes(this.times));
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.CRACKED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every shell's share of ").plus(EffectKind.CRACKED)
                .plus(" is worth " + TermNumbers.times(this.times) + " the stacks: " + CrackingShellsMechanic.STACKS * this.times
                        + " stacks, " + this.deepStacks * this.times + " with Deep Crack");
    }
}
