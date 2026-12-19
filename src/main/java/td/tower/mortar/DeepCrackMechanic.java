package td.tower.mortar;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;

import java.util.Set;

/** Deep Crack: every shell's share of Crack is worth more stacks. */
public final class DeepCrackMechanic implements MortarMechanic {

    private final int stacks;
    private final int timesLater;

    /** A share worth {@code stacks}, which a later tier makes {@code timesLater} as many, as its text says. */
    public DeepCrackMechanic(int stacks, int timesLater) {
        this.stacks = stacks;
        this.timesLater = timesLater;
    }

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withCrackStacks(this.stacks);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.CRACKED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every shell's share of ").plus(EffectKind.CRACKED)
                .plus(" is worth " + this.stacks + " stacks, "
                        + this.stacks * this.timesLater + " from Tier IV");
    }
}
