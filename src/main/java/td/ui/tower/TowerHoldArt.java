package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.Edged;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.MarkerLook;
import td.ui.render.TowerLife;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Paints what a tower is held by. One jammed or blinded has a crisp band of the enemies' disruption colour round its outline, wider the harder it
 * is held, and at its foot, one to each side, what holds it, cut as it stands in the ground that does it: hooked stings
 * for a jam, broken panes of mirror for a blinding. A selected tower has a thinner band in the ink of the player's hand,
 * outside the enemies' where both are round it.
 */
final class TowerHoldArt {

    /** How wide the band is, in cells, at the lightest hold and how much wider at the hardest. */
    private static final float WIDTH_LEAST = 0.055f;
    private static final float WIDTH_GROWTH = 0.045f;
    private static final Color BAND = MarkerLooks.color(MarkerLook.DISRUPTION);
    private static final Color BAND_SHADE = BeingPainter.mix(BAND, new Color(0x1c0c24), 0.55);
    /** How much of the enemies' band is lit, from the outline out. */
    private static final float BAND_LIT = 0.62f;
    /** The selected band's white and its whole width, past the outline or past the enemies' band round it. */
    private static final float SELECTED_LIT = 0.05f;
    private static final float SELECTED_WIDTH = 0.08f;
    /** How much more white the selected band has on a held tower, whose own band and pieces are pale too. */
    private static final float SELECTED_OVER_HELD = 0.025f;
    private static final Color SELECTED = MarkerLooks.color(MarkerLook.AIM);
    private static final Color SELECTED_SHADE = new Color(0x15131c);
    /** A piece's height in cells at the lightest hold and how much taller at the hardest. */
    private static final double PIECE_LEAST = 0.36;
    private static final double PIECE_GROWTH = 0.08;
    /** How far toward the viewer of the tower's middle a piece stands, in cells. */
    private static final double AHEAD = 0.3;
    private static final double PANE_SHARE = 0.86;
    /** How much of a claw, from its back, is lit. */
    private static final double CLAW_LIT = 0.62;

    /** What holds a tower. A claw grips it from outside, so that it breaks the body's outline; a pane stands on its foot. */
    private enum Piece {
        STING(0.5),
        MIRROR(0.34);

        /** How far out from the tower's middle it stands, in cells. */
        private final double out;

        Piece(double out) {
            this.out = out;
        }
    }

    /** One kept piece: what it is, its side, its height in board pixels. */
    private record PieceLook(Piece piece, int side, int high) {
    }

    private TowerHoldArt() {
    }

    static void bands(Graphics2D g2, TowerSpriteDraw tower, int scale) {
        TowerLife life = tower.life();
        float held = life.jammed() || life.blinded() ? WIDTH_LEAST + WIDTH_GROWTH * strengthOf(life) : 0f;
        if (tower.selected()) {
            float inside = held > 0f ? held + SELECTED_OVER_HELD : 0f;
            TowerSprites.paintBand(g2, tower, Edged.of(SELECTED, SELECTED_SHADE, inside + SELECTED_LIT,
                    inside + SELECTED_WIDTH), scale);
        }
        if (held > 0f) {
            TowerSprites.paintBand(g2, tower, Edged.of(BAND, BAND_SHADE, held * BAND_LIT, held), scale);
        }
    }

    static void snag(Graphics2D g2, TowerSpriteDraw tower, int scale) {
        TowerLife life = tower.life();
        int high = (int) Math.round((PIECE_LEAST + PIECE_GROWTH * strengthOf(life)) * scale);
        piece(g2, tower, life.jammed() ? Piece.STING : Piece.MIRROR, -1, high, scale);
        piece(g2, tower, life.blinded() ? Piece.MIRROR : Piece.STING, 1, high, scale);
    }

    private static float strengthOf(TowerLife life) {
        return Math.min(life.drained(), 1f);
    }

    /** {@code piece} at the {@code side} of {@code tower}'s foot; it stands still, since a hold lasts. */
    private static void piece(Graphics2D g2, TowerSpriteDraw tower, Piece piece, int side, int high, int scale) {
        Stamps.paint(g2, new PieceLook(piece, side, high), (float) (tower.centerX() + side * piece.out * scale),
                (float) (tower.centerY() + AHEAD * scale), high * 1.6, g -> BlastPen.round(g, 0, 0, high, pen -> {
                    switch (piece) {
                        case STING -> claw(pen, -side);
                        case MIRROR -> LeftGroundArt.mirror(pen, PANE_SHARE, side > 0 ? 0 : 1, 0, 0);
                    }
                }));
    }

    /** A sting as it stands in the ground, but in light tones, since it lies over a tower: its point hooked to {@code side}. */
    private static void claw(BlastPen pen, int side) {
        pen.fill(LeftGroundArt.hook(1, side, 0, 1), EffectLook.STING_SHADE, 1);
        pen.fill(LeftGroundArt.hook(1, side, 0, CLAW_LIT), EffectLook.STING_LIT, 1);
        pen.fill(LeftGroundArt.rootBand(1, side), EffectLook.STING, 1);
    }
}
