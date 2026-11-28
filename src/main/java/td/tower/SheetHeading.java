package td.tower;

import td.stat.StatModifiers;

/**
 * What a tower's sheet says of it besides its rows.
 *
 * @param description what no row says, for the shop; empty when the rows say it all
 * @param targeting   whom it aims at, as its row words it; empty for a tower that aims at no one
 * @param gives       what it hands the towers around it
 */
public record SheetHeading(String description, String targeting, StatModifiers<TowerStat> gives) {

    /** A tower that hands the towers around it nothing. */
    public static SheetHeading of(String description, String targeting) {
        return new SheetHeading(description, targeting, StatModifiers.none());
    }

    public SheetHeading withGives(StatModifiers<TowerStat> gives) {
        return new SheetHeading(this.description, this.targeting, gives);
    }
}
