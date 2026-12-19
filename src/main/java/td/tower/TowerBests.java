package td.tower;

/**
 * The most a tower dealt at once, in hundredths. Two of them combine into the best of both; {@link #none()} is the
 * identity.
 *
 * @param hit         its biggest single hit, never a tick of periodic damage
 * @param blast       the most one of its blasts dealt across the enemies it caught
 * @param blastCaught how many enemies that blast caught
 */
public record TowerBests(long hit, long blast, int blastCaught) {

    private static final TowerBests NONE = new TowerBests(0L, 0L, 0);

    public static TowerBests none() {
        return NONE;
    }

    /** These after a hit that dealt {@code dealt}; this same value if it was no better, so most hits make none. */
    public TowerBests afterHit(long dealt) {
        return dealt > this.hit ? new TowerBests(dealt, this.blast, this.blastCaught) : this;
    }

    /** These after a blast that dealt {@code dealt} across {@code caught} enemies; this same value if it was no better. */
    public TowerBests afterBlast(long dealt, int caught) {
        return dealt > this.blast ? new TowerBests(this.hit, dealt, caught) : this;
    }

    public TowerBests or(TowerBests other) {
        return this.afterHit(other.hit).afterBlast(other.blast, other.blastCaught);
    }
}
