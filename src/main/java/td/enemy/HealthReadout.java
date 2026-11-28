package td.enemy;

/** How much health an enemy has, has had and has lost, and whether it is dead. */
public interface HealthReadout {

    int getHealth();

    /** Its health when whole, in points. */
    int getMaxHealthPoints();

    /** Health left as a share of the maximum, from {@code 0} to {@code 1}. */
    float getHealthFraction();

    /** All the damage that has landed on it so far, hits and periodic damage alike, in units. */
    long damageTaken();

    boolean isDead();
}
