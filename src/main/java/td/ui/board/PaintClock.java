package td.ui.board;

import td.ui.render.PaintFamily;

/**
 * Told when the board painter starts and ends painting what a {@link PaintFamily} is charged for, so the performance
 * harness can time the paint by family. The game paints with {@link #none()}.
 */
public interface PaintClock {

    /** Painting what {@code family} is charged for starts. */
    void enter(PaintFamily family);

    /** What the last {@link #enter} named is painted. */
    void leave();

    /** A clock that keeps no time. */
    static PaintClock none() {
        return new PaintClock() {
            @Override
            public void enter(PaintFamily family) {
                // Nothing is timed.
            }

            @Override
            public void leave() {
                // Nothing is timed.
            }
        };
    }
}
