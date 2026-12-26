package td.ui.hud;

import td.ui.menu.MenuLeave;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.Timer;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The menu on its way out, over a window that has turned to the level already. It stands still until the level can be
 * painted, so that loading one never shows as a jerk, and a press of the mouse ends it. Once it is over it is hidden, and
 * the window paints itself again from then on.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelEntrance extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int FRAME_MILLIS = 16;
    /** A frame that comes later than this moves nothing further, so a hitch never shows as a jump. */
    private static final double LONGEST_STEP = 0.05;

    private final Timer frames = new Timer(FRAME_MILLIS, _ -> this.showNextFrame());
    /** Paints what of the level moves by itself. */
    private transient Consumer<Graphics2D> board = _ -> {
    };
    /** What it shows; none while it is hidden, for its pictures are as large as the window. */
    private transient Optional<MenuLeave> leave = Optional.empty();
    private long frameAt;

    LevelEntrance() {
        this.setOpaque(true);
        this.setVisible(false);
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // The second press of a double-click on the card was not meant for what covers it by now.
                if (e.getClickCount() == 1) {
                    LevelEntrance.this.end();
                }
            }
        });
    }

    /** Covers the window it is in at once, with the menu as {@code next} has it. */
    void begin(MenuLeave next) {
        this.end();
        this.leave = Optional.of(next);
        this.setBounds(0, 0, this.getParent().getWidth(), this.getParent().getHeight());
        this.setVisible(true);
    }

    /** The window has grown by {@code width} at its left: what it covers stays where it was on the screen. */
    void standAside(int width) {
        this.setLocation(width, 0);
    }

    /** The level can be painted, all of it by {@code whole} and what moves in it by {@code board}: the menu goes from now on. */
    void levelIsReady(Consumer<Graphics2D> whole, Consumer<Graphics2D> board) {
        this.leave.filter(_ -> !this.frames.isRunning()).ifPresent(shown -> {
            this.board = board;
            this.paintLevel(shown, whole);
            this.frameAt = System.nanoTime();
            this.frames.start();
        });
    }

    /** Takes what is left of the menu away; nothing where none is. */
    void end() {
        this.frames.stop();
        this.leave = Optional.empty();
        this.setVisible(false);
    }

    /** {@code painter} paints the window's content from its own corner. */
    private void paintLevel(MenuLeave shown, Consumer<Graphics2D> painter) {
        shown.paintLevel(g -> {
            g.translate(-this.getX(), -this.getY());
            painter.accept(g);
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        this.leave.ifPresent(shown -> shown.paint((Graphics2D) g));
    }

    private void showNextFrame() {
        this.leave.ifPresent(this::showNextFrameOf);
    }

    private void showNextFrameOf(MenuLeave shown) {
        long now = System.nanoTime();
        if (shown.isOpen()) {
            this.paintLevel(shown, this.board);
        }
        shown.advance(Math.min(LONGEST_STEP, (now - this.frameAt) / 1e9));
        this.frameAt = now;
        if (shown.isOver()) {
            this.end();
        } else {
            this.repaint();
        }
    }
}
