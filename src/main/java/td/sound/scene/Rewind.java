package td.sound.scene;

/**
 * Time that a boss turns back while the game stands still for it.
 *
 * @param turn    which standstill of the game it is, so that one that follows another at once can be told from it
 * @param seconds how long it takes, on the wall clock
 * @param leadsOn whether the fight is another once it is over
 */
public record Rewind(int turn, double seconds, boolean leadsOn) {
}
