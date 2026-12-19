package td.tower;

import java.util.ArrayList;
import java.util.List;

/**
 * Every tower built on the level, as one snapshot, in which each stands or is sold, never both and never neither.
 * <p>
 * A sold tower is kept, and its account read only when its totals are asked for: a sale comes from another thread than
 * the hits, so one still landing as it is sold is credited after it, and a total taken at the sale would miss it.
 *
 * @param standing those on the board, in the order they were built
 * @param gone     those sold since the level was loaded, in the order they were sold
 * @param before   what those sold before that did, from the saved game it was loaded from
 */
public record BuiltTowers(List<Tower> standing, List<Tower> gone, TowerTotals before) {

    private static final BuiltTowers NONE = new BuiltTowers(List.of(), List.of(), TowerTotals.none());

    public BuiltTowers {
        standing = List.copyOf(standing);
        gone = List.copyOf(gone);
    }

    static BuiltTowers none() {
        return NONE;
    }

    BuiltTowers with(Tower built) {
        return new BuiltTowers(plus(this.standing, built), this.gone, this.before);
    }

    /** These with {@code tower} off the board; unchanged if it does not stand there, so a tower is sold once. */
    BuiltTowers withSold(Tower tower) {
        if (!this.standing.contains(tower)) {
            return this;
        }
        return new BuiltTowers(this.standing.stream().filter(other -> other != tower).toList(), plus(this.gone, tower),
                this.before);
    }

    BuiltTowers withSoldBefore(TowerTotals sold) {
        return new BuiltTowers(this.standing, this.gone, sold);
    }

    /** What every tower sold did, as their accounts say now. */
    public TowerTotals sold() {
        return plusAll(this.before, this.gone);
    }

    /** What every tower built did, standing and sold, as their accounts say now. */
    public TowerTotals all() {
        return plusAll(this.sold(), this.standing);
    }

    private static TowerTotals plusAll(TowerTotals totals, List<Tower> towers) {
        TowerTotals sum = totals;
        for (Tower tower : towers) {
            sum = sum.plus(tower.getType(), tower.record().tally());
        }
        return sum;
    }

    private static List<Tower> plus(List<Tower> towers, Tower tower) {
        List<Tower> grown = new ArrayList<>(towers);
        grown.add(tower);
        return grown;
    }
}
