package td.enemy;

import java.util.List;

/**
 * One value for each rank, in ladder order: what a piece of content gives at each, so tuning one rank edits one
 * value.
 */
record RankValues<T>(List<T> byRank) {

    RankValues {
        if (byRank.size() != Rank.values().length) {
            throw new IllegalArgumentException("one value for each rank, not " + byRank.size());
        }
        byRank = List.copyOf(byRank);
    }

    static <T> RankValues<T> of(T grunt, T soldier, T veteran, T elite, T boss) {
        return new RankValues<>(List.of(grunt, soldier, veteran, elite, boss));
    }

    T at(Rank rank) {
        return this.byRank.get(rank.ordinal());
    }
}
