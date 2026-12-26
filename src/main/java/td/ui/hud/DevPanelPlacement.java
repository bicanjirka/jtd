package td.ui.hud;

import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;

/**
 * Makes room in the game window for the open dev panel and gives it back when the panel closes, keeping the window
 * on screen.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevPanelPlacement {

    private final Window window;
    private final JComponent game;
    private final PanelDev panel;

    /** How much of the window's size is there for the open dev panel; nothing while it is closed. */
    private Dimension grown = new Dimension();

    /**
     * @param game the game card, whose preferred size the window never shrinks below
     */
    DevPanelPlacement(Window window, JComponent game, PanelDev panel) {
        this.window = window;
        this.game = game;
        this.panel = panel;
    }

    /** A window just given a size of its own holds none for the panel. */
    void forgetSize() {
        this.grown = new Dimension();
    }

    /**
     * Grows the window to fit the open dev panel, wider too when the board is narrower than the panel, and keeps it
     * on screen; closing the panel takes the same off it again.
     * <p>
     * At least the game card's preferred size: below it, {@link GridBagLayout} falls back to minimum sizes and the
     * board collapses.
     */
    void fit() {
        Dimension now = this.window.getSize();
        Dimension without = new Dimension(now.width - this.grown.width, now.height - this.grown.height);
        Dimension with = without;
        if (this.panel.isVisible()) {
            Dimension preferred = this.game.getPreferredSize();
            Insets frame = this.window.getInsets();
            with = new Dimension(Math.max(without.width, preferred.width + frame.left + frame.right),
                    Math.max(without.height + this.panel.getPreferredSize().height,
                            preferred.height + frame.top + frame.bottom));
        }
        this.window.setSize(with);
        this.grown = new Dimension(with.width - without.width, with.height - without.height);
        this.keepOnScreen();
        this.window.validate();
    }

    private void keepOnScreen() {
        GraphicsConfiguration screen = this.window.getGraphicsConfiguration();
        Rectangle bounds = screen.getBounds();
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        int bottom = bounds.y + bounds.height - taskbar.bottom;
        int y = Math.max(bounds.y + taskbar.top, Math.min(this.window.getY(), bottom - this.window.getHeight()));
        this.window.setLocation(this.window.getX(), y);
    }
}
