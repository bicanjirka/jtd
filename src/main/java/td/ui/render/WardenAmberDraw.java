package td.ui.render;

/**
 * Amber of the Warden's at ({@code x, y}): the cracks over the shell she lies in, or the block that closes over her as she
 * is killed.
 *
 * @param size  how far the cracks reach from their middle at ({@code x, y}), or how wide the block stands on its foot there
 * @param share how far the shell has cracked, or how high the block has welled up, 0 to 1
 */
public record WardenAmberDraw(Piece piece, float x, float y, float size, float share, float alpha) implements WardenBossDraw {

    /** What it is. */
    public enum Piece {
        /** Cracks spreading over the shell. */
        CRACKS,
        /** A block of amber with her shape inside, lit from behind. */
        BLOCK
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }

    @Override
    public boolean floatsBefore() {
        return this.piece == Piece.CRACKS;
    }
}
