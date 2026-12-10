package td.tower.scorcher;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;

/** Meltdown: a burning enemy's armor and plating burn it, each point adding to the fuel it takes, up to a limit. */
public final class MeltdownMechanic implements ScorcherMechanic {

    private static final float PER_POINT = 0.006f;
    private static final float MOST = 2f;

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withMeltdown(PER_POINT, MOST);
    }

    @Override
    public TermText describe() {
        return TermText.of("each point of an enemy's ").plus(EnemyStat.ARMOR).plus(" and ").plus(EnemyStat.PLATING)
                .plus(" adds " + (PER_POINT * 100) + "%" + " to the ").plus(EffectKind.BURN)
                .plus(" it pours, up to " + TermNumbers.signedPercent(MOST));
    }
}
