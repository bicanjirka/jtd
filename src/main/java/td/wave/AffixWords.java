package td.wave;

import td.enemy.Affix;
import td.enemy.AffixTier;
import td.enemy.AuraAffix;
import td.enemy.CarriedAffix;
import td.enemy.KindAffix;
import td.enemy.ProofAffix;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * How a script writes an affix: its word, and for a tiered affix the tier's number right after it ({@code armored3}).
 * The tier is the script's business, so the enemy package never sees the number.
 */
final class AffixWords {

    private static final Pattern NUMBERED = Pattern.compile("([a-z]+)(\\d+)");

    private AffixWords() {
    }

    /** The affix {@code token} names, with the number written after it, if it names one; checked by {@link Written}. */
    static Optional<Written> read(String token) {
        Matcher numbered = NUMBERED.matcher(token);
        if (numbered.matches()) {
            OptionalInt number = numberOf(numbered.group(2));
            return Affix.of(numbered.group(1)).map(affix -> new Written(token, affix, number, true));
        }
        return Affix.of(token).map(affix -> new Written(token, affix, OptionalInt.empty(), false));
    }

    /** How a script writes {@code carried}: {@code "armored3"}, {@code "fireproof"}. */
    static String word(CarriedAffix carried) {
        return carried.affix().word() + carried.tier().map(tier -> String.valueOf(tier.number())).orElse("");
    }

    /** Every way a script may write {@code affix}: each tier for a tiered one, the bare word for the rest. */
    static List<CarriedAffix> ways(Affix affix) {
        return switch (affix) {
            case StatAffix tiered -> Arrays.stream(AffixTier.values()).map(tiered::at).toList();
            case AuraAffix aura -> List.of(aura.plain());
            case TrickAffix trick -> List.of(trick.plain());
            case ProofAffix proof -> List.of(proof.plain());
            case KindAffix kind -> List.of(kind.plain());
        };
    }

    /** Every word that names an affix, bare or numbered, so no enemy id takes one. */
    static Stream<String> reserved() {
        return Affix.all().stream().flatMap(affix -> Stream.concat(Stream.of(affix.word()),
                ways(affix).stream().map(AffixWords::word)));
    }

    private static OptionalInt numberOf(String digits) {
        try {
            return OptionalInt.of(Integer.parseInt(digits));
        } catch (NumberFormatException ex) {
            // Too many digits for an int: it names no tier.
            return OptionalInt.empty();
        }
    }

    /**
     * An affix word as written, before it is checked.
     *
     * @param token    the word as written
     * @param affix    the affix its stem names
     * @param number   the number after the stem, if it parsed
     * @param numbered whether a number followed the stem at all
     */
    record Written(String token, Affix affix, OptionalInt number, boolean numbered) {

        /** What is wrong with how it is written, if anything: a tier missing, out of range, or on an untiered word. */
        Optional<String> problem() {
            boolean tiered = CarriedAffix.isTiered(this.affix);
            if (tiered && !this.numbered) {
                return Optional.of("Affix '" + this.token + "' needs its tier: " + this.tierWords());
            }
            if (!tiered && this.numbered) {
                return Optional.of("Affix '" + this.affix.word() + "' has no tier, so it takes no number: write '"
                        + this.affix.word() + "'");
            }
            if (tiered && this.tier().isEmpty()) {
                return Optional.of("Affix '" + this.token + "' has no such tier: " + this.tierWords());
            }
            return Optional.empty();
        }

        /** The affix as carried, once {@link #problem} has found nothing. */
        CarriedAffix carried() {
            return this.tier().map(tier -> new CarriedAffix(this.affix, Optional.of(tier)))
                    .orElseGet(this.affix::plain);
        }

        private Optional<AffixTier> tier() {
            return this.number.isPresent() ? AffixTier.numbered(this.number.getAsInt()) : Optional.empty();
        }

        private String tierWords() {
            List<String> words = ways(this.affix).stream().map(AffixWords::word).toList();
            return String.join(", ", words.subList(0, words.size() - 1)) + " or " + words.getLast();
        }
    }
}
