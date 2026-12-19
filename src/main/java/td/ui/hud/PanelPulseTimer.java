package td.ui.hud;

import td.tower.Tower;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.SwingUtilities;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.Optional;

/**
 * Times what a render pulse has the event dispatch thread do for the side panels, and painting them whole: the console
 * as the game has it, with no window round it. For the performance harness, whose thread only hands frames over and waits.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelPulseTimer {

    /** The room a full-screen window leaves the console. */
    private static final int HEIGHT = 900;

    private final BufferedImage canvas = new BufferedImage(PanelGameConsole.WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    private Optional<PanelGameConsole> console = Optional.empty();
    private Taken last = new Taken(0, 0);

    /**
     * What one pulse took, in nanoseconds.
     *
     * @param refresh reading the selected tower's tree or the enemy anew, showing the sheet and laying it out
     * @param paint   the paint of the whole console, which the game paints only where something changed
     */
    public record Taken(long refresh, long paint) {
    }

    /** Shows {@code world}, with nothing selected, in the one console of every play. */
    public void begin(GameWorld world) {
        onEventThread(() -> {
            PanelGameConsole shown = this.console.orElseGet(PanelPulseTimer::laidOut);
            this.console = Optional.of(shown);
            shown.setGameWorld(world);
            shown.unselectTower();
        });
    }

    /** Selects {@code tower}, or nothing, as a click does. The click is no pulse, so neither it nor its first paint is timed. */
    public void select(Optional<Tower> tower, RenderFrame frame) {
        onEventThread(() -> {
            PanelGameConsole shown = this.console.orElseThrow();
            tower.ifPresentOrElse(shown::selectTower, shown::unselectTower);
            refresh(shown, frame);
            this.paint(shown);
        });
    }

    /** A pulse that shows {@code frame}. */
    public Taken pulse(RenderFrame frame) {
        onEventThread(() -> {
            PanelGameConsole shown = this.console.orElseThrow();
            long start = System.nanoTime();
            refresh(shown, frame);
            long refreshed = System.nanoTime();
            this.paint(shown);
            this.last = new Taken(refreshed - start, System.nanoTime() - refreshed);
        });
        return this.last;
    }

    private static PanelGameConsole laidOut() {
        PanelGameConsole console = new PanelGameConsole();
        // Without a window nothing lays a component out, or paints its children, until it has been told it is shown.
        console.addNotify();
        console.setSize(PanelGameConsole.WIDTH, HEIGHT);
        return console;
    }

    private static void refresh(PanelGameConsole console, RenderFrame frame) {
        console.refreshSelected();
        PanelTowerInfo info = console.getTowerInfo();
        frame.towerSheet().ifPresent(info::showTowerSheet);
        if (!info.hasSelectedTower()) {
            frame.enemyInspection().ifPresent(info::showSheet);
        }
        console.validate();
    }

    private void paint(PanelGameConsole console) {
        Graphics2D g2 = this.canvas.createGraphics();
        console.paint(g2);
        g2.dispose();
    }

    private static void onEventThread(Runnable work) {
        try {
            SwingUtilities.invokeAndWait(work);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while the panels were refreshed", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Refreshing the panels failed", e.getCause());
        }
    }
}
