package td.ui.render;

import td.board.BoardGeometry;

import java.util.List;

/**
 * The whole board as the Grandmaster's chessboard, a square a cell.
 *
 * @param reach  how far from ({@code x, y}) its squares have come up, in board pixels
 * @param shown  how strongly they show, 0 to 1
 * @param gone   how far through going out, one by one and the farthest first, they are, 0 to 1
 * @param fronts what runs out over it
 */
public record GrandmasterBoardDraw(BoardGeometry board, float x, float y, float reach, float shown, float gone,
                                   List<Front> fronts) implements GrandmasterBossDraw {

    public GrandmasterBoardDraw {
        fronts = List.copyOf(fronts);
    }

    /** A front lighting the squares {@code radius} out from a point as it passes, {@code strength} bright. */
    public record Front(float x, float y, float radius, float strength) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
