package td.tower.upgrade;

import td.tower.TowerBuffState;
import td.tower.ability.AbilityCharge;
import td.tower.ability.SpellCooldown;

import java.util.Optional;

/** A mechanic a node adds to its tower: what its state gives the tower, each part read on every tick. */
public interface Mechanic extends MechanicWords {

    /** A buff this mechanic's state gives the tower now, if any. */
    default Optional<TowerBuffState> condition() {
        return Optional.empty();
    }

    /** The ability this mechanic gives its tower, charging up; renewing the mechanic starts its bar over. */
    default Optional<AbilityCharge> ability() {
        return Optional.empty();
    }

    /**
     * The cooldown of the spell this mechanic lets the player cast through its tower; renewing the mechanic starts it
     * over. Asked for every tick: the same instance every call.
     */
    default Optional<SpellCooldown> cooldown() {
        return Optional.empty();
    }
}
