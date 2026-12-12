package td.enemy;

/**
 * How strong a wave script sends a Boss, in percent of the Boss as authored: its health in proportion, and with it all
 * its fight takes as a share of its health; its bounty and score by the square root, as a rank's bounty grows with its
 * health. A level's narrator sets it per slot, never the Boss's definition.
 *
 * @param percent the Boss as authored is a hundred
 */
public record BossPower(int percent) {

    public static final int LEAST = 10;
    public static final int MOST = 1000;
    private static final BossPower STANDARD = new BossPower(100);

    public BossPower {
        if (percent < LEAST || percent > MOST) {
            throw new IllegalArgumentException("A boss power is from " + LEAST + " to " + MOST + ", was " + percent);
        }
    }

    /** The Boss as authored. */
    public static BossPower standard() {
        return STANDARD;
    }

    /** Whether {@code percent} is a power a script may write. */
    public static boolean allows(int percent) {
        return percent >= LEAST && percent <= MOST;
    }

    int health(int authored) {
        return Math.toIntExact(Math.round(authored * this.share()));
    }

    int pay(int authored) {
        return Math.toIntExact(Math.round(authored * Math.sqrt(this.share())));
    }

    double share() {
        return this.percent / 100.0;
    }
}
