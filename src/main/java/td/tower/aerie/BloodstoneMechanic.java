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
 * Bloodstone: the dark takes the nest, and both Ruby and Shade have a place in it. Its spell, the player's, sends a
 * ring of ice over the whole board.
 */
public final class BloodstoneMechanic implements AerieMechanic {

    /** The freezes it lands for a unit of its bar. */
    public static final int FREEZES_PER_UNIT = 8;
    /** Cells a second the ring grows. */
    public static final float RING_CELLS_PER_SECOND = 2.5f;
    /** What the ring deals each enemy it passes. */
    public static final float RING_POINTS = 50f;

    private static final BroodSpec BOTH = BroodSpec.frostOnly().withSecond(MissileKind.RUBY)
            .withSecond(MissileKind.SHADE);

    private final Optional<AbilityCharge> ability = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.ICE_SHOCKWAVE, EffectKind.FREEZE, AbilityBar.CAPACITY).keptBetweenWaves().castByPlayer()));

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().withSecond(MissileKind.RUBY).withSecond(MissileKind.SHADE))
                .wearing(AerieLook.BLOODSTONE).chargedPer(FREEZES_PER_UNIT);
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.ability;
    }

    @Override
    public <R> Optional<R> spell(SpellActions<R> actions) {
        return Optional.of(actions.ring(RING_CELLS_PER_SECOND, RING_POINTS));
    }

    @Override
    public TermText describe() {
        return TermText.of("the ").plus(TowerTerm.NEST).plus(" makes ").plus(TowerTerm.FROST_MISSILE).plus(", ")
                .plus(TowerTerm.RUBY).plus(" and ").plus(TowerTerm.SHADE).plus(" missiles in turn, each one in "
                        + BOTH.oneIn() + "; with the node that makes them come one in " + BOTH.richer().oneIn() + ", ")
                .plus(TowerTerm.RUBY).plus(" and ").plus(TowerTerm.SHADE).plus(" alone; the player sends an ").plus(TowerTerm.ICE_SHOCKWAVE).plus(" over the board for "
                        + TermNumbers.number(RING_POINTS) + " magic damage; ")
                .plus(AerieCharging.words(FREEZES_PER_UNIT));
    }
}
