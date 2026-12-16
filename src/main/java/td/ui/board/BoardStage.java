package td.ui.board;

import td.ui.render.PaintFamily;

/** What the board painter paints outside the scene's draws, as one block each, and the family each is charged to. */
public enum BoardStage {

    /** The ground's picture with the shadows and the dark on it, the cracks and the cell grid. */
    GROUND(PaintFamily.GROUND_AND_FIELDS),
    /** The path's marks and the highlighted cells. */
    PATH_MARKS(PaintFamily.SIGNALS),
    ZONE_PATCHES(PaintFamily.GROUND_AND_FIELDS),
    BOARD_FLASH(PaintFamily.SHOTS_IMPACTS_FIRE);

    private final PaintFamily family;

    BoardStage(PaintFamily family) {
        this.family = family;
    }

    public PaintFamily family() {
        return this.family;
    }
}
