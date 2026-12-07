package td.ui.number;

import td.damage.DamageUnits;

import java.util.OptionalInt;

/** The figures a hit's numbers show, in the whole points the player reads. */
final class DamageFigures {

    private DamageFigures() {
    }

    /**
     * What a hit shows: its worth and a shield's share, each in whole points, each absent when it shows nothing.
     *
     * @param worth  what it was worth past shields and armor
     * @param shield what a shield took of it
     */
    record Shown(OptionalInt worth, OptionalInt shield) {

        /** Whether its worth shows as a 0: a tower that cannot scratch its target. */
        boolean isZero() {
            return this.worth.equals(OptionalInt.of(0));
        }
    }

    /** What a hit worth {@code worthUnits} shows, of which a shield took {@code absorbedUnits} before it. */
    static Shown of(int worthUnits, int absorbedUnits) {
        int shieldPoints = wholePoints(absorbedUnits);
        OptionalInt shield = shieldPoints >= 1 ? OptionalInt.of(shieldPoints) : OptionalInt.empty();
        int worthPoints = wholePoints(worthUnits);
        // A hit a shield soaked whole is no lesson that the tower cannot scratch its target.
        OptionalInt worth = worthPoints >= 1 || shield.isEmpty() ? OptionalInt.of(worthPoints) : OptionalInt.empty();
        return new Shown(worth, shield);
    }

    /** {@code units} in the whole points the player reads, a half point and up rounding up. */
    static int wholePoints(int units) {
        return Math.round(DamageUnits.inPoints(units));
    }
}
