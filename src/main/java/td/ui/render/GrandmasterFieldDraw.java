package td.ui.render;

import td.board.BoardGeometry;

import java.util.List;

/** The chequered field round the feet of the Grandmaster and of its order: the same squares of the board wherever they go. */
public record GrandmasterFieldDraw(BoardGeometry board, List<Foot> feet, Ledger ledger, float alpha) implements GrandmasterBossDraw {

    /** Where one stands, how far its squares reach, and how bright a hit on it flares in them, 0 to 1. */
    public record Foot(float x, float y, float reach, float flare) {
    }
}
