package td.enemy;

/**
 * What an enemy has been through so far.
 *
 * @param damageTaken    all the damage that landed on it, in points
 * @param dodges         how many hits it dodged
 * @param secondsOnBoard how long it has been on the board, in whole seconds
 */
public record EnemyRecord(int damageTaken, int dodges, int secondsOnBoard) {
}
