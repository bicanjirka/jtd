package td.tower.burst;

import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/** Hexer: its stones brand what they damage with Soulbrand, which bursts when the enemy dies and sends its soul home. */
public final class SoulbrandMechanic implements BurstMechanic {

    /** How far the burst reaches, in cells. */
    public static final float BURST_CELLS = 1f;

    private final float burstPoints;

    /** One stack bursts for {@code burstPoints} points of magic damage. */
    public SoulbrandMechanic(float burstPoints) {
        this.burstPoints = burstPoints;
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withPassive(Passive.SOULBRAND, this.burstPoints);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.SOULBRAND);
    }

    @Override
    public TermText describe() {
        return TermText.of("passive ").plus(TowerTerm.SOULBRAND).plus(": every enemy its stones damage carries a stack; "
                + "when it dies it bursts for " + TermNumbers.whole(this.burstPoints) + " magic damage per stack within "
                + TermNumbers.cells(BURST_CELLS) + "; ").plus(ChargeRate.describe("bursts", TowerTerm.SOUL))
                .plus("; the enemy that died counts as one more enemy its burst hit, at full damage");
    }
}
