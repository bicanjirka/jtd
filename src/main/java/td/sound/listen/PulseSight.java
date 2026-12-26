package td.sound.listen;

import td.util.TickSpeed;

/**
 * What a pulse knows that the world does not hold.
 *
 * @param game  which game is in play, a count that rises with each one
 * @param time  the tick last run
 * @param speed how many times faster than normal the game runs; 0 while it is paused
 * @param standstill how long the standstill the game is in lasts from its start to its end, in seconds; 0 for none
 */
public record PulseSight(int game, int time, double speed, double standstill, RoundSight round) {

    /** At normal speed, and the game not held still. */
    public static PulseSight at(int game, int time, RoundSight round) {
        return new PulseSight(game, time, TickSpeed.NORMAL.multiplier(), 0, round);
    }

    public PulseSight withSpeed(double next) {
        return new PulseSight(this.game, this.time, next, this.standstill, this.round);
    }

    public PulseSight withStandstill(double seconds) {
        return new PulseSight(this.game, this.time, this.speed, seconds, this.round);
    }
}
