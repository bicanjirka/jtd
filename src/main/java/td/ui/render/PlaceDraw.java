package td.ui.render;

import td.board.GroundStir;

import java.util.List;

/**
 * How the place a finished level lies in lives at this moment: over its still ground, between two waves only.
 *
 * @param seconds the wall clock
 * @param begun   whether the game has only begun or been loaded, so that nothing went before it
 * @param life    how much of it stirs: 1 between waves, 0 while one is out
 * @param torn    how far an opened ground's tear stands open
 * @param spread  how far this stage may have spread over the one before it, 1 for as far as it goes
 * @param stirs   what of it is heard too
 * @param calm    for how many seconds of the game's own clock the board has been calm since a wave was over: what a
 *                scene that a round's end begins is timed by. Negative while a wave is out, and where none was over before
 */
public record PlaceDraw(PlaceStage stage, double seconds, boolean begun, double life, double torn, double spread, List<GroundStir> stirs,
                        double calm) {

    /** The same with {@code stirs} on it. */
    public PlaceDraw withStirs(List<GroundStir> stirs) {
        return new PlaceDraw(this.stage, this.seconds, this.begun, this.life, this.torn, this.spread, stirs, this.calm);
    }

    /** How much of what is loud stirs: it goes well before the rest does as a wave is sent, and comes back after it. */
    public double loudness() {
        return Math.clamp(3 * this.life - 2, 0, 1);
    }
}
