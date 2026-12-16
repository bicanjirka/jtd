package td.enemy;

import td.util.TickRate;

import java.util.Optional;

/**
 * Calls {@code members} of {@code definitionId} at {@code rank}, one behind another, to where the caster's lane begins;
 * a rule of its fight may call them elsewhere ({@link SquadPlace}). They pay nothing.
 *
 * @param healthShare how much of the caster's full health each has; empty for the health of its own kind at its rank
 * @param warnedTicks how long after the call the first of them steps on
 */
public record SquadAction(String definitionId, Rank rank, int members, Optional<Float> healthShare, int warnedTicks)
        implements BirthAction {

    private static final int SOON_TICKS = Math.round(1.5f * TickRate.TICKS_PER_SECOND);

    /** Each with {@code healthShare} of the caster's full health. */
    public SquadAction(String definitionId, Rank rank, int members, float healthShare, int warnedTicks) {
        this(definitionId, rank, members, Optional.of(healthShare), warnedTicks);
    }

    /** The same squad, of {@code count} bodies. */
    public SquadAction withMembers(int count) {
        return new SquadAction(this.definitionId, this.rank, count, this.healthShare, this.warnedTicks);
    }

    /** {@code members} Elites, soon after the call. */
    public static SquadAction ofElites(String definitionId, int members, float healthShare) {
        return new SquadAction(definitionId, Rank.ELITE, members, healthShare, SOON_TICKS);
    }

    /** {@code members} at {@code rank}, as healthy as their kind is at it, soon after the call. */
    public static SquadAction ofTheirKind(String definitionId, Rank rank, int members) {
        return new SquadAction(definitionId, rank, members, Optional.empty(), SOON_TICKS);
    }
}
