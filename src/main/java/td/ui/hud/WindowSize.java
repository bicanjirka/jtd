package td.ui.hud;

import td.util.ThreadConfined;

import javax.swing.JFrame;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/** How large the game's window opens, and the least it can be made: as the game needs it and the screen has room for. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WindowSize {

    /** The board's room across in a game window opened at its size. */
    private static final int BOARD_WIDTH = 850;
    /** Room for the header's figures over the board, with a few of the rounds. */
    private static final int LEAST_BOARD_WIDTH = 420;
    private static final int GAME_WIDTH = SideBar.WIDTH + BOARD_WIDTH + PanelGameConsole.WIDTH;
    /** The height a game window opens at, and the least it can be: the column's panels never shrink to fit. */
    private static final int GAME_HEIGHT = 800;
    private static final int LEAST_GAME_HEIGHT = 740;

    private final JFrame window;
    private final SideColumn column;

    WindowSize(JFrame window, SideColumn column) {
        this.window = window;
        this.column = column;
    }

    /** Whether the window has room for a game as the player has it. */
    boolean holdsGame() {
        Dimension game = gameSize();
        return this.window.getWidth() >= game.width && this.window.getHeight() >= game.height;
    }

    /** Opens the window in the middle of the screen at a game's size, or as large as the screen has room for. */
    void open() {
        this.window.setMinimumSize(null);
        this.window.setSize(gameSize());
        this.window.setLocationRelativeTo(null);
    }

    /** Holds the window to the least a game needs, and has a panel of the developer's come beside it: by how much it grew. */
    int fitGame() {
        this.window.setMinimumSize(null);
        int width = this.window.getWidth();
        this.column.forgetPlace(new Dimension(SideBar.WIDTH + LEAST_BOARD_WIDTH + PanelGameConsole.WIDTH, LEAST_GAME_HEIGHT));
        this.column.fit();
        return this.window.getWidth() - width;
    }

    /** Opens the window for the menu, as large as for a game so that starting one doesn't resize it, with no least size. */
    void openForMenu() {
        this.open();
        this.column.forgetPlace(new Dimension());
    }

    private static Dimension gameSize() {
        Rectangle room = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        return new Dimension(Math.min(GAME_WIDTH, room.width), Math.max(LEAST_GAME_HEIGHT, Math.min(GAME_HEIGHT, room.height)));
    }
}
