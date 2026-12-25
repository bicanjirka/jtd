package td.tower.aerie;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;

/**
 * Moonstone: the tower is cleansed, and every special place of its nest holds a Moonstone missile. Its spell, the
 * player's, sends eagles for an enemy near its exit, to carry it back along its lane.
 */
public final class MoonstoneMechanic implements AerieMechanic {

    static final float COOLDOWN_SECONDS = 60f;
    /** How near its exit, along its lane, an enemy the eagles take stands. */
    public static final float NEAR_EXIT_CELLS = 6f;
    /** Cells a second the eagles fly to their enemy. */
    public static final float EAGLE_CELLS_PER_SECOND = 12f;
    /** Cells the eagles carry their enemy back. */
    public static final float EAGLE_BACK_CELLS = 8f;
    /** Cells a second they carry it. */
    public static final float EAGLE_CARRY_CELLS_PER_SECOND = 3f;

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.EAGLES, COOLDOWN_SECONDS, AerieSpells.shortens());

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().fillingEverySpecialPlace(MissileKind.MOONSTONE))
                .wearing(AerieLook.MOONSTONE);
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public <R> Optional<R> spell(SpellActions<R> actions) {
        return Optional.of(actions.eagles(NEAR_EXIT_CELLS, EAGLE_CELLS_PER_SECOND, EAGLE_BACK_CELLS,
                EAGLE_CARRY_CELLS_PER_SECOND));
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.MOONSTONE).plus(" missiles take the place of every ").plus(TowerTerm.RUBY)
                .plus(" and ").plus(TowerTerm.SHADE).plus(" in the ").plus(TowerTerm.NEST).plus("; the player's ")
                .plus(TowerTerm.EAGLES).plus(" take an enemy within " + TermNumbers.cells(NEAR_EXIT_CELLS)
                        + " of its exit " + TermNumbers.cells(EAGLE_BACK_CELLS) + " back; ")
                .plus(COOLDOWN.words());
    }
}
