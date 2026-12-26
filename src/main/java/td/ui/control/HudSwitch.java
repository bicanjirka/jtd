package td.ui.control;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JToggleButton;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;

/**
 * A setting that is on or off, said by its sentence: a knob in a track before the words, at the right and on the accent
 * while it is on.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class HudSwitch extends JToggleButton {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int TRACK_WIDTH = 24;
    private static final int TRACK_HEIGHT = 12;
    private static final int KNOB_INSET = 2;
    private static final int GAP = 8;
    /** Smoothed text can be wider than it measures here. */
    private static final int SLACK = 6;

    private Color accent = Hud.FOREGROUND;

    public HudSwitch(String text) {
        super(text);
        HudControls.styleControl(this);
    }

    /** The colour of its track while it is on. */
    public void setAccent(Color accent) {
        this.accent = accent;
        this.repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = this.getFontMetrics(this.getFont());
        return new Dimension(TRACK_WIDTH + GAP + metrics.stringWidth(this.getText()) + SLACK, Math.max(TRACK_HEIGHT, metrics.getHeight()) + 2);
    }

    /** Does not call {@code super}: the look-and-feel must not paint this control. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(this.getBackground());
        g2.fillRect(0, 0, this.getWidth(), this.getHeight());
        boolean on = this.isSelected();
        boolean usable = this.isEnabled();
        int top = (this.getHeight() - TRACK_HEIGHT) / 2;
        g2.setColor(on ? Hud.mix(Hud.BACKGROUND, this.accent, usable ? 1f : 0.5f) : Hud.BORDER_DISABLED);
        g2.fill(new RoundRectangle2D.Float(0, top, TRACK_WIDTH, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT));
        if (usable && this.getModel().isRollover()) {
            g2.setColor(Hud.BORDER_HOVER);
            g2.draw(new RoundRectangle2D.Float(0.5f, top + 0.5f, TRACK_WIDTH - 1, TRACK_HEIGHT - 1, TRACK_HEIGHT - 1, TRACK_HEIGHT - 1));
        }
        float knob = TRACK_HEIGHT - 2 * KNOB_INSET;
        g2.setColor(on ? Hud.BACKGROUND : usable ? Hud.TEXT_DIM : Hud.TEXT_DISABLED);
        g2.fill(new Ellipse2D.Float(on ? TRACK_WIDTH - KNOB_INSET - knob : KNOB_INSET, top + KNOB_INSET, knob, knob));
        Font font = this.getFont();
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(usable ? Hud.FOREGROUND : Hud.TEXT_DISABLED);
        g2.drawString(this.getText(), TRACK_WIDTH + GAP, (this.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }
}
