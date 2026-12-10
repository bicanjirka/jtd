package td.enemy;

import td.util.GameStartupException;

/**
 * How a {@link SpawnEnemiesAction} spawns: member count, per-member multipliers and time spacing.
 * Not the wave's spawn shape, because an ability spawn has no slot on the path to lay a formation
 * out against. {@link #normal()} is a single ordinary spawn.
 * <p>
 * The health multiplier is of the spawned enemy's own health, or of the caster's full health if the shape is
 * {@code sizedByCaster}. Health and bounty multipliers apply per member rather than splitting a total. Members are spaced
 * in time by {@code delaySpacingSlots}, so they don't arrive stacked on one pixel.
 */
public record AbilitySpawnShape(int members, float sizeMultiplier, float healthMultiplier,
                                 float bountyMultiplier, double delaySpacingSlots, boolean sizedByCaster) {

    /** Catches a mistyped count at construction. */
    public static final int MAX_MEMBERS = 12;

    // Visibly smaller than a normal reinforcement.
    private static final float BROOD_SIZE_MULTIPLIER = 0.7f;
    // Loose enough that members visibly trail one another.
    private static final double BROOD_DELAY_SPACING_SLOTS = 2.0;

    private static final AbilitySpawnShape NORMAL =
            new AbilitySpawnShape(1, 1f, 1f, 1f, 0.0);

    public AbilitySpawnShape {
        if (members < 1 || members > MAX_MEMBERS) {
            throw new GameStartupException(
                    "An ability spawn shape's member count must be between 1 and " + MAX_MEMBERS + ", was " + members);
        }
    }

    /** Sized by the spawned enemy's own health. */
    public AbilitySpawnShape(int members, float sizeMultiplier, float healthMultiplier, float bountyMultiplier,
                             double delaySpacingSlots) {
        this(members, sizeMultiplier, healthMultiplier, bountyMultiplier, delaySpacingSlots, false);
    }

    /** Only time spacing; every multiplier {@code 1f}. */
    public AbilitySpawnShape(int members, double delaySpacingSlots) {
        this(members, 1f, 1f, 1f, delaySpacingSlots);
    }

    public static AbilitySpawnShape normal() {
        return NORMAL;
    }

    /** This shape with members that pay nothing when killed. */
    public AbilitySpawnShape unpaid() {
        return new AbilitySpawnShape(this.members, this.sizeMultiplier, this.healthMultiplier, 0f, this.delaySpacingSlots,
                this.sizedByCaster);
    }

    /** This shape with members that each have {@code share} of their caster's full health. */
    public AbilitySpawnShape withCastersHealth(float share) {
        return new AbilitySpawnShape(this.members, this.sizeMultiplier, share, this.bountyMultiplier, this.delaySpacingSlots,
                true);
    }

    /** A shrunken, time-spaced brood of reinforcements. */
    public static AbilitySpawnShape brood(int members, float healthMultiplier, float bountyMultiplier) {
        return new AbilitySpawnShape(members, BROOD_SIZE_MULTIPLIER, healthMultiplier, bountyMultiplier,
                BROOD_DELAY_SPACING_SLOTS);
    }
}
