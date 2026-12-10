package td.enemy;

/**
 * Where a boss's fight stands, which its {@link Phases} follow.
 *
 * @param ticksOnBoard how long it has been on the board
 * @param called       how many bodies it has called
 */
record FightStanding(float healthShare, int ticksOnBoard, int called) {
}
