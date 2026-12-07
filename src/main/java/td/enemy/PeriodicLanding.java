package td.enemy;

/**
 * The periodic damage that landed on one enemy since the feed was last drained.
 *
 * @param target   the enemy it landed on
 * @param physical the Physical units it was worth, overkill included
 * @param magic    the Magic units it was worth, overkill included
 * @param killed   whether some of it killed
 */
public record PeriodicLanding(DefinedEnemyMob target, int physical, int magic, boolean killed) {
}
