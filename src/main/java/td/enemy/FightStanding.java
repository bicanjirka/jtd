package td.enemy;

/**
 * Where a boss's fight stands, which its {@link Phases} follow.
 *
 * @param healthShare  the lowest share of its health it has been down to: no heal takes back a mark it has crossed
 * @param ticksOnBoard how long it has been on the board
 * @param called       what became of the bodies it called
 * @param piece        the piece of its course it has last been on the board on, the first being 0
 */
record FightStanding(float healthShare, int ticksOnBoard, CalledTally called, int piece) {
}
