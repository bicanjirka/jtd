package td.tower.aerie;

import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;

/**
 * Bloodstone: the dark takes the nest, and both Ruby and Shade have a place in it. Its spell, the player's, sends a
 * ring of ice over the whole board.
 */
public final class BloodstoneMechanic implements AerieMechanic {

    static final float COOLDOWN_SECONDS = 35f;
    /** Cells a second the ring grows. */
    public static final float RING_CELLS_PER_SECOND = 2.5f;
    /** What the ring deals each enemy it passes, in hits of the tower's own Ruby missiles. */
    public static final int RING_MISSILES = 3;

    private static final BroodSpec BOTH = BroodSpec.frostOnly().withSecond(MissileKind.RUBY)
            .withSecond(MissileKind.SHADE);

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.ICE_SHOCKWAVE, COOLDOWN_SECONDS, AerieSpells.shortens());

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().withSecond(MissileKind.RUBY).withSecond(MissileKind.SHADE))
                .wearing(AerieLook.BLOODSTONE);
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public <R> Optional<R> spell(SpellActions<R> actions) {
        return Optional.of(actions.ring(RING_CELLS_PER_SECOND, RING_MISSILES));
    }

    @Override
    public TermText describe() {
        return TermText.of("the ").plus(TowerTerm.NEST).plus(" makes ").plus(TowerTerm.FROST_MISSILE).plus(", ")
                .plus(TowerTerm.RUBY).plus(" and ").plus(TowerTerm.SHADE).plus(" missiles in turn, each one in "
                        + BOTH.oneIn() + "; with the node that makes them come more often, the last two alone, each one in "
                        + BOTH.richer().oneIn() + ". The player's ").plus(TowerTerm.ICE_SHOCKWAVE).plus(" deals the damage of "
                        + RING_MISSILES + " ").plus(TowerTerm.RUBY).plus(" missiles. ")
                .plus(COOLDOWN.words().capitalized());
    }
}
