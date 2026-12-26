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
        return TermText.of("every stone that damages an enemy adds a stack of its ").plus(TowerTerm.STATIC).plus(" or ")
                .plus(TowerTerm.SOULBRAND).plus(", up to " + this.most + " on one enemy in place of one; the jumps of its ")
                .plus(TowerTerm.ARC).plus(" and the bolts of its ").plus(TowerTerm.STORM_CLOUD)
                .plus(" do too; without Stormcaller or Hexer it gives nothing");
    }
}
