package td.ui.hud;

import td.ui.control.ClickListener;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** What the pointer does on the board panel, handed on at board pixels. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class BoardPanelPointer {

    private BiConsumer<Point, Boolean> pressed = (_, _) -> {
    };
    private Consumer<Point> dragged = _ -> {
    };
    private BiConsumer<Point, Boolean> released = (_, _) -> {
    };
    private Runnable left = () -> {
    };

    /**
     * Listens on {@code panel}, which holds {@code board}.
     *
     * @param clicked a click on the board
     * @param moved   the pointer moved over the board
     */
    BoardPanelPointer(JPanel panel, GameBoard board, Consumer<Point> clicked, Consumer<Point> moved) {
        panel.addMouseListener(new ClickListener(press -> clicked.accept(board.boardPixelAt(press))));
        panel.addMouseListener(new MouseAdapter() {
            public void mouseExited(MouseEvent evt) {
                BoardPanelPointer.this.left.run();
            }

            public void mousePressed(MouseEvent evt) {
                BoardPanelPointer.this.pressed.accept(board.boardPixelAt(evt), evt.getButton() == MouseEvent.BUTTON1);
            }

            public void mouseReleased(MouseEvent evt) {
                BoardPanelPointer.this.released.accept(board.boardPixelAt(evt), evt.getButton() == MouseEvent.BUTTON1);
            }
        });
        panel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent evt) {
                moved.accept(board.boardPixelAt(evt));
            }

            public void mouseDragged(MouseEvent evt) {
                BoardPanelPointer.this.dragged.accept(board.boardPixelAt(evt));
            }
        });
    }

    /**
     * What the board's buttons do besides a click: a press, a drag and a release, the press and the release with whether
     * the button is the primary one.
     */
    public void onButtons(BiConsumer<Point, Boolean> press, Consumer<Point> drag, BiConsumer<Point, Boolean> release) {
        this.pressed = press;
        this.dragged = drag;
        this.released = release;
    }

    /** What happens as the pointer leaves the board. */
    public void onLeft(Runnable action) {
        this.left = action;
    }
}
