package td.tower.beacon;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.Set;

/** Lantern: the light reveals the enemies in it and shields the towers it lights, its own Beacon among them. */
public final class LanternMechanic implements BeaconMechanic {

    /** The share of the jam and the blinding a Lit tower takes. */
    public static final float JAM_TAKEN = 0.66f;

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withReveal().withJamTakenTimes(JAM_TAKEN);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.REVEALED, TowerTerm.LIT);
    }

    @Override
    public TermText describe() {
        return this.words(TermText.empty());
    }

    @Override
    public TermText describe(TowerStats stats) {
        float seconds = stats.value(TowerStat.REVEAL_TIME) / TickRate.TICKS_PER_SECOND;
        return this.words(TermText.of(", while inside and " + TermNumbers.seconds(seconds) + " after,"));
    }

    private TermText words(TermText reveal) {
        return TermText.of("Lantern: the ").plus(TowerTerm.LIGHT).plus(" gives every enemy inside ")
                .plus(EffectKind.REVEALED).plus(reveal).plus(" and makes the Beacon and every other tower in it ")
                .plus(TowerTerm.LIT).plus(": it takes " + TermNumbers.percent(JAM_TAKEN) + " of the jam and the blinding");
    }
}
