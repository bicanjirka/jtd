package td.tower.burst;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Contagion: a hex of an enemy killed with it moves on whole. */
public final class ContagionMechanic implements BurstMechanic {

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withHexes(spec.hexes().contagious());
    }

    @Override
    public TermText describe() {
        return TermText.of("when a hexed enemy is killed, its ").plus(TowerTerm.HEX)
                .plus(" moves on whole, with the time it had left, to the nearest enemy within "
                + TermNumbers.cells(HexSpec.SPREAD_CELLS) + " without one; ").plus(EffectKind.DOOM)
                .plus(" takes what it recorded along");
    }
}
