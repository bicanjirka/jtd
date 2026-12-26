package td.board;

/**
 * A level's ground as the menu shows it.
 *
 * @param isAwake whether it is the one that moves
 * @param beats   how many times what is loud in it has happened so far
 */
public record LivingGround(GroundMotif motif, boolean isAwake, long beats) {
}
