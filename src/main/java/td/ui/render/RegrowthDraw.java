package td.ui.render;

/**
 * A moment of the Regrowth's, {@code share} of the way through, {@code reach} board pixels round ({@code x, y}).
 *
 * @param seed what scatters what it throws up, another for another throw
 */
public record RegrowthDraw(Piece piece, float x, float y, float reach, float share, int seed) implements RegrowthBossDraw {

    public enum Piece {
        /** Great tails break out of the ground round it, lash and sink back. */
        OUTBREAK,
        /** The same as it falls: they wither and topple. */
        THROES,
        /** Scraps of old hide fly off it. */
        HIDE,
        /** A tail that fed it dies. */
        SNAP,
        /** What feeds it arrives. */
        FED,
        /** Where it fell, something small still grows. */
        BUD
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.BUD ? DrawHeight.GROUND : DrawHeight.LOW_AIR;
    }
}
