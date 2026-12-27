package td.ui.render;

/**
 * How the place a finished level lies in lives at this moment: over its still ground, between two waves only.
 *
 * @param seconds the wall clock
 * @param begun   whether the game has only begun or been loaded, so that nothing went before it
 * @param life    how much of it stirs: 1 between waves, 0 while one is out
 * @param torn    how far an opened ground's tear stands open
 */
public record PlaceDraw(PlaceStage stage, double seconds, boolean begun, double life, double torn) {

    /** How much of what is loud stirs: it goes well before the rest does as a wave is sent, and comes back after it. */
    public double loudness() {
        return Math.clamp(3 * this.life - 2, 0, 1);
    }
}
