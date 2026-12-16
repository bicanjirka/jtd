package td.wave;

import td.enemy.Rank;

import java.util.Optional;
import java.util.stream.Stream;

/** A wave script's rank keyword: the {@link Rank} it names, and a number written on it, as in {@code boss140}. */
enum RankKeyword {
    GRUNT("grunt", Rank.GRUNT),
    SOLDIER("soldier", Rank.SOLDIER),
    VETERAN("veteran", Rank.VETERAN),
    ELITE("elite", Rank.ELITE),
    CHAMPION("champion", Rank.CHAMPION),
    BOSS("boss", Rank.BOSS);

    private final String token;
    private final Rank rank;

    RankKeyword(String token, Rank rank) {
        this.token = token;
        this.rank = rank;
    }

    static Optional<RankKeyword> of(String token) {
        return Stream.of(values()).filter(keyword -> keyword.token.equals(token)).findFirst();
    }

    /** A rank word, bare or with digits written on it, whatever they say: the reader checks them. */
    static Optional<Written> read(String token) {
        NumberedWord word = NumberedWord.read(token);
        return of(word.stem()).map(keyword -> new Written(keyword, word));
    }

    /** How a script writes {@code rank}. */
    static String tokenFor(Rank rank) {
        return Stream.of(values()).filter(keyword -> keyword.rank == rank).findFirst().orElseThrow().token;
    }

    String token() {
        return this.token;
    }

    Rank rank() {
        return this.rank;
    }

    /** A rank word as written: the keyword its stem names, and the word itself. */
    record Written(RankKeyword keyword, NumberedWord word) {
    }
}
