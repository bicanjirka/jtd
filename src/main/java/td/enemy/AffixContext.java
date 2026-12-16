package td.enemy;

/**
 * What an affix measures itself against, so it means as much on a small enemy as on a large one, and the one place a
 * power becomes numbers: a row gives {@link #powered} or {@link #climbing} of its strong value and never asks its power.
 *
 * @param rank               the rank the slot spawns at
 * @param memberHealthFactor turns a definition's base health into the health one member of the slot is sent with:
 *                           the shape's health multiplier over the health divisor
 * @param share              the share of its strong values the affix being applied gives: its power's, or all of them
 */
public record AffixContext(Rank rank, float memberHealthFactor, float share) {

    /** What a value that climbs with rank gives at each rank, as a share of its value at Champion. */
    private static final RankValues<Float> CLIMB = RankValues.of(0.25f, 0.4f, 0.6f, 0.8f, 1f);

    /** At {@code rank}, for a slot whose members are sent with {@code memberHealthFactor}, before any affix's share. */
    public AffixContext(Rank rank, float memberHealthFactor) {
        this(rank, memberHealthFactor, 1f);
    }

    /** The same slot, applying an affix carried as {@code carried}. */
    AffixContext applying(CarriedAffix carried) {
        return new AffixContext(this.rank, this.memberHealthFactor, carried.share());
    }

    /** The health one member of a slot of {@code definition} is sent with, never below one point. */
    public int memberHealthPoints(EnemyDefinition definition) {
        return Math.max(1, Math.round(definition.baseHealth() * this.memberHealthFactor));
    }

    /** {@code strong}, the affix's value at standard power, as the affix gives it here. */
    public float powered(float strong) {
        return strong * this.share;
    }

    /**
     * {@code atChampion}, its value at Champion at standard power, climbing with rank, as the affix gives it at this
     * rank.
     */
    public float climbing(float atChampion) {
        return this.powered(atChampion) * CLIMB.at(this.rank);
    }
}
