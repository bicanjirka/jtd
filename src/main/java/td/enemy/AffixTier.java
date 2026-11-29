package td.enemy;

import java.util.Optional;

/** How strong a tiered affix is: each tier gives a share of the affix's strong value, all of it at the top. */
public enum AffixTier {
    I(0.25f),
    II(0.5f),
    III(1f);

    private final float share;

    AffixTier(float share) {
        this.share = share;
    }

    /** The tier a script writes as {@code number}, if one is. */
    public static Optional<AffixTier> numbered(int number) {
        return number >= 1 && number <= values().length ? Optional.of(values()[number - 1])
                : Optional.empty();
    }

    /** The share of the strong value it gives. */
    public float share() {
        return this.share;
    }

    /** How a script writes it after the affix's word: {@code 1} for the weakest. */
    public int number() {
        return this.ordinal() + 1;
    }

    /** How the sheet writes it: {@code "III"}. */
    public String numeral() {
        return this.name();
    }
}
