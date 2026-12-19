package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Charged Stones: every hit that tags for the passive adds a stack, up to a most on one enemy, where without it one is
 * all. With no passive, it gives nothing.
 */
public final class ChargedStonesMechanic implements BurstMechanic {

    private final int most;

    /** One enemy carries up to {@code most} of this tower's stacks. */
    public ChargedStonesMechanic(int most) {
        this.most = most;
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withMostStacksAtLeast(this.most);
    }

    @Override
    public TermText describe() {
        return TermText.of("needs ").plus(TowerTerm.STATIC).plus(" or ").plus(TowerTerm.SOULBRAND)
                .plus(" to give anything: every hit that damages an enemy adds a stack, up to " + this.most
                        + " on one enemy, where without it an enemy carries one; the hits are its stones', and with ")
                .plus(TowerTerm.STATIC).plus(" its ").plus(TowerTerm.ARC).plus("'s jumps and its ")
                .plus(TowerTerm.STORM_CLOUD).plus("'s bolts too");
    }
}
