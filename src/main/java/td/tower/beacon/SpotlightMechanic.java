package td.tower.beacon;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/** Spotlight: the beam holds the enemy the player points out, while it is in the light. */
public final class SpotlightMechanic implements BeaconMechanic {

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withSpotlight();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.PRIORITY);
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.SPOTLIGHT).plus(": click an enemy and the beam holds it while it is in the light; "
                + "it has ").plus(EffectKind.PRIORITY).plus(" while held. Click another, or the ground, to let it go");
    }
}
