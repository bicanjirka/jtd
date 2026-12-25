package td.sound.scene;

import td.board.GroundMotif;
import td.util.TickSpeed;

import java.util.Optional;

/**
 * Where the game stands, for what follows it and not a happening: the music, and how the rest is mixed.
 *
 * @param place      the motif of the level's ground; {@link GroundMotif#NONE} in the menu
 * @param standstill whether a boss's fight holds the game still
 * @param speed      how many times faster than normal the game runs; 0 while it is paused
 * @param approach   the next sound the rest of the mix makes way for before it is there
 */
public record Situation(GroundMotif place, WaveStage wave, Optional<Fight> fight, boolean standstill, double speed,
                        Ending ending, Optional<Approach> approach) {

    private static final Situation MENU = at(GroundMotif.NONE).withSpeed(TickSpeed.PAUSED.multiplier());

    /** A level on the ground of {@code place}, before its first wave, at normal speed. */
    public static Situation at(GroundMotif place) {
        return new Situation(place, WaveStage.BUILDING, Optional.empty(), false, TickSpeed.NORMAL.multiplier(), Ending.NONE,
                Optional.empty());
    }

    /** No level is played. */
    public static Situation menu() {
        return MENU;
    }

    public Situation withWave(WaveStage next) {
        return new Situation(this.place, next, this.fight, this.standstill, this.speed, this.ending, this.approach);
    }

    public Situation withFight(Optional<Fight> next) {
        return new Situation(this.place, this.wave, next, this.standstill, this.speed, this.ending, this.approach);
    }

    public Situation withStandstill(boolean next) {
        return new Situation(this.place, this.wave, this.fight, next, this.speed, this.ending, this.approach);
    }

    public Situation withSpeed(double next) {
        return new Situation(this.place, this.wave, this.fight, this.standstill, next, this.ending, this.approach);
    }

    public Situation withEnding(Ending next) {
        return new Situation(this.place, this.wave, this.fight, this.standstill, this.speed, next, this.approach);
    }

    public Situation withApproach(Optional<Approach> next) {
        return new Situation(this.place, this.wave, this.fight, this.standstill, this.speed, this.ending, next);
    }

    /** Whether no tick is due at this speed: in the menu and in a lost game too, whose ending says more than its pause. */
    public boolean isPaused() {
        return this.speed == TickSpeed.PAUSED.multiplier();
    }
}
