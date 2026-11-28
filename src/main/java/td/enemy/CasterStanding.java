package td.enemy;

/** How a caster stands this tick, for a trigger that waits on a level, an idle spell or its kin. */
public interface CasterStanding {

    /** Current health over max health, in {@code [0, 1]}. */
    float healthFraction();

    /** {@code 0} on the tick a hit landed. */
    int ticksSinceLastHit();

    /** Whether any enemy of {@code definitionId} is on the board and not dead, this mob aside. */
    boolean kinAlive(String definitionId);
}
