package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.AbilityUnits;

/**
 * How fast a Burst's damage charges its spell bars: a stone's as it lands, the passive's as the spark or soul that
 * carries it lands at the tower, both at one rate.
 */
public final class ChargeRate {

    /** The damage a stone or the passive deals for one Spark or Soul, in points. */
    public static final float DAMAGE_PER_UNIT = 100f;

    private ChargeRate() {
    }

    /** What {@code credited} damage, in damage units, earns at {@code pointsPerUnit} damage a unit. */
    static AbilityUnits forDamage(long credited, float pointsPerUnit) {
        return AbilityUnits.forDamage((int) Math.min(Integer.MAX_VALUE, credited), pointsPerUnit);
    }

    /** "what it deals flies home with its spark: a Spark for every 100 damage", in {@code currency}. */
    static TermText describe(String carrier, TowerTerm currency) {
        return TermText.of("what it deals flies home with its " + carrier + ": a ").plus(currency)
                .plus(" for every " + TermNumbers.whole(DAMAGE_PER_UNIT) + " damage");
    }
}
