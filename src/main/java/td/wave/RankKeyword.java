package td.wave;

import td.enemy.Rank;

import java.math.BigInteger;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** A wave script's rank keyword: the {@link Rank} it names, and a number written on it, as in {@code boss140}. */
enum RankKeyword {
    GRUNT("grunt", Rank.GRUNT),
    SOLDIER("soldier", Rank.SOLDIER),
    VETERAN("veteran", Rank.VETERAN),
    ELITE("elite", Rank.ELITE),
    CHAMPION("champion", Rank.CHAMPION),
    BOSS("boss", Rank.BOSS);

    private static final Pattern NUMBERED = Pattern.compile("([a-z]+)([0-9]+)");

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
        Matcher numbered = NUMBERED.matcher(token);
        if (!numbered.matches()) {
            return of(token).map(keyword -> new Written(keyword, Optional.empty()));
        }
        return of(numbered.group(1)).map(keyword -> new Written(keyword, Optional.of(numbered.group(2))));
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

    /** A rank word as written: the keyword, and the digits after it, if any. */
    record Written(RankKeyword keyword, Optional<String> digits) {

        /** The number its digits write; empty without any, or where they are too many for a number. */
        Optional<Integer> number() {
            return this.digits.map(BigInteger::new).filter(number -> number.bitLength() < Integer.SIZE)
                    .map(BigInteger::intValue);
        }
    }
}
