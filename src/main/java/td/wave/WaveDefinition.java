package td.wave;

/**
 * One authored wave. Health and bounty come from each enemy's definition at its rank.
 *
 * @param enemies         the wave script, e.g. {@code "soldier (3 knight e 4 walker)"}
 * @param clearBonus      credits paid when the round this wave belongs to clears with no enemy leaked; none by
 *                        default
 * @param pay             the share of its enemies' bounties a kill pays in credits, theirs and what they spawn alike;
 *                        all of it by default
 */
public record WaveDefinition(String enemies, int clearBonus, float pay) {

    public WaveDefinition {
        if (clearBonus < 0) {
            throw new IllegalArgumentException("A wave's clear bonus must not be negative, was " + clearBonus);
        }
        if (pay < 0f || pay > 1f) {
            throw new IllegalArgumentException("A wave's pay must be a share from 0 to 1, was " + pay);
        }
    }

    /** With no clear bonus, paying every bounty in full. */
    public WaveDefinition(String enemies) {
        this(enemies, 0, 1f);
    }

    public WaveDefinition withClearBonus(int clearBonus) {
        return new WaveDefinition(this.enemies, clearBonus, this.pay);
    }

    /** Paying {@code pay} of each kill's bounty: a level's last round pays nothing, since nothing is left to buy. */
    public WaveDefinition withPay(float pay) {
        return new WaveDefinition(this.enemies, this.clearBonus, pay);
    }
}
