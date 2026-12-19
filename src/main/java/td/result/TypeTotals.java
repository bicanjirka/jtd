package td.result;

import td.tower.TowerFactory;

/**
 * What every tower of one type did together.
 *
 * @param built  how many were built, the sold ones included
 * @param sold   how many of those were sold
 * @param damage damage that landed, in hundredths
 */
public record TypeTotals(TowerFactory.Type type, int built, int sold, long damage, int kills) {

    /** {@code built} towers that did nothing, all standing. */
    public static TypeTotals of(TowerFactory.Type type, int built) {
        return new TypeTotals(type, built, 0, 0L, 0);
    }

    public TypeTotals withSold(int count) {
        return new TypeTotals(this.type, this.built, count, this.damage, this.kills);
    }

    public TypeTotals withDealt(long dealt, int killed) {
        return new TypeTotals(this.type, this.built, this.sold, dealt, killed);
    }
}
