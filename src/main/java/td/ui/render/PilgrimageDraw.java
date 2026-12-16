package td.ui.render;

/**
 * One piece of the Pilgrimage's fight.
 *
 * @param reach how far it reaches, in board pixels
 * @param share how far through it is, or how far open
 */
public record PilgrimageDraw(Piece piece, float x, float y, float reach, float share) implements PilgrimageBossDraw {

    public enum Piece {
        /** The hood at the head of the lane, out of whose dark the march comes. */
        GATE,
        /** The last lamp of all goes out. */
        BARE,
        /** Its hood falls empty, and what was in it goes home. */
        EMPTIES
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case GATE, BARE -> DrawHeight.GROUND;
            case EMPTIES -> DrawHeight.HIGH_AIR;
        };
    }
}
