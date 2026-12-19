package td.tower.sniper;

/**
 * How a Long Shot is aimed and what it deals.
 *
 * @param aimTicks     how long the rifle aims before it fires
 * @param damageFactor what the shot deals, in shots
 * @param lineShare    what every other enemy near its line takes, a share of the shot's damage
 * @param widthCells   how near the line an enemy must be, in cells
 */
record LongShot(int aimTicks, float damageFactor, float lineShare, float widthCells) {
}
