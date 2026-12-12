package td.enemy;

import td.damage.DamageUnits;
import td.util.GameStartupException;

/**
 * How a {@link SpawnEnemiesAction} spawns: member count, per-member multipliers and time spacing.
 * Not the wave's spawn shape, because an ability spawn has no slot on the path to lay a formation
 * out against. {@link #normal()} is a single ordinary spawn.
 * <p>
 * The health multiplier is of the spawned enemy's own health, or of the caster's full or remaining health as its
 * {@link Sizing} says. Health and bounty multipliers apply per member rather than splitting a total. Members are spaced
 * in time by {@code delaySpacingSlots}, so they don't arrive stacked on one pixel.
 */
public record AbilitySpawnShape(int members, float sizeMultiplier, float healthMultiplier,
                                 float bountyMultiplier, double delaySpacingSlots, Sizing sizing) {

    /** What a member's health multiplier is of. */
    public enum Sizing {
        /** The spawned enemy's own health. */
        OWN,
        /** Its caster's full health. */
        CASTERS_FULL,
        /** What its caster has left of its health when it casts. */
        CASTERS_LEFT;

        /** The health in points a multiplier of one gives a member, of {@code caster}; never asked of {@link #OWN}. */
        int pointsOf(DefinedEnemyMob caster) {
            return this == CASTERS_LEFT ? caster.getHealth() / DamageUnits.PER_POINT : caster.getMaxHealthPoints();
        }
    }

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
        this(members, sizeMultiplier, healthMultiplier, bountyMultiplier, delaySpacingSlots, Sizing.OWN);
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
                this.sizing);
    }

    /** This shape with members that each have {@code share} of their caster's full health. */
    public AbilitySpawnShape withCastersHealth(float share) {
        return new AbilitySpawnShape(this.members, this.sizeMultiplier, share, this.bountyMultiplier, this.delaySpacingSlots,
                Sizing.CASTERS_FULL);
    }

    /** This shape with members that each have {@code share} of what their caster has left of its health. */
    public AbilitySpawnShape withCastersHealthLeft(float share) {
        return new AbilitySpawnShape(this.members, this.sizeMultiplier, share, this.bountyMultiplier, this.delaySpacingSlots,
                Sizing.CASTERS_LEFT);
    }

    /** This shape with every member on the board at once. */
    public AbilitySpawnShape atOnce() {
        return new AbilitySpawnShape(this.members, this.sizeMultiplier, this.healthMultiplier, this.bountyMultiplier, 0.0,
                this.sizing);
    }

    /** Whether its members' health is a share of their caster's. */
    public boolean sizedByCaster() {
        return this.sizing != Sizing.OWN;
    }

    /** A shrunken, time-spaced brood of reinforcements. */
    public static AbilitySpawnShape brood(int members, float healthMultiplier, float bountyMultiplier) {
        return new AbilitySpawnShape(members, BROOD_SIZE_MULTIPLIER, healthMultiplier, bountyMultiplier,
                BROOD_DELAY_SPACING_SLOTS);
    }
}
