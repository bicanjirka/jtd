package td.tower;

import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The bars of the abilities a tower owns: they fill together from one currency, and only a cast that found its
 * target pays its cost. The bars live with the mechanics that bring them, so they start over when those are renewed.
 */
public final class AbilityBars {

    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;

    AbilityBars(Supplier<OwnedMechanics<? extends Mechanic>> mechanics) {
        this.mechanics = mechanics;
    }

    /**
     * Puts {@code earned} into every owned ability's bar at once: the abilities charge together from one currency, not
     * from a pool they share.
     */
    public void earn(AbilityUnits earned) {
        for (Mechanic mechanic : this.mechanics.get().all()) {
            mechanic.ability().ifPresent(charge -> charge.earn(earned));
        }
    }

    /**
     * Casts every owned ability whose cost is in, in the order they were bought: {@code cast} tries one and says
     * whether it found a target and cast. Only a cast pays its cost; one with no target waits, full, for the next try.
     *
     * @param owned the tower's mechanics, read once for this action
     */
    public <M extends Mechanic> void castReady(List<M> owned, Predicate<M> cast) {
        for (M mechanic : owned) {
            mechanic.ability().filter(AbilityCharge::isReady).filter(ready -> cast.test(mechanic))
                    .ifPresent(AbilityCharge::spend);
        }
    }

    /** Every owned ability, in the order bought, with its bar now. Game loop only. */
    List<AbilityState> states() {
        return this.mechanics.get().all().stream()
                .flatMap(mechanic -> mechanic.ability().stream())
                .map(AbilityCharge::state)
                .toList();
    }
}
