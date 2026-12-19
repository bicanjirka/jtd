package td.tower;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * What many towers did, added up per type: what their own accounts say, so it matches what each tower's panel shows.
 * A type with no tower in it is absent.
 */
public record TowerTotals(Map<TowerFactory.Type, Total> byType) {

    private static final TowerTotals NONE = new TowerTotals(Map.of());

    public TowerTotals {
        Map<TowerFactory.Type, Total> copy = new EnumMap<>(TowerFactory.Type.class);
        copy.putAll(byType);
        byType = Collections.unmodifiableMap(copy);
    }

    public static TowerTotals none() {
        return NONE;
    }

    /** These with one more tower of {@code type}, which did what {@code tally} says. */
    public TowerTotals plus(TowerFactory.Type type, TowerTally tally) {
        Map<TowerFactory.Type, Total> more = new EnumMap<>(TowerFactory.Type.class);
        more.putAll(this.byType);
        more.put(type, this.of(type).plus(tally));
        return new TowerTotals(more);
    }

    /** What the towers of {@code type} did; {@link Total#none()} if there is none. */
    public Total of(TowerFactory.Type type) {
        return this.byType.getOrDefault(type, Total.none());
    }

    /**
     * What the towers of one type did together.
     *
     * @param count  how many towers they are
     * @param damage damage that landed, in hundredths
     */
    public record Total(int count, long damage, int kills, TowerBests bests) {

        private static final Total NONE = new Total(0, 0L, 0, TowerBests.none());

        public static Total none() {
            return NONE;
        }

        private Total plus(TowerTally tally) {
            return new Total(this.count + 1, this.damage + tally.damageDealt(), this.kills + tally.kills(),
                    this.bests.or(tally.bests()));
        }
    }
}
