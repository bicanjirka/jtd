package td.tower.aerie;

import td.tower.ability.AbilityUnits;
import td.util.TickRate;

/**
 * What charges the spell of an Aerie's stone: what a freeze the tower lands puts into its bar, and what a tick of its
 * Alarm does, a second of it as {@link AlarmMechanic#CHARGE_FREEZES} freezes.
 *
 * @param perFreeze    one freeze's share of a unit
 * @param perAlarmTick one tick of the Alarm's
 */
record SpellCharge(AbilityUnits perFreeze, AbilityUnits perAlarmTick) {

    /** No spell to charge. */
    static final SpellCharge NONE = new SpellCharge(AbilityUnits.none(), AbilityUnits.none());

    /** A unit for every {@code freezes} freezes. */
    static SpellCharge unitPer(int freezes) {
        return new SpellCharge(AbilityUnits.of(1f / freezes),
                AbilityUnits.of(AlarmMechanic.CHARGE_FREEZES / freezes / TickRate.TICKS_PER_SECOND));
    }

    /** Whether there is a spell to charge. */
    boolean charges() {
        return this.perFreeze.compareTo(AbilityUnits.none()) > 0;
    }
}
