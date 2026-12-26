package td.tower.aerie;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** A Release: every so many freezes set off as many missiles as the nest holds, at once. */
public final class ReleaseMechanic implements AerieMechanic {

    /** Freezes that set off one Release; every freeze counts, a released missile's too. */
    public static final int EVERY = 14;

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.releasing();
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + TermNumbers.ordinal(EVERY) + " ").plus(EffectKind.FREEZE).plus(" sets off a ")
                .plus(TowerTerm.RELEASE).plus(": as many missiles as the ").plus(TowerTerm.NEST)
                .plus(" has places, at once, one at each enemy in range, soonest out first, and round again while missiles "
                        + "are left; with no enemy in range it waits for one");
    }
}
