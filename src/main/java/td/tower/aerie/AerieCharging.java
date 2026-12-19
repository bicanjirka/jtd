package td.tower.aerie;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** How a stone's spell charges, in the player's words. */
final class AerieCharging {

    private AerieCharging() {
    }

    /**
     * The words for a bar charged a unit by every {@code freezes} freezes and by the Alarm, kept from wave to wave but not
     * through a switch to the other stone.
     */
    static TermText words(int freezes) {
        return TermText.of("the bar fills by a unit for every " + freezes + " enemies its missiles give a new ")
                .plus(EffectKind.FREEZE).plus(", none for one held in ice already, and every "
                        + TermNumbers.seconds(freezes / AlarmMechanic.CHARGE_FREEZES)
                        + " its ").plus(TowerTerm.ALARM).plus(" sounds, and is kept from wave to wave; a switch of "
                        + "stone empties it");
    }
}
