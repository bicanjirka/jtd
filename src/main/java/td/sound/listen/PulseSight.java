package td.sound.listen;

/**
 * What a pulse knows that the world does not hold.
 *
 * @param game  which game is in play, a count that rises with each one
 * @param time  the tick last run
 * @param speed how many times faster than normal the game runs; 0 while it is paused
 */
public record PulseSight(int game, int time, double speed, RoundSight round) {
}
