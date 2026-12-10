package td.enemy;

/** What a fired ability brings onto the board out of its caster. */
public interface BirthActions {

    /** Spawns what {@code spawn} names, optionally consuming this mob. */
    void spawnEnemies(SpawnEnemiesAction spawn);

    /** Breaks this mob, as it dies, into what {@code split} names. */
    void split(SplitAction split);

    /** Sends what {@code sending} names in this mob's place, which is away until they have ended. */
    void sendInPlace(SendInPlaceAction sending);
}
