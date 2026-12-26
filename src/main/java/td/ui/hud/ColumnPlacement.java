package td.ui.hud;

import java.awt.Rectangle;

/**
 * Where a window stands with a column at its left: as much wider as the column, to the left, so the rest of it stays where
 * it was. It never leaves the screen for that, and grows no wider than it: the board gives up what is missing.
 *
 * @param window the window's place
 * @param grown  how much of its width is there for the column
 * @param moved  how far left of its own place it was moved for the column
 */
record ColumnPlacement(Rectangle window, int grown, int moved) {

    /** A window with no column yet. */
    static ColumnPlacement without(Rectangle window) {
        return new ColumnPlacement(window, 0, 0);
    }

    /** The window as the player has it by now, moved or resized since; what it was given for the column is its still. */
    ColumnPlacement at(Rectangle now) {
        return new ColumnPlacement(now, this.grown, this.moved);
    }

    /** With a column of {@code width}, on a screen that has {@code room} for windows. */
    ColumnPlacement fit(int width, Rectangle room) {
        int own = this.window.width - this.grown;
        int left = this.window.x + this.moved;
        int whole = Math.max(own, Math.min(own + width, room.width));
        int x = left - (whole - own);
        if (whole > own) {
            x = Math.max(room.x, Math.min(x, room.x + room.width - whole));
        }
        return new ColumnPlacement(new Rectangle(x, this.window.y, whole, this.window.height), whole - own, left - x);
    }
}
