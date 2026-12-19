package td.tower.beacon;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/** Watchman: the light also rests on the Lit tower that aims single shots and reaches furthest over an enemy that hides. */
public final class WatchmanMechanic implements BeaconMechanic {

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withWatch();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.REVEALED);
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.WATCHMAN).plus(": the light also rests on one ").plus(TowerTerm.LIT)
                .plus(" tower whose shots an enemy can dodge, the one that reaches furthest of those with an enemy that "
                        + "hides in range; every enemy in its range gains ").plus(EffectKind.REVEALED)
                .plus(", kept as long after leaving that range as after leaving the light; it stays on that tower "
                        + "while an enemy that hides is there");
    }
}
