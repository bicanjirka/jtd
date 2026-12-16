package td.ui.render;

import td.board.BoardGeometry;

import java.util.List;

/**
 * The chequered field round the feet of the Grandmaster and of its order: the same squares of the board wherever they go.
 *
 * @param clock how far round the first foot's squares a hand of light has come, 0 to 1
 */
public record GrandmasterFieldDraw(BoardGeometry board, List<Foot> feet, Ledger ledger, float clock, float alpha) implements GrandmasterBossDraw {

    public GrandmasterFieldDraw {
        feet = List.copyOf(feet);
    }

    /** Where one stands, how far its squares reach, and how bright a hit on it flares in them, 0 to 1. */
    public record Foot(float x, float y, float reach, float flare) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
