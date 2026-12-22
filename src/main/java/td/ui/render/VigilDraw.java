package td.ui.render;

/**
 * A light of the Vigil's that is not a candle of its ring.
 *
 * @param y       its middle up and down, or its foot if it stands
 * @param reach   how far it reaches, in board pixels
 * @param heading the way the Vigil faces, in radians
 * @param share   how far through it is, 0 to 1, or how strong
 * @param last    whether it shines in the Vigil's last phase, and so in its last light
 */
public record VigilDraw(Piece piece, float x, float y, float reach, double heading, float share, float seconds, float alpha,
                        boolean last)
        implements VigilBossDraw {

    /** What it is, and what its share counts. */
    public enum Piece {
        /** Its Absolution running out over the board. */
        ABSOLVED,
        /** The candles' lights going up as it absolves itself. */
        PILLARS,
        /** The cross of light it runs in, laid over the board. */
        CROSS,
        /** The light of the flame it carries, behind it. */
        FLAME_LIGHT,
        /** The one flame it carries. */
        FLAME,
        /** Where it fell, the night giving way to its window in every colour. */
        DAWN,
        /** Its sword, planted where it fell. */
        SWORD
    }

    @Override
    public boolean floatsBefore() {
        return this.piece == Piece.FLAME;
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case ABSOLVED, CROSS, DAWN -> DrawHeight.GROUND;
            case FLAME_LIGHT, FLAME, SWORD -> DrawHeight.STANDING;
            case PILLARS -> DrawHeight.LOW_AIR;
        };
    }
}
