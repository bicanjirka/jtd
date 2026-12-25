package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.AbilityUnits;

/**
 * What a spark or soul brings its Burst as it lands at the tower: the damage it carries earns for the bars of what the
 * tower casts itself, at one rate, and each shortens the cooldown of the player's spell, whatever it carries.
 */
public final class WispYield {

    /** The damage a spark or soul carries home for one Spark or Soul, in points. */
    public static final float DAMAGE_PER_UNIT = 100f;

    /** What a spark or soul takes off the cooldown of the player's spell as it lands, whatever it carries. */
    public static final float WISP_SECONDS_OFF = 0.1f;

    private WispYield() {
    }

    /** What {@code credited} damage, in damage units, earns at {@code pointsPerUnit} damage a unit. */
    static AbilityUnits forDamage(long credited, float pointsPerUnit) {
        return AbilityUnits.forDamage((int) Math.min(Integer.MAX_VALUE, credited), pointsPerUnit);
    }

    /** "each spark that lands at the tower takes 0.1 s off, whatever it carries", of {@code wisp}. */
    static TermText shortens(String wisp) {
        return TermText.of("each " + wisp + " that lands at the tower takes " + TermNumbers.seconds(WISP_SECONDS_OFF)
                + " off, whatever it carries");
    }

    /** "what its stones and discharges deal flies home: a Spark for every 100 damage", in {@code currency}. */
    static TermText describe(String dealers, TowerTerm currency) {
        return TermText.of("what its stones and " + dealers + " deal flies home: a ").plus(currency)
                .plus(" for every " + TermNumbers.whole(DAMAGE_PER_UNIT) + " damage");
    }
}
