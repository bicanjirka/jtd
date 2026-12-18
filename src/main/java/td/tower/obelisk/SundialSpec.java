package td.tower.obelisk;

/**
 * The stone's shadow: it turns once around the stone every day of the {@link SunClock}, out to {@code reachCells},
 * and every enemy it passes takes {@code damagePoints} of Shadow damage. {@link #none()} casts no shadow.
 */
public record SundialSpec(float reachCells, float damagePoints) {

    private static final SundialSpec NONE = new SundialSpec(0f, 0f);

    public static SundialSpec none() {
        return NONE;
    }

    public static SundialSpec turning(float reachCells, float damagePoints) {
        return new SundialSpec(reachCells, damagePoints);
    }

    public boolean isActive() {
        return this.reachCells > 0f;
    }
}
