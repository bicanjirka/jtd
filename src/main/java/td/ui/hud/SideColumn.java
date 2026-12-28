package td.ui.hud;

import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JFrame;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.io.Serial;

/**
 * The column left of the board: the bar of icons, and beside it the one of the developer's panels that is open, if one is.
 * The window makes room for that panel at its left, so the board and all else stay where they were.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SideColumn extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int PANEL_WIDTH = 392;
    private static final String DEV = "dev";
    private static final String WAVES = "waves";

    private final transient JFrame window;
    private final SideBar bar = new SideBar();
    private final PanelDev dev = new PanelDev();
    private final PanelWaves waves = new PanelWaves();
    private final CardLayout cards = new CardLayout();
    /** Shows while a panel is open, that one. */
    private final JPanel open = new JPanel(this.cards);
    private transient ColumnPlacement placement = ColumnPlacement.without(new Rectangle());
    private Dimension least = new Dimension();

    SideColumn(JFrame window) {
        super(new BorderLayout());
        this.window = window;
        this.setBackground(Hud.BACKGROUND);
        this.add(this.bar, BorderLayout.WEST);
        this.open.add(this.dev, DEV);
        this.open.add(this.waves, WAVES);
        this.open.setVisible(false);
        this.add(this.open, BorderLayout.CENTER);
    }

    /** The bar of icons. */
    SideBar bar() {
        return this.bar;
    }

    /** Whether the developer's panels are to be there; off closes the one that is open. */
    public void setDev(boolean on) {
        this.bar.showDev(on);
        if (!on) {
            this.open.setVisible(false);
            this.bar.showOpen(false, false);
            this.fit();
        }
    }

    public PanelDev dev() {
        return this.dev;
    }

    public PanelWaves waves() {
        return this.waves;
    }

    /** Whether a field of the column, or a list one of them opened, has the keyboard focus, so the board must not take it. */
    public boolean holdsFocus() {
        return PanelWaves.holdsFocus(this) || this.dev.holdsFocus();
    }

    /** What the icons do; each is to answer by {@link #toggleDev} or {@link #toggleWaves}. */
    public void onIcons(Runnable toggleDevPanel, Runnable toggleWavePanel) {
        this.bar.onIcons(toggleDevPanel, toggleWavePanel);
    }

    void setTooltips(TooltipLayer tooltips) {
        this.dev.setTooltips(tooltips);
        this.waves.setTooltips(tooltips);
    }

    void setActs(RoundActs acts) {
        this.waves.setActs(acts);
    }

    void setVoice(Color voice) {
        this.bar.setVoice(voice);
        HudControls.setPanelTitleColor(this.dev, voice);
        this.waves.setVoice(voice);
    }

    /** Opens the dev panel, in the wave panel's place if that is open, or closes it if it is open itself. */
    public void toggleDev() {
        this.toggle(this.isDevOpen(), DEV);
    }

    /** Opens the wave panel, in the dev panel's place if that is open, or closes it if it is open itself. */
    public void toggleWaves() {
        this.toggle(this.areWavesOpen(), WAVES);
    }

    private void toggle(boolean isOpen, String panel) {
        this.cards.show(this.open, panel);
        this.open.setVisible(!isOpen);
        this.bar.showOpen(this.isDevOpen(), this.areWavesOpen());
        this.fit();
    }

    /** Whether the dev panel is open. */
    public boolean isDevOpen() {
        return this.isOpen(this.dev);
    }

    /** Whether the wave panel is open. */
    public boolean areWavesOpen() {
        return this.isOpen(this.waves);
    }

    private boolean isOpen(JPanel panel) {
        return this.open.isVisible() && panel.isVisible();
    }

    /**
     * A window just given a size of its own holds none for a panel of the column; the bar is within that size.
     *
     * @param least the least size the window may have with no panel open
     */
    void forgetPlace(Dimension least) {
        this.placement = ColumnPlacement.without(this.window.getBounds());
        this.least = least;
    }

    private int panelWidth() {
        return this.open.isVisible() ? PANEL_WIDTH : 0;
    }

    /** Has the window make room for the column as it is now, and keep it. One that fills the screen does not grow. */
    void fit() {
        Rectangle screen = this.window.getGraphicsConfiguration().getBounds();
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(this.window.getGraphicsConfiguration());
        Rectangle room = new Rectangle(screen.x + taskbar.left, screen.y, screen.width - taskbar.left - taskbar.right, screen.height);
        boolean fillsScreen = (this.window.getExtendedState() & Frame.MAXIMIZED_HORIZ) != 0;
        if (!fillsScreen) {
            this.placement = this.placement.at(this.window.getBounds()).fit(this.panelWidth(), room);
        }
        this.window.setMinimumSize(new Dimension(Math.min(this.least.width + this.panelWidth(), room.width), this.least.height));
        if (!fillsScreen) {
            this.window.setBounds(this.placement.window());
        }
        this.window.validate();
    }

    /** Never as tall as it would like: the window's height is the board's and the console's to say. */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(SideBar.WIDTH + this.panelWidth(), 0);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }
}
