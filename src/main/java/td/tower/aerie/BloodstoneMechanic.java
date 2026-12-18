package td.tower.aerie;

import td.term.TermText;
import td.tower.TowerTerm;

/** Bloodstone: the dark takes the nest, and both Ruby and Shade have a place in it. */
public final class BloodstoneMechanic implements AerieMechanic {

    private static final BroodSpec BOTH = BroodSpec.frostOnly().withSecond(MissileKind.RUBY)
            .withSecond(MissileKind.SHADE);

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().withSecond(MissileKind.RUBY).withSecond(MissileKind.SHADE))
                .wearing(AerieLook.BLOODSTONE);
    }

    @Override
    public TermText describe() {
        return TermText.of("the ").plus(TowerTerm.NEST).plus(" makes ").plus(TowerTerm.FROST_MISSILE).plus(", ")
                .plus(TowerTerm.RUBY).plus(" and ").plus(TowerTerm.SHADE).plus(" missiles in turn, each one in "
                        + BOTH.oneIn() + "; where they come one in " + BOTH.richer().oneIn() + ", ")
                .plus(TowerTerm.RUBY).plus(" and ").plus(TowerTerm.SHADE).plus(" alone");
    }
}
