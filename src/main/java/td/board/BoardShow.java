package td.board;

import java.util.List;

/** What a frame shows of the board that is heard too: the mood its ground is in, and what stirs on the ground. */
public record BoardShow(BoardMood mood, List<GroundStir> stirs) {

    private static final BoardShow CALM = new BoardShow(BoardMood.calm(), List.of());

    /** The level's own board, on which nothing stirs. */
    public static BoardShow calm() {
        return CALM;
    }
}
