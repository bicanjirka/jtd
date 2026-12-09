package td.enemy;

import java.util.List;

/**
 * One value for each rank an affix can go on, Grunt to Champion in ladder order: what a piece of content gives at
 * each, so tuning one rank edits one value. A Boss takes no affix, so it has none.
 */
record RankValues<T>(List<T> byRank) {

    RankValues {
        if (byRank.size() != Rank.CHAMPION.ordinal() + 1) {
            throw new IllegalArgumentException("one value for each rank, not " + byRank.size());
        }
        byRank = List.copyOf(byRank);
    }

    static <T> RankValues<T> of(T grunt, T soldier, T veteran, T elite, T champion) {
        return new RankValues<>(List.of(grunt, soldier, veteran, elite, champion));
    }

    T at(Rank rank) {
        if (rank == Rank.BOSS) {
            throw new IllegalArgumentException("A Boss takes no affix, so no value is written for it");
        }
        return this.byRank.get(rank.ordinal());
    }
}
