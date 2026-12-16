package td.wave;

import td.enemy.Affix;
import td.enemy.AffixPower;
import td.enemy.CarriedAffix;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * How a script writes an affix: its word, and for a stat affix its power right after it, as in {@code armored40}; the
 * bare word is the standard power.
 */
final class AffixWords {

    private static final Pattern NUMBERED = Pattern.compile("([a-z]+)([0-9]+)");

    private AffixWords() {
    }

    /** The affix {@code token} names, with the number written after it, if it names one; checked by {@link Written}. */
    static Optional<Written> read(String token) {
        Matcher numbered = NUMBERED.matcher(token);
        if (!numbered.matches()) {
            return Affix.of(token).map(affix -> new Written(affix, Optional.empty()));
        }
        return Affix.of(numbered.group(1)).map(affix -> new Written(affix, Optional.of(number(numbered.group(2)))));
    }

    /** How a script writes {@code carried}: {@code "armored40"}, {@code "armored"}, {@code "fireproof"}. */
    static String word(CarriedAffix carried) {
        return carried.affix().word() + carried.power().filter(power -> !power.equals(AffixPower.standard()))
                .map(power -> String.valueOf(power.percent())).orElse("");
    }

    /** Every bare word that names an affix. */
    static Stream<String> reserved() {
        return Affix.all().stream().map(Affix::word);
    }

    private static int number(String digits) {
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            // Too many digits for an int: as a power it is over any limit.
            return Integer.MAX_VALUE;
        }
    }

    /**
     * An affix word as written, before it is checked.
     *
     * @param affix  the affix its stem names
     * @param number the number after the stem, if one was written
     */
    record Written(Affix affix, Optional<Integer> number) {

        /** What is wrong with the number written on it, if anything: out of range, or on an affix that takes none. */
        Optional<String> problem() {
            int most = CarriedAffix.mostPercent(this.affix);
            String word = this.affix.word();
            return this.number.filter(percent -> percent < AffixPower.LEAST || percent > most).map(percent -> most == 0
                    ? "Affix '" + word + "' takes no number: write '" + word + "'"
                    : "Affix power " + percent + " is not from " + AffixPower.LEAST + " to " + most + "; '" + word
                            + "' alone is " + AffixPower.standard().percent());
        }

        /** The affix as carried, once {@link #problem} has found nothing. */
        CarriedAffix carried() {
            return this.number.map(percent -> new CarriedAffix(this.affix, Optional.of(new AffixPower(percent))))
                    .orElseGet(this.affix::plain);
        }
    }
}
