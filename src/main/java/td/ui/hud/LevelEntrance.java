package td.ui.hud;

import td.ui.menu.MenuLeave;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Optional;

/**
 * The menu on its way out, over a window that turns to the level meanwhile. It sets out at once; the level is laid behind it
 * a part at a time, so that no frame of the way waits for all of it, and shows once it is whole. A press of the mouse ends
 * it, and so does a window that changes its size. Once it is over it is hidden, and the window paints itself again from then on.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelEntrance extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int FRAME_MILLIS = 16;
    /** A frame that comes later than this moves nothing further, so a hitch never shows as a jump. */
    private static final double LONGEST_STEP = 0.05;

    private final Timer frames = new Timer(FRAME_MILLIS, _ -> this.showNextFrame());
    /** What it shows; none while it is hidden, for its pictures are as large as the window. */
    private transient Optional<MenuLeave> leave = Optional.empty();
    /** The level behind it; none until its first part is to be laid. */
    private transient Optional<Level> level = Optional.empty();
    /** The size of the window it covers. */
    private Dimension window = new Dimension();
    private long frameAt;

    /** The level's panels in {@code game}, its board in {@code room}, and in {@code left} those yet to be laid. */
    private record Level(Container game, BoardRoom room, Deque<Component> left) {
    }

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

    /** Covers the window it is in, and has the menu as {@code next} has it go from now on. */
    void begin(MenuLeave next) {
        this.end();
        this.leave = Optional.of(next);
        this.setBounds(0, 0, this.getParent().getWidth(), this.getParent().getHeight());
        this.window = this.windowSize();
        this.setVisible(true);
        this.frameAt = System.nanoTime();
        this.frames.start();
    }

    /** The window has grown by {@code width} at its left: what it covers stays where it was on the screen. */
    void standAside(int width) {
        this.setLocation(width, 0);
        this.window = this.windowSize();
    }

    /**
     * Has the board of the level in {@code game}, which stands in {@code room}, made ready, and then lays one part more of
     * that level: for each frame of the level until all of it is there.
     */
    void layLevel(Container game, BoardRoom room) {
        this.leave.ifPresent(shown -> shown.paintLevel(g -> {
            if (room.isReady(g) && shown.awaitsLevel()) {
                this.layNext(shown, g, this.level.orElseGet(() -> this.beginLevel(g, game, room)));
            }
        }));
    }

    private Level beginLevel(Graphics2D g, Container game, BoardRoom room) {
        g.setColor(Hud.BACKGROUND);
        g.fillRect(0, 0, this.getWidth(), this.getHeight());
        Level begun = new Level(game, room, new ArrayDeque<>(Arrays.stream(game.getComponents()).filter(Component::isVisible).toList()));
        this.level = Optional.of(begun);
        return begun;
    }

    private void layNext(MenuLeave shown, Graphics2D g, Level behind) {
        Component next = behind.left().remove();
        this.toContent(g, behind);
        g.translate(next.getX(), next.getY());
        g.clipRect(0, 0, next.getWidth(), next.getHeight());
        next.paint(g);
        if (behind.left().isEmpty()) {
            shown.levelIsLaid();
        }
    }

    /** Takes what is left of the menu away; nothing where none is. */
    void end() {
        this.frames.stop();
        this.leave = Optional.empty();
        this.level = Optional.empty();
        this.setVisible(false);
    }

    /** Has {@code g}, which draws from this one's corner, draw from the corner of the panels' parent. */
    private void toContent(Graphics2D g, Level behind) {
        Point corner = SwingUtilities.convertPoint(behind.game(), 0, 0, this);
        g.translate(corner.x, corner.y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        this.leave.ifPresent(shown -> shown.paint((Graphics2D) g));
    }

    private void showNextFrame() {
        if (this.windowSize().equals(this.window)) {
            this.leave.ifPresent(this::showNextFrameOf);
        } else {
            this.end();
        }
    }

    private void showNextFrameOf(MenuLeave shown) {
        long now = System.nanoTime();
        if (shown.isOpen()) {
            // What of the level moves by itself.
            this.level.ifPresent(behind -> shown.paintLevel(g -> {
                this.toContent(g, behind);
                behind.room().paintBoard(g, behind.game());
            }));
        }
        shown.advance(Math.min(LONGEST_STEP, (now - this.frameAt) / 1e9));
        this.frameAt = now;
        if (shown.isOver()) {
            this.end();
        } else {
            this.repaint();
        }
    }

    private Dimension windowSize() {
        return SwingUtilities.getWindowAncestor(this).getSize();
    }
}
