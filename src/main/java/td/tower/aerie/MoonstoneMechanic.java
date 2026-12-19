package td.tower.aerie;

import td.effect.EffectKind;
import td.path.FinishLine;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;

import java.util.Optional;

/**
 * Moonstone: the tower is cleansed, and every special place of its nest holds a Moonstone missile. Its spell sends
 * eagles for the enemy nearest its exit, to carry it back along its lane.
 */
public final class MoonstoneMechanic implements AerieMechanic {

    /** The freezes it lands for a unit of its bar. */
    public static final int FREEZES_PER_UNIT = 16;
    /** Cells a second the eagles fly to their enemy. */
    public static final float EAGLE_CELLS_PER_SECOND = 12f;
    /** Cells the eagles carry their enemy back. */
    public static final float EAGLE_BACK_CELLS = 8f;
    /** Cells a second they carry it. */
    public static final float EAGLE_CARRY_CELLS_PER_SECOND = 3f;

    private final Optional<AbilityCharge> ability = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.EAGLES, EffectKind.FREEZE, AbilityBar.CAPACITY).keptBetweenWaves()));

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().fillingEverySpecialPlace(MissileKind.MOONSTONE))
                .wearing(AerieLook.MOONSTONE).chargedPer(FREEZES_PER_UNIT);
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.ability;
    }

    @Override
    public boolean cast(SpellActions actions) {
        return actions.eagles(EAGLE_CELLS_PER_SECOND, EAGLE_BACK_CELLS, EAGLE_CARRY_CELLS_PER_SECOND);
    }

    @Override
    public TermText describe() {
        return TermText.of("every place of the ").plus(TowerTerm.NEST).plus(" that held a ").plus(TowerTerm.RUBY)
                .plus(" or ").plus(TowerTerm.SHADE).plus(" missile holds a ").plus(TowerTerm.MOONSTONE)
                .plus(" missile instead; a full bar waits for an enemy the tower may see, but a Boss, that has walked "
                        + TermNumbers.percent(FinishLine.SHARE) + " of its lane or is within "
                        + TermNumbers.cells(FinishLine.REACH_CELLS) + " of its exit, then sends ").plus(TowerTerm.EAGLES)
                .plus(" for the one nearest its exit, to carry it " + TermNumbers.cells(EAGLE_BACK_CELLS) + " back; ")
                .plus(AerieCharging.words(FREEZES_PER_UNIT));
    }
}
