package td.ui.hud;

import td.ui.board.Headroom;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.paint.BodyPicturesTally;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Times how long a built frame takes to paint: on the event dispatch thread, which owns the painter as it does in the
 * game, into an opaque image of the board at one zoom, scaled as the board component scales it. For the performance
 * harness, which has no window: its thread only hands frames over and waits.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class FramePaintTimer {

    /** Well under the second AWT lets the event thread idle before it ends it. */
    private static final int KEEP_ALIVE_MILLIS = 250;

    private final BoardZoom zoom;
    private final Java2DFrameRenderer painter;
    private BufferedImage canvas = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);

    private FramePaintTimer(BoardZoom zoom, PaintClock told) {
        this.zoom = zoom;
        this.painter = new Java2DFrameRenderer(told);
    }

    /**
     * Runs {@code work}, which paints now and then, with the event thread kept from idling: a painter keeps its pictures
     * on the one thread it first painted on, and AWT ends an idle event thread and starts another.
     */
    public static <T> T keepingTheEventThread(Supplier<T> work) {
        Timer keepAlive = new Timer(KEEP_ALIVE_MILLIS, _ -> {
        });
        keepAlive.start();
        try {
            return work.get();
        } finally {
            keepAlive.stop();
        }
    }

    /** Times the whole paint only, painting as the game does. */
    public static FramePaintTimer whole(BoardZoom zoom) {
        return new FramePaintTimer(zoom, PaintClock.none());
    }

    /** Tells {@code clock} what each paint paints as well; reading a clock around every draw adds to the whole. */
    public static FramePaintTimer telling(BoardZoom zoom, PaintClock clock) {
        return new FramePaintTimer(zoom, clock);
    }

    /** Paints {@code frame} and returns the nanoseconds the paint alone took. */
    public long paint(RenderFrame frame) {
        return onEventThread(() -> {
            int width = this.zoom.toView(frame.maxX());
            int headroom = this.zoom.toView(Headroom.pixels(frame.scale()));
            int height = headroom + this.zoom.toView(frame.maxY());
            if (this.canvas.getWidth() != width || this.canvas.getHeight() != height) {
                this.canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D g2 = this.canvas.createGraphics();
            g2.translate(0, headroom);
            g2.scale(this.zoom.factor(), this.zoom.factor());
            long start = System.nanoTime();
            this.painter.paintBoard(g2, frame);
            long nanos = System.nanoTime() - start;
            g2.dispose();
            return nanos;
        });
    }

    /** What its painter keeps of the enemies' bodies, after the paints so far. */
    public BodyPicturesTally enemyBodiesKept() {
        return onEventThread(this.painter::enemyBodiesKept);
    }

    /** What of the last {@link #paint} went to pictures seen for the first time. */
    public long lastFirstSightNanos() {
        return this.painter.firstSightNanos();
    }

    /** What {@code work} gives, run on the event dispatch thread while this one waits. */
    private static <T> T onEventThread(Supplier<T> work) {
        List<T> given = new ArrayList<>(1);
        try {
            SwingUtilities.invokeAndWait(() -> given.add(work.get()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while the event thread worked", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("What the event thread ran failed", e.getCause());
        }
        return given.getFirst();
    }
}
