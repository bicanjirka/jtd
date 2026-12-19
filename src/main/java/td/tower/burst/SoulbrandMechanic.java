package td.tower.burst;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/** Hexer: its stones brand what they damage with Soulbrand, which bursts when the enemy dies and sends its soul home. */
public final class SoulbrandMechanic implements BurstMechanic {

    /** What one stack bursts for, in points of magic damage. */
    public static final float BURST_POINTS = 6f;
    /** How far the burst reaches, in cells. */
    public static final float BURST_CELLS = 1f;

    /** What the burst of {@code stacks} deals each enemy it reaches. */
    public static Damage burst(int stacks) {
        return Damage.magic(DamageUnits.ofPoints(BURST_POINTS * stacks));
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withPassive(Passive.SOULBRAND);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.SOULBRAND);
    }

    @Override
    public TermText describe() {
        return TermText.of("passive ").plus(TowerTerm.SOULBRAND).plus(": every enemy its stones damage carries a stack; "
                + "when it dies it bursts for " + TermNumbers.whole(BURST_POINTS) + " magic damage per stack within "
                + TermNumbers.cells(BURST_CELLS) + "; ").plus(ChargeRate.describe("soul", TowerTerm.SOUL));
    }
}
