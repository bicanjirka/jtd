package td.enemy;

import td.util.TickRate;

/**
 * What a mob gathers over its walk for a {@link Trait} that reads it, and the two of its own stats such a trait may
 * follow, as they stood at its last tick.
 *
 * @param cellsWalked  how many cells it has walked in all
 * @param critsCounted how many of the crits it lived through counted: after one that does, none does for
 *                     {@link #CRIT_REST_TICKS}
 */
public record Farmed(float cellsWalked, int critsCounted, float spirit, float agility) {

    /** How long after a crit that counts none does. */
    static final int CRIT_REST_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    private static final Farmed NOTHING = new Farmed(0f, 0, 0f, 0f);

    public static Farmed nothing() {
        return NOTHING;
    }

    Farmed withCrits(int counted) {
        return new Farmed(this.cellsWalked, counted, this.spirit, this.agility);
    }
}
