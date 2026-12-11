package td.enemy;

/**
 * The caster steps off the board until all that rise in its place have ended ({@link MobErrand}): a {@code rank}
 * {@code definitionId} on every cell of each stretch it left misty, the first crossed first, as many as {@code most},
 * and one more where it stands. They pay nothing, and the mist is gone with them.
 *
 * @param healthShare the share of the caster's full health each has
 * @param healPerLeak the share of its full health that each that leaks heals the caster as it is back
 */
public record HauntAction(String definitionId, Rank rank, int most, float healthShare, float healPerLeak) implements BirthAction {

    public HauntAction {
        if (most < 0 || healthShare <= 0f || healPerLeak < 0f) {
            throw new IllegalArgumentException("What rises needs health and room: " + most + ", " + healthShare + ", " + healPerLeak);
        }
    }

    /** Ones of full health that heal nothing. */
    public static HauntAction of(String definitionId, Rank rank, int most) {
        return new HauntAction(definitionId, rank, most, 1f, 0f);
    }

    public HauntAction withEach(float health, float heal) {
        return new HauntAction(this.definitionId, this.rank, this.most, health, heal);
    }
}
