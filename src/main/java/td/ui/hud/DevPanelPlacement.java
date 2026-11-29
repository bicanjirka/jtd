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
import java.util.Optional;

/**
 * Makes room in the game window for the open dev panel and gives it back when the panel closes, keeping the window
 * on screen.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class DevPanelPlacement {

    private final Window window;
    private final JComponent game;
    private final PanelDev panel;

    /** The window's size before the dev panel opened; empty while it is closed. */
    private Optional<Dimension> sizeWithoutDevPanel = Optional.empty();

    /**
     * @param game the game card, whose preferred size the window never shrinks below
     */
    public DevPanelPlacement(Window window, JComponent game, PanelDev panel) {
        this.window = window;
        this.game = game;
        this.panel = panel;
    }

    /** Forgets the size the window had before the panel opened, for a window just given a size of its own. */
    public void forgetSize() {
        this.sizeWithoutDevPanel = Optional.empty();
    }

    /**
     * Grows the window to fit the open dev panel, wider too when the board is narrower than the panel, and keeps it
     * on screen; closing the panel restores the size it had.
     * <p>
     * At least the game card's preferred size: below it, {@link GridBagLayout} falls back to minimum sizes and the
     * board collapses.
     */
    public void fit() {
        if (this.panel.isVisible()) {
            Dimension without = this.sizeWithoutDevPanel.orElseGet(this.window::getSize);
            this.sizeWithoutDevPanel = Optional.of(without);
            Dimension preferred = this.game.getPreferredSize();
            Insets frame = this.window.getInsets();
            this.window.setSize(Math.max(without.width, preferred.width + frame.left + frame.right),
                    Math.max(without.height + this.panel.getPreferredSize().height,
                            preferred.height + frame.top + frame.bottom));
        } else {
            this.sizeWithoutDevPanel.ifPresent(this.window::setSize);
            this.sizeWithoutDevPanel = Optional.empty();
        }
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
