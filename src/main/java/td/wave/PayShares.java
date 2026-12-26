package td.wave;

/**
 * How a round that is to pay {@code target} credits in all shares them out among its scripts' enemies, worth
 * {@code worth} together. At or above their worth each pays its price, and the rest is what clearing the round with no
 * leak adds. Below it they share the target and nothing is added: each takes what the running total, rounded down, grows
 * by with it, so the shares add up to the target exactly, whatever the order they are killed in.
 *
 * @param before what the enemies before the next one are worth, in the order of the lanes and of each lane's script
 */
public record PayShares(int target, int worth, int before) {

    public PayShares {
        if (target < 0 || worth < 0 || before < 0 || before > worth) {
            throw new IllegalArgumentException(
                    "No share of " + target + " for enemies worth " + worth + " after " + before + " of it");
        }
    }

    /** From the first enemy on. */
    public static PayShares of(int target, int worth) {
        return new PayShares(target, worth, 0);
    }

    /** What killing the next enemies pays, worth {@code price} together. */
    public int share(int price) {
        return this.paidUpTo(this.before + price) - this.paidUpTo(this.before);
    }

    /** From the enemy after the next ones on, worth {@code price} together. */
    public PayShares after(int price) {
        return new PayShares(this.target, this.worth, this.before + price);
    }

    /** What clearing the round with no enemy leaked adds to what its kills paid. */
    public int clearBonus() {
        return Math.max(0, this.target - this.worth);
    }

    private int paidUpTo(int worthSoFar) {
        return this.target >= this.worth ? worthSoFar : (int) ((long) worthSoFar * this.target / this.worth);
    }
}
