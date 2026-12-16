package td.enemy;

/**
 * How strong a wave script sends a {@link StatAffix}, in percent of its strong value. A level's narrator sets it per
 * slot, never the affix's row; the bounty never follows it.
 *
 * @param percent the affix as its row gives it is a hundred
 */
public record AffixPower(int percent) {

    public static final int LEAST = 10;
    /** The most any affix takes; {@link StatAffix#mostPercent()} may stop one sooner. */
    public static final int MOST = 300;
    private static final AffixPower STANDARD = new AffixPower(100);

    public AffixPower {
        if (percent < LEAST || percent > MOST) {
            throw new IllegalArgumentException("An affix power is from " + LEAST + " to " + MOST + ", was " + percent);
        }
    }

    /** The affix as its row gives it. */
    public static AffixPower standard() {
        return STANDARD;
    }

    /** The share of the strong value it gives. */
    public float share() {
        return this.percent / 100f;
    }
}
