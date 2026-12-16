package td.wave;

import java.math.BigInteger;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A script word with a number written right after it, as in {@code boss140}: the digits are kept as written, so a fault
 * names what was written, however long.
 *
 * @param stem   the word before the digits; the whole token if it is no word with digits after it
 * @param digits the digits after it, if any
 */
record NumberedWord(String stem, Optional<String> digits) {

    private static final Pattern NUMBERED = Pattern.compile("([a-z]+)([0-9]+)");

    static NumberedWord read(String token) {
        Matcher numbered = NUMBERED.matcher(token);
        return numbered.matches() ? new NumberedWord(numbered.group(1), Optional.of(numbered.group(2)))
                : new NumberedWord(token, Optional.empty());
    }

    /** The number its digits write; empty without any, or where they are too many for a number. */
    Optional<Integer> number() {
        return this.digits.flatMap(NumberedWord::numberOf);
    }

    /** The number {@code digits} write; empty where they are too many for a number. */
    static Optional<Integer> numberOf(String digits) {
        return Optional.of(new BigInteger(digits)).filter(number -> number.bitLength() < Integer.SIZE)
                .map(BigInteger::intValue);
    }
}
