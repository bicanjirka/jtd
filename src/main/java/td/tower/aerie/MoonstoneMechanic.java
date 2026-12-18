package td.tower.aerie;

import td.term.TermText;
import td.tower.TowerTerm;

/** Moonstone: the tower is cleansed, and every special place of its nest holds a Moonstone missile. */
public final class MoonstoneMechanic implements AerieMechanic {

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().fillingEverySpecialPlace(MissileKind.MOONSTONE))
                .wearing(AerieLook.MOONSTONE);
    }

    @Override
    public TermText describe() {
        return TermText.of("every place of the ").plus(TowerTerm.NEST).plus(" that held a ").plus(TowerTerm.RUBY)
                .plus(" or ").plus(TowerTerm.SHADE).plus(" missile holds a ").plus(TowerTerm.MOONSTONE)
                .plus(" missile instead");
    }
}
