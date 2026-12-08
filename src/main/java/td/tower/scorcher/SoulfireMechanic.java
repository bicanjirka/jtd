package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/** Soulfire: all its fire is Soulfire, which burns what is immune to Burn and deals Shadow damage. */
public final class SoulfireMechanic implements ScorcherMechanic {

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withFire(EffectKind.SOULFIRE);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.SOULFIRE);
    }

    @Override
    public TermText describe() {
        return TermText.of("all its fire is ").plus(EffectKind.SOULFIRE).plus(" in place of ").plus(EffectKind.BURN)
                .plus(", and it deals ").plus(TowerTerm.SHADOW).plus(" damage");
    }
}
