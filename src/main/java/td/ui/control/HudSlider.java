package td.ui.control;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JSlider;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;
import java.util.function.IntConsumer;

/**
 * A HUD slider: a value picked along a track by the pointer, or by the keys once Tab has reached it. Its listeners hear
 * only what the player does, never a value set by code. Enter and Esc are left to whoever holds it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class HudSlider extends JSlider {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int KNOB = 12;
    private static final int GROOVE = 4;
    /** A pixel for each step of a percentage. */
    private static final int PREFERRED_LENGTH = 100;
    private static final int KEY_STEP = 5;

    private Color accent = Hud.FOREGROUND;
    private boolean dimmed = false;
    private boolean hovered = false;
    private IntConsumer onMove = _ -> {
    };
    private IntConsumer onSettle = _ -> {
    };

    public HudSlider(int least, int most) {
        super(least, most);
        this.setBackground(Hud.BACKGROUND);
        this.setFont(Hud.LABEL_FONT);
        this.setBorder(HudControls.CONTROL_PADDING);
        this.setOpaque(true);
        this.addChangeListener(_ -> this.repaint());
        this.addFocusListener(new FocusBorder());
        PointerDrag drag = new PointerDrag();
        this.addMouseListener(drag);
        this.addMouseMotionListener(drag);
        this.bind(KeyEvent.VK_LEFT, () -> this.step(this.getValue() - KEY_STEP));
        this.bind(KeyEvent.VK_RIGHT, () -> this.step(this.getValue() + KEY_STEP));
        this.bind(KeyEvent.VK_HOME, () -> this.step(this.getMinimum()));
        this.bind(KeyEvent.VK_END, () -> this.step(this.getMaximum()));
    }

    /** Takes no look-and-feel: its delegate would bring its own mouse and keys, and take the focus on a click. */
    @Override
    public void updateUI() {
    }

    /** The colour of the knob and of the track up to it. */
    public void setAccent(Color accent) {
        this.accent = accent;
        this.repaint();
    }

    /** Dimmed, it is fainter but can still be set, and answers the pointer: for a value that has no effect at the moment. */
    public void setDimmed(boolean dimmed) {
        this.dimmed = dimmed;
        this.repaint();
    }

    /** Called with each new value, those on the way of a drag included. */
    public void onMove(IntConsumer listener) {
        this.onMove = listener;
    }

    /** Called once a drag or a click ends, and by each key press that moves the value: for what is not worth doing on the way. */
    public void onSettle(IntConsumer listener) {
        this.onSettle = listener;
    }

    /** Taken out of its window, it hears neither the release of a drag nor the pointer leaving. */
    @Override
    public void removeNotify() {
        this.hovered = false;
        this.endDrag();
        super.removeNotify();
    }

    private void endDrag() {
        if (this.getValueIsAdjusting()) {
            this.setValueIsAdjusting(false);
            this.onSettle.accept(this.getValue());
        }
    }

    private void step(int value) {
        if (this.moveTo(value)) {
            this.onSettle.accept(this.getValue());
        }
    }

    /** Whether the value changed. */
    private boolean moveTo(int value) {
        int before = this.getValue();
        this.setValue(value);
        if (this.getValue() == before) {
            return false;
        }
        this.onMove.accept(this.getValue());
        return true;
    }

    private void bind(int keyCode, Runnable action) {
        KeyBinder.bind(this, WHEN_FOCUSED, keyCode, action);
    }

    private SliderTrack track() {
        Insets padding = this.getInsets();
        int from = padding.left + KNOB / 2;
        return new SliderTrack(from, this.getWidth() - from - padding.right - KNOB / 2, this.getMinimum(), this.getMaximum());
    }

    /** As tall as a button of one line. */
    @Override
    public Dimension getPreferredSize() {
        if (this.isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Insets padding = this.getInsets();
        return new Dimension(padding.left + KNOB + PREFERRED_LENGTH + padding.right,
                padding.top + this.getFontMetrics(this.getFont()).getHeight() + padding.bottom);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.isMinimumSizeSet() ? super.getMinimumSize() : this.getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(this.getBackground());
        g2.fillRect(0, 0, this.getWidth(), this.getHeight());
        SliderTrack track = this.track();
        int knob = track.pixelOf(this.getValue());
        float middle = this.getHeight() / 2f;

        g2.setColor(this.isEnabled() ? Hud.BORDER_IDLE : Hud.BORDER_DISABLED);
        g2.fill(groove(track.from(), track.from() + track.length(), middle));
        Ellipse2D disc = new Ellipse2D.Float(knob - KNOB / 2f, middle - KNOB / 2f, KNOB, KNOB);
        Color lit = HudControls.accentFor(this.accent, this.getBackground(), this.isEnabled(), this.dimmed,
                this.hovered || this.getValueIsAdjusting());
        g2.setColor(lit);
        g2.fill(groove(track.from(), knob, middle));
        g2.fill(disc);
        if (this.isFocusOwner()) {
            g2.setColor(this.accent);
            g2.setStroke(new BasicStroke(Hud.STROKE_STRONG));
            g2.draw(HudControls.outline(this.getWidth(), this.getHeight(), Hud.STROKE_STRONG / 2));
        }
        g2.dispose();
    }

    private static RoundRectangle2D groove(int from, int to, float middle) {
        return new RoundRectangle2D.Float(from - GROOVE / 2f, middle - GROOVE / 2f, to - from + GROOVE, GROOVE, GROOVE, GROOVE);
    }

    private final class FocusBorder implements FocusListener {

        @Override
        public void focusGained(FocusEvent evt) {
            HudSlider.this.repaint();
        }

        @Override
        public void focusLost(FocusEvent evt) {
            HudSlider.this.repaint();
        }
    }

    /** The value under the pointer from the press on, wherever the drag goes. */
    private final class PointerDrag extends MouseAdapter {

        @Override
        public void mousePressed(MouseEvent evt) {
            if (HudSlider.this.isEnabled() && evt.getButton() == MouseEvent.BUTTON1) {
                HudSlider.this.setValueIsAdjusting(true);
                this.follow(evt);
            }
        }

        @Override
        public void mouseDragged(MouseEvent evt) {
            if (HudSlider.this.isEnabled() && HudSlider.this.getValueIsAdjusting()) {
                this.follow(evt);
            }
        }

        /** Settles a drag even on a slider disabled during it, whose last value was already told. */
        @Override
        public void mouseReleased(MouseEvent evt) {
            if (evt.getButton() == MouseEvent.BUTTON1) {
                HudSlider.this.endDrag();
            }
        }

        @Override
        public void mouseEntered(MouseEvent evt) {
            this.hover(true);
        }

        @Override
        public void mouseExited(MouseEvent evt) {
            this.hover(false);
        }

        private void follow(MouseEvent evt) {
            HudSlider.this.moveTo(HudSlider.this.track().valueAt(evt.getX()));
        }

        private void hover(boolean over) {
            HudSlider.this.hovered = over;
            HudSlider.this.repaint();
        }
    }
}
