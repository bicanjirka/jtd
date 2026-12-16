package td.wave;

import td.enemy.Affix;
import td.enemy.AffixPower;
import td.enemy.CarriedAffix;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * How a script writes an affix: its word, and for a stat affix its power right after it, as in {@code armored40}; the
 * bare word is the standard power.
 */
final class AffixWords {

    private AffixWords() {
    }

    /** The affix {@code token} names, with the number written after it, if it names one; checked by {@link Written}. */
    static Optional<Written> read(String token) {
        NumberedWord word = NumberedWord.read(token);
        return Affix.of(word.stem()).map(affix -> new Written(affix, word));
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

    /** An affix word as written, before it is checked: the affix its stem names, and the word itself. */
    record Written(Affix affix, NumberedWord word) {

        /** What is wrong with the number written on it, if anything: out of range, or on an affix that takes none. */
        Optional<String> problem() {
            int most = CarriedAffix.mostPercent(this.affix);
            if (this.word.number().filter(percent -> percent >= AffixPower.LEAST && percent <= most).isPresent()) {
                return Optional.empty();
            }
            String stem = this.word.stem();
            return this.word.digits().map(digits -> most == 0
                    ? "Affix '" + stem + "' takes no number: write '" + stem + "'"
                    : "Affix power " + digits + " is not from " + AffixPower.LEAST + " to " + most + "; '" + stem
                            + "' alone is " + AffixPower.standard().percent());
        }

        /** The affix as carried, once {@link #problem} has found nothing. */
        CarriedAffix carried() {
            return this.word.number().map(percent -> new CarriedAffix(this.affix, Optional.of(new AffixPower(percent))))
                    .orElseGet(this.affix::plain);
        }
    }
}
