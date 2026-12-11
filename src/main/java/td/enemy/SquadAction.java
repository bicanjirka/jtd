package td.enemy;

import td.util.TickRate;

/**
 * Calls {@code members} of {@code definitionId} at {@code rank}, one behind another, to where the caster's lane begins,
 * each with {@code healthShare} of the caster's full health; they pay nothing.
 *
 * @param warnedTicks how long after the call the first of them steps on
 */
public record SquadAction(String definitionId, Rank rank, int members, float healthShare, int warnedTicks) implements BirthAction {

    /** {@code members} Elites, a second and a half after the call. */
    public static SquadAction ofElites(String definitionId, int members, float healthShare) {
        return new SquadAction(definitionId, Rank.ELITE, members, healthShare, Math.round(1.5f * TickRate.TICKS_PER_SECOND));
    }
}
