package td.ui.board;

import td.ui.render.BoardDraw;

/**
 * Told when the board painter starts and ends painting each stage and each draw, so the performance harness can time
 * the paint by what it paints. The game paints with {@link #none()}.
 */
public interface PaintClock {

    /** Painting {@code stage} starts. */
    void enter(BoardStage stage);

    /** Painting {@code draw} starts. */
    void enter(BoardDraw draw);

    /** What was entered last is painted. */
    void leave();

    /** A clock that keeps no time. */
    static PaintClock none() {
        return new PaintClock() {
            @Override
            public void enter(BoardStage stage) {
                // Nothing is timed.
            }

            @Override
            public void enter(BoardDraw draw) {
                // Nothing is timed.
            }

            @Override
            public void leave() {
                // Nothing is timed.
            }
        };
    }
}
