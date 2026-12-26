package td.tower.mortar;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;

import java.util.Set;

/** Every shell gives what its blast reaches a share of Crack. */
public final class CrackingShellsMechanic implements MortarMechanic {

    /** The stacks a shell's share of Crack is worth. */
    static final int STACKS = 1;

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withCrackStacks(STACKS);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.CRACKED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every shell gives what its blast reaches this Mortar's share of ").plus(EffectKind.CRACKED)
                .plus(", worth " + STACKS + " stack; its next shells renew it");
    }
}
