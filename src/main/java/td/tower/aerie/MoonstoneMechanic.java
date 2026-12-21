package td.tower.aerie;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;

import java.util.Optional;

/**
 * Moonstone: the tower is cleansed, and every special place of its nest holds a Moonstone missile. Its spell, the
 * player's, sends eagles for an enemy near its exit, to carry it back along its lane.
 */
public final class MoonstoneMechanic implements AerieMechanic {

    /** The freezes it lands for a unit of its bar. */
    public static final int FREEZES_PER_UNIT = 16;
    /** How near its exit, along its lane, an enemy the eagles take stands. */
    public static final float NEAR_EXIT_CELLS = 6f;
    /** Cells a second the eagles fly to their enemy. */
    public static final float EAGLE_CELLS_PER_SECOND = 12f;
    /** Cells the eagles carry their enemy back. */
    public static final float EAGLE_BACK_CELLS = 8f;
    /** Cells a second they carry it. */
    public static final float EAGLE_CARRY_CELLS_PER_SECOND = 3f;

    private final Optional<AbilityCharge> ability = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.EAGLES, EffectKind.FREEZE, AbilityBar.CAPACITY).keptBetweenWaves().castByPlayer()));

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
    public <R> Optional<R> spell(SpellActions<R> actions) {
        return Optional.of(actions.eagles(NEAR_EXIT_CELLS, EAGLE_CELLS_PER_SECOND, EAGLE_BACK_CELLS,
                EAGLE_CARRY_CELLS_PER_SECOND));
    }

    @Override
    public TermText describe() {
        return TermText.of("every place of the ").plus(TowerTerm.NEST).plus(" that held a ").plus(TowerTerm.RUBY)
                .plus(" or ").plus(TowerTerm.SHADE).plus(" missile holds a ").plus(TowerTerm.MOONSTONE)
                .plus(" missile instead; the player sends ").plus(TowerTerm.EAGLES).plus(" for an enemy the tower may"
                        + " see within " + TermNumbers.cells(NEAR_EXIT_CELLS) + " of its exit, but a Boss, to carry it "
                        + TermNumbers.cells(EAGLE_BACK_CELLS) + " back; ")
                .plus(AerieCharging.words(FREEZES_PER_UNIT));
    }
}
