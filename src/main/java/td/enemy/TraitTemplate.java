package td.enemy;

import td.damage.DamageMix;

import java.util.Optional;

/**
 * What an {@link EnemyDefinition}'s trait slot holds: resolved into the mob's actual {@link Trait}
 * once, when the mob is built. A plain {@link Trait} resolves to itself; an adaptive one reads the
 * level's damage mix at that moment.
 */
public interface TraitTemplate {

    /** This slot for a mob of {@code healthPoints} full health: one that gives a share of that becomes its points. */
    default TraitTemplate sizedFor(int healthPoints) {
        return this;
    }

    /** The trait one mob spawned now carries; empty when it would have no effect. */
    Optional<Trait> resolvedFor(DamageMix mix);

    /**
     * The same slot for the term-based panes: the term its icon shows and its sentence; an adaptive one describes the
     * most it can reach.
     */
    TraitEntry entry();

    /** Whether the trait it resolves to works on a mob as {@code context} finds it; the panes dim one that does not. */
    default boolean worksIn(TraitContext context) {
        return true;
    }
}
