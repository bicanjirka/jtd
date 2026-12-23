package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.AbilityUnits;

/**
 * How fast a Burst's damage charges its spell bars: all of it flies home with a spark or soul and earns as that lands
 * at the tower, at one rate.
 */
public final class ChargeRate {

    /** The damage a spark or soul carries home for one Spark or Soul, in points. */
    public static final float DAMAGE_PER_UNIT = 100f;

    private ChargeRate() {
    }

    /** What {@code credited} damage, in damage units, earns at {@code pointsPerUnit} damage a unit. */
    static AbilityUnits forDamage(long credited, float pointsPerUnit) {
        return AbilityUnits.forDamage((int) Math.min(Integer.MAX_VALUE, credited), pointsPerUnit);
    }

    /** "what its stones and discharges deal flies home: a Spark for every 100 damage", in {@code currency}. */
    static TermText describe(String dealers, TowerTerm currency) {
        return TermText.of("what its stones and " + dealers + " deal flies home: a ").plus(currency)
                .plus(" for every " + TermNumbers.whole(DAMAGE_PER_UNIT) + " damage");
    }
}
