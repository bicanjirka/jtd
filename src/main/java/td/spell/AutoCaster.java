package td.spell;

import td.tower.Tower;

/**
 * The house caster: a tower casts its player's spell itself, where its own targeting would, as soon as a charge is
 * ready. It plays the spells when no player does: the balance tools, the harness, and play while the rule says so.
 */
public final class AutoCaster {

    private AutoCaster() {
    }

    /** {@code tower} casts its spell at its own aim, if a charge is ready and its aim finds a target. */
    public static void castAtOwnAim(Tower tower) {
        tower.spellCaster().filter(caster -> caster.offer().ready())
                .ifPresent(caster -> caster.ownAim().ifPresent(caster::cast));
    }
}
