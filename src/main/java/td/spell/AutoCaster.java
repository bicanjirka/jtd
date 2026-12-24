package td.spell;

import td.tower.SpellHolder;
import td.tower.spell.SpellCaster;

/**
 * The house caster: a tower casts its player's spell itself, where its own targeting would, as soon as a charge is
 * ready. It plays the spells when no player does: the balance tools, the harness, and play while the rule says so.
 */
public final class AutoCaster {

    private AutoCaster() {
    }

    /**
     * {@code tower} casts its spell at its own aim, if a charge is ready and its aim finds a target. A tower with none
     * ready costs nothing: it runs for every tower on every tick.
     */
    public static void castAtOwnAim(SpellHolder tower) {
        if (tower.spellReady()) {
            tower.spellCaster().ifPresent(AutoCaster::castAtOwnAim);
        }
    }

    /** {@code caster} casts at its own aim, if a charge is ready and its aim finds a target. */
    public static void castAtOwnAim(SpellCaster caster) {
        if (caster.ready()) {
            caster.ownAim().ifPresent(caster::cast);
        }
    }
}
