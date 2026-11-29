package td.enemy;

import td.term.TermText;

import java.util.Optional;

/**
 * An affix as one slot carries it: a tiered affix always with its tier, an untiered one never.
 *
 * @param affix the affix
 * @param tier  how strong it is, for a {@link AffixFamily#STAT} affix
 */
public record CarriedAffix(Affix affix, Optional<AffixTier> tier) {

    public CarriedAffix {
        boolean tiered = isTiered(affix);
        if (tiered && tier.isEmpty()) {
            throw new IllegalArgumentException(affix.title() + " needs a tier");
        }
        if (!tiered && tier.isPresent()) {
            throw new IllegalArgumentException(affix.title() + " has no tier");
        }
    }

    /** Whether {@code affix} is carried at a tier. */
    public static boolean isTiered(Affix affix) {
        return affix.family() == AffixFamily.STAT;
    }

    /** The share of its strong values it gives: its tier's, or all of them for an untiered affix. */
    public float share() {
        return this.tier.map(AffixTier::share).orElse(1f);
    }

    /** What it does as carried: a tiered affix gives its own tier's number, not the most a tier gives. */
    public TermText describe() {
        return switch (this.affix) {
            case StatAffix stat -> this.tier.map(stat::describe).orElseGet(stat::describe);
            case AuraAffix _, TrickAffix _, ProofAffix _, KindAffix _ -> this.affix.describe();
        };
    }

    /** Its title, then its tier's numeral when it has one: {@code "Armored III"}. */
    public String heading() {
        return this.tier.map(tier -> this.affix.title() + " " + tier.numeral()).orElseGet(this.affix::title);
    }
}
