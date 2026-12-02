package td.ui.hud;

import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.enemy.EnemySprites;
import td.ui.render.PaintFamily;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;

import javax.swing.SwingUtilities;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;

/**
 * Times how long a built frame takes to paint: on the event dispatch thread, which owns the painter as it does in the
 * game, into an opaque image of the board at one zoom, scaled as the board component scales it. For the performance
 * harness, which has no window: its thread only hands frames over and waits.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class FramePaintTimer {

    private final BoardZoom zoom;
    private final CountingPaintClock families;
    private final Java2DFrameRenderer painter;
    private final long[] lastNanos = new long[1];
    private BufferedImage canvas = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);

    private FramePaintTimer(BoardZoom zoom, CountingPaintClock families, PaintClock told) {
        this.zoom = zoom;
        this.families = families;
        this.painter = new Java2DFrameRenderer(told);
    }

    /** Times the whole paint only, painting as the game does. */
    public static FramePaintTimer whole(BoardZoom zoom) {
        return new FramePaintTimer(zoom, new CountingPaintClock(), PaintClock.none());
    }

    /** Times the paint family by family as well; reading the clock around every draw adds to the whole. */
    public static FramePaintTimer byFamily(BoardZoom zoom) {
        CountingPaintClock families = new CountingPaintClock();
        return new FramePaintTimer(zoom, families, families);
    }

    /** Paints {@code frame} and returns the nanoseconds the paint alone took. */
    public long paint(RenderFrame frame) {
        try {
            SwingUtilities.invokeAndWait(() -> {
                int width = this.zoom.toView(frame.maxX());
                int height = this.zoom.toView(frame.maxY());
                if (this.canvas.getWidth() != width || this.canvas.getHeight() != height) {
                    this.canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                }
                Graphics2D g2 = this.canvas.createGraphics();
                g2.scale(this.zoom.factor(), this.zoom.factor());
                this.families.reset();
                long start = System.nanoTime();
                EnemySprites.beginPaint();
                this.painter.paint(g2, frame);
                EnemySprites.endPaint();
                this.lastNanos[0] = System.nanoTime() - start;
                g2.dispose();
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while painting", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Painting a frame failed", e.getCause());
        }
        return this.lastNanos[0];
    }

    /** The nanoseconds the last {@link #paint} spent on {@code family}; none from a timer of the whole paint only. */
    public long lastNanos(PaintFamily family) {
        return this.families.nanos(family);
    }
}
