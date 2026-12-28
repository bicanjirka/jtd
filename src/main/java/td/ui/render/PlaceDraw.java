package td.ui.render;

import td.board.GroundStir;

import java.util.List;
import java.util.Optional;

/**
 * How the place a finished level lies in lives at this moment: over its still ground, between two waves only.
 *
 * @param seconds the wall clock
 * @param begun   whether nothing leads to this ground: the game has only begun or been loaded, or been taken past the
 *                round whose end turns the place over
 * @param life    how much of it stirs: 1 between waves, 0 while one is out
 * @param torn    how far an opened ground's tear stands open
 * @param spread  how far this stage may have spread over the one before it, 1 for as far as it goes
 * @param stirs   what of it is heard too
 * @param scene   the scene this stage came in, if it came in one
 */
public record PlaceDraw(PlaceStage stage, double seconds, boolean begun, double life, double torn, double spread, List<GroundStir> stirs,
                        Optional<PlaceScene> scene) {

    /** The same with {@code stirs} on it. */
    public PlaceDraw withStirs(List<GroundStir> stirs) {
        return new PlaceDraw(this.stage, this.seconds, this.begun, this.life, this.torn, this.spread, stirs, this.scene);
    }

    /** How much of what is loud stirs: it goes well before the rest does as a wave is sent, and comes back after it. */
    public double loudness() {
        return Math.clamp(3 * this.life - 2, 0, 1);
    }
}
