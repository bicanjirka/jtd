package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.Set;

/** Toll: the field builds it on every enemy inside, the Obelisk's own debuff. */
final class TollMechanic implements ObeliskMechanic {

    private static final String UP_TO = "up to " + ObeliskSpec.TOLL_CAP + " stacks; each one adds ";

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withTollCap(ObeliskSpec.TOLL_CAP);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.TOLL);
    }

    @Override
    public TermText describe() {
        return TermText.of("enemies inside build ").plus(EffectKind.TOLL).plus(", " + UP_TO).plus(TowerTerm.FRAILTY);
    }

    @Override
    public TermText describe(TowerStats stats) {
        return TermText.of("enemies inside build ").plus(EffectKind.TOLL).plus(", a stack every "
                + TermNumbers.seconds(stats.value(TowerStat.TOLL_PACE) / TickRate.TICKS_PER_SECOND) + ", " + UP_TO)
                .plus(TowerTerm.FRAILTY);
    }
}
