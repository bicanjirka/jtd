package td.ui.render;

import java.util.Optional;

/**
 * One of the lights of the Immaculate.
 *
 * @param reach how far it reaches, in pixels
 * @param share how far through it is, 0 to 1
 * @param stain whose colour it has; its own light if none
 */
public record ImmaculateDraw(Piece piece, float x, float y, float reach, float share, Optional<MarkerLook> stain, float alpha)
        implements ImmaculateBossDraw {

    /** What it is. */
    public enum Piece {
        /** A ring on the ground, running out as a debuff is washed off it. */
        RIPPLE,
        /** Rings of light running in to it, as it is about to heal. */
        DRAWN_IN,
        /** The light its closed bud holds, or lets go. */
        SHINE,
        /** What chips off it as it loses another tenth of its health. */
        CHIPS
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.CHIPS ? DrawHeight.LOW_AIR : DrawHeight.GROUND;
    }
}
