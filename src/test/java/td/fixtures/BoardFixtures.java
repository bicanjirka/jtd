package td.fixtures;

import td.board.BoardGround;
import td.board.GroundMotif;
import td.board.Landmark;

import java.util.List;

/**
 * The default test board scale, and cell-to-pixel-centre conversion so tests name cells, not
 * pixels.
 */
public final class BoardFixtures {

    public static final int SCALE = 32;

    private BoardFixtures() {
    }

    public static int cellCenter(int cellIndex) {
        return cellIndex * SCALE + SCALE / 2;
    }

    /** A ground with {@code landmarks} on it. */
    public static BoardGround groundWith(Landmark... landmarks) {
        return BoardGround.of(0, GroundMotif.COMB, 0).withLandmarks(List.of(landmarks));
    }
}
