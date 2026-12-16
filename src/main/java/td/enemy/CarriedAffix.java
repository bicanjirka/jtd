package td.enemy;

import td.term.TermText;

import java.util.Optional;

/**
 * An affix as one slot carries it: a stat affix always with its power, any other never.
 *
 * @param affix the affix
 * @param power how strong it is, for a {@link AffixFamily#STAT} affix
 */
public record CarriedAffix(Affix affix, Optional<AffixPower> power) {

    public CarriedAffix {
        int most = mostPercent(affix);
        if (power.isPresent() != (most > 0)) {
            throw new IllegalArgumentException(affix.title() + (most > 0 ? " needs a power" : " takes no power"));
        }
        if (power.filter(given -> given.percent() > most).isPresent()) {
            throw new IllegalArgumentException(affix.title() + " takes a power up to " + most);
        }
    }

    /** The strongest power {@code affix} may be carried at, in percent; none at all for one that takes no power. */
    public static int mostPercent(Affix affix) {
        return switch (affix) {
            case StatAffix stat -> stat.mostPercent();
            case AuraAffix _, TrickAffix _, ProofAffix _, KindAffix _ -> 0;
        };
    }

    /** The share of its strong values it gives: its power's, or all of them for an affix that takes none. */
    public float share() {
        return this.power.map(AffixPower::share).orElse(1f);
    }

    /** What it does as carried: a stat affix gives its own power's number. */
    public TermText describe() {
        return switch (this.affix) {
            case StatAffix stat -> this.power.map(stat::describe).orElseGet(stat::describe);
            case AuraAffix _, TrickAffix _, ProofAffix _, KindAffix _ -> this.affix.describe();
        };
    }
}
