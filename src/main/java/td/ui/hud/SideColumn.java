package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.HudControls;
import td.ui.control.HudToggleButton;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JFrame;
import javax.swing.JPanel;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.io.Serial;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The developer's column left of the board: a narrow bar of icons, and beside it the one of its panels that is open, if one is.
 * The window makes room for it at its left, so the board and all else stay where they were.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SideColumn extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int BAR_WIDTH = 30;
    static final int PANEL_WIDTH = 392;
    private static final String DEV = "dev";
    private static final String WAVES = "waves";
    private static final int BUTTON = 26;
    private static final int ICON = 16;

    private final transient JFrame window;
    private final HudToggleButton devButton = tab(SideColumn::paintGear);
    private final HudToggleButton wavesButton = tab(SideColumn::paintWaves);
    private final PanelDev dev = new PanelDev();
    private final PanelWaves waves = new PanelWaves();
    private final CardLayout cards = new CardLayout();
    /** Shows while a panel is open, that one. */
    private final JPanel open = new JPanel(this.cards);
    private transient ColumnPlacement placement = ColumnPlacement.without(new Rectangle());

    SideColumn(JFrame window) {
        super(new BorderLayout());
        this.window = window;
        this.setBackground(Hud.BACKGROUND);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        bar.setBackground(Hud.BACKGROUND);
        bar.setPreferredSize(new Dimension(BAR_WIDTH, 0));
        bar.add(this.devButton);
        bar.add(this.wavesButton);
        this.add(bar, BorderLayout.WEST);
        this.open.add(this.dev, DEV);
        this.open.add(this.waves, WAVES);
        this.open.setVisible(false);
        this.add(this.open, BorderLayout.CENTER);
        this.setVisible(false);
    }

    private static HudToggleButton tab(Consumer<Graphics2D> icon) {
        HudToggleButton button = new HudToggleButton();
        button.setIcon(new PaintedIcon(ICON, ICON, g2 -> {
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setColor(Hud.FOREGROUND);
            icon.accept(g2);
        }));
        button.setPreferredSize(new Dimension(BUTTON, BUTTON));
        return button;
    }

    private static void paintGear(Graphics2D g2) {
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        for (int tooth = 0; tooth < 8; tooth++) {
            double angle = Math.PI * tooth / 4;
            g2.draw(new Line2D.Double(4.5 * Math.cos(angle), 4.5 * Math.sin(angle), 7 * Math.cos(angle), 7 * Math.sin(angle)));
        }
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(new Ellipse2D.Float(-4, -4, 8, 8));
    }

    private static void paintWaves(Graphics2D g2) {
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (float y = -4.5f; y <= 4.5f; y += 4.5f) {
            Path2D.Float wave = new Path2D.Float();
            wave.moveTo(-6.5f, y);
            wave.quadTo(-3.5f, y - 3.5f, 0, y);
            wave.quadTo(3.5f, y + 3.5f, 6.5f, y);
            g2.draw(wave);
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
        this.devButton.addActionListener(_ -> toggleDevPanel.run());
        this.wavesButton.addActionListener(_ -> toggleWavePanel.run());
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchButton(this.devButton, () -> Optional.of(NamedTooltip.of("Dev panel", "Ctrl+Shift+D opens and closes it.")));
        tooltips.watchButton(this.wavesButton, () -> Optional.of(NamedTooltip.of("Wave panel", "Ctrl+Shift+W opens and closes it.")));
        this.dev.setTooltips(tooltips);
        this.waves.setTooltips(tooltips);
    }

    void setVoice(Color voice) {
        this.devButton.setFace(ControlFace.button().withSelectedColor(voice));
        this.wavesButton.setFace(ControlFace.button().withSelectedColor(voice));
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
        this.devButton.setSelected(this.isDevOpen());
        this.wavesButton.setSelected(this.areWavesOpen());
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
        return this.isVisible() && this.open.isVisible() && panel.isVisible();
    }

    /** A window just given a size of its own holds none for the column. */
    void forgetPlace() {
        this.placement = ColumnPlacement.without(this.window.getBounds());
    }

    /** Has the window make room for the column as it is now. One that fills the screen does not grow. */
    void fit() {
        if ((this.window.getExtendedState() & Frame.MAXIMIZED_HORIZ) == 0) {
            Rectangle screen = this.window.getGraphicsConfiguration().getBounds();
            Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(this.window.getGraphicsConfiguration());
            Rectangle room = new Rectangle(screen.x + taskbar.left, screen.y, screen.width - taskbar.left - taskbar.right, screen.height);
            int width = this.isVisible() ? this.getPreferredSize().width : 0;
            this.placement = this.placement.at(this.window.getBounds()).fit(width, room);
            this.window.setBounds(this.placement.window());
        }
        this.window.validate();
    }

    /** Never as tall as it would like: the window's height is the board's and the console's to say. */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(BAR_WIDTH + (this.open.isVisible() ? PANEL_WIDTH : 0), 0);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }
}
