package td.ui.control;

import td.ui.paint.Hud;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;

/**
 * How the buttons are painted, what the other kinds of control share with them, and the borders panels
 * and controls wear.
 * <p>
 * <strong>No control is painted by the platform's look-and-feel, on purpose.</strong> Those differ
 * between operating systems, and their disabled text has come out invisible on these dark panels.
 * {@link #paintControl} draws the buttons whole; their look-and-feel's listeners stay, so pressed,
 * rollover and selected states still work. A control of another kind brings its own painting and takes
 * what it shares with the buttons from here.
 */
public final class HudControls {

    private HudControls() {
    }
    /** Padding inside a control, since {@link #paintControl} draws the border. */
    static final Border CONTROL_PADDING = new EmptyBorder(3, 8, 3, 8);
    private static final float DIM_BORDER = 0.65f;
    private static final float HOVER_LIGHTEN = 0.35f;
    /** Inset and minimum gap of a row-style face's two parts. */
    private static final int ROW_PADDING = 6;
    private static final int ICON_GAP = 4;
    private static final int ROW_GAP = 8;
    /** How long the line is that marks a held choice. */
    private static final int HELD_LINE = 30;
    private static final String ELLIPSIS = "…";

    /**
     * The one-pixel outline every panel and control shares. Not an etched border, whose shading
     * varies by platform.
     */
    public static Border outlineBorder() {
        return BorderFactory.createLineBorder(Hud.BORDER_IDLE);
    }

    /** A faint line across the top, splitting one part of a panel from the part above it. */
    public static Border ruleAboveBorder(int gap) {
        return BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Hud.BORDER_DISABLED),
                new EmptyBorder(gap, 0, 0, 0));
    }

    /** The titled border every HUD panel wears. */
    public static Border panelBorder(String title) {
        return BorderFactory.createTitledBorder(outlineBorder(), title, TitledBorder.DEFAULT_JUSTIFICATION,
                TitledBorder.DEFAULT_POSITION, Hud.CAPTION_FONT, Hud.FOREGROUND);
    }

    /** Shared control setup: colours, Hud.font, padding, and no look-and-feel chrome. */
    static void styleControl(AbstractButton button) {
        button.setBackground(Hud.BACKGROUND);
        button.setForeground(Hud.FOREGROUND);
        button.setFont(Hud.LABEL_FONT);
        button.setBorder(CONTROL_PADDING);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        // The look decides rollover by default, and some leave it off on toggles, which would paint no hover.
        button.setRolloverEnabled(true);
        button.setOpaque(true);
    }

    /**
     * Draws a control: a flat fill reacting to the mouse, its border, its icon or else its text, centred, and its
     * key chip in the top-left corner. A button has a neutral border; a tile is drawn as an upgrade node is, its accent
     * for a border and its tag, or the bar of its countdown, hanging from its bottom edge, one with none just as tall.
     * Hover brightens the border; selected, on a button and a tile alike, thickens it in the accent (a button's selected colour) and tints the fill
     * toward it. A button with an icon and a row-style text (one with a tab) paints the icon first and the row beside it. Text keeps clear of a chip when
     * there is room beside it.
     */
    static void paintControl(Graphics g, AbstractButton button, ControlFace face) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = button.getWidth();
        int height = button.getHeight();
        ButtonModel model = button.getModel();
        boolean enabled = button.isEnabled();

        g2.setColor(button.getBackground());
        g2.fillRect(0, 0, width, height);
        float stroke = enabled && (model.isSelected() || isAwaited(face)) ? Hud.STROKE_STRONG : Hud.STROKE;
        int body = face.isTile() ? height - BuyTileLook.tagOverhang() : height;
        g2.setColor(fillFor(face, model, enabled));
        g2.fill(outline(width, body, 0f));
        g2.setColor(borderFor(face, model, enabled));
        g2.setStroke(new BasicStroke(stroke));
        g2.draw(outline(width, body, stroke / 2));
        if (enabled && face.emphasis() == ControlFace.Emphasis.HELD) {
            g2.setColor(face.selectedColor().orElse(Hud.FOREGROUND));
            g2.fillRect((width - HELD_LINE) / 2, height - 4, HELD_LINE, 2);
        }

        Icon icon = iconFor(button, enabled);
        String text = button.getText();
        Color ink = inkFor(face, model, enabled, button.getForeground());
        if (icon != null && text != null && text.indexOf('	') >= 0) {
            icon.paintIcon(button, g2, ROW_PADDING, (height - icon.getIconHeight()) / 2);
            int taken = ROW_PADDING + icon.getIconWidth() + ICON_GAP;
            Graphics2D row = (Graphics2D) g2.create();
            row.translate(taken, 0);
            paintCentredText(row, button, width - taken, height, ink);
            row.dispose();
        } else if (icon != null) {
            icon.paintIcon(button, g2, (width - icon.getIconWidth()) / 2, (body - icon.getIconHeight()) / 2);
        } else {
            int clear = face.hasChip() ? Hud.chipRoom(button, face.chip()) : 0;
            int textWidth = text == null ? 0 : button.getFontMetrics(button.getFont()).stringWidth(text);
            if (clear > 0 && textWidth <= width - 2 * clear) {
                paintCentredText(g2, button, width, height, ink);
            } else if (clear > 0 && textWidth <= width - clear - Hud.CHIP_GAP) {
                Graphics2D beside = (Graphics2D) g2.create();
                beside.translate(clear, 0);
                paintCentredText(beside, button, width - clear - Hud.CHIP_GAP, height, ink);
                beside.dispose();
            } else {
                paintCentredText(g2, button, width, height, ink);
            }
        }
        if (face.hasChip()) {
            Hud.paintChip(g2, face.chip(), Hud.CHIP_INSET, Hud.CHIP_INSET, chipBorderFor(enabled), chipInkFor(face, enabled));
        }
        face.tag().ifPresent(tag -> paintTag(g2, face, enabled, width / 2f, body, tag));
        face.countdown().ifPresent(left -> BuyTileLook.paintCountdown(g2, width, body, left,
                face.accent().orElse(Hud.FOREGROUND)));
        g2.dispose();
    }

    private static void paintTag(Graphics2D g2, ControlFace face, boolean enabled, float x, int edge, TileTag shown) {
        Graphics2D tag = (Graphics2D) g2.create();
        tag.translate(x, edge);
        BuyTileLook.Tone dim = shown.money() ? BuyTileLook.Tone.SHORT_OF_CASH : BuyTileLook.Tone.UNAVAILABLE;
        BuyTileLook.Tone tone = !enabled ? BuyTileLook.Tone.UNAVAILABLE
                : face.dimmed() ? dim : BuyTileLook.Tone.BUYABLE;
        BuyTileLook.paintTag(tag, 0f, 0f, shown.text(), tone, face.accent().orElse(Hud.FOREGROUND));
        tag.dispose();
    }

    /**
     * Control padding with room on the left for a chip of {@code label}, for a control whose chip comes and goes
     * often enough that it should never cover the text.
     */
    public static Border paddingForChip(Component control, String label) {
        Insets padding = CONTROL_PADDING.getBorderInsets(control);
        return new EmptyBorder(padding.top, padding.left + Hud.chipRoom(control, label), padding.bottom, padding.right);
    }

    /** A control's outline grown inward by {@code inset}, with the one corner of {@link Hud#ARC}. */
    static Shape outline(int width, int height, float inset) {
        float arc = Math.max(0f, Hud.ARC - 2 * inset);
        return new RoundRectangle2D.Float(inset, inset, width - 2 * inset, height - 2 * inset, arc, arc);
    }

    /** The rounded one-pixel outline of a control that is not a button, such as a text field. */
    static Border controlBorder(int padTopBottom, int padSides) {
        return BorderFactory.createCompoundBorder(new RoundedLineBorder(), new EmptyBorder(padTopBottom, padSides,
                padTopBottom, padSides));
    }

    /** {@link Hud#STROKE} with the control corner, inside a one-pixel inset; fainter round a control that takes no input. */
    private static final class RoundedLineBorder extends AbstractBorder {

        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public void paintBorder(Component component, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(component.isEnabled() ? Hud.BORDER_IDLE : Hud.BORDER_DISABLED);
                g2.setStroke(new BasicStroke(Hud.STROKE));
                g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, Hud.ARC, Hud.ARC));
            } finally {
                g2.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }
    }

    private static boolean isAwaited(ControlFace face) {
        return face.emphasis() == ControlFace.Emphasis.AWAITED;
    }

    static Color borderFor(ControlFace face, ButtonModel model, boolean enabled) {
        boolean hot = model.isRollover() || model.isPressed();
        return face.accent().map(accent -> accentBorderFor(face, accent, model, enabled, hot)).orElseGet(() -> {
            if (!enabled) {
                return Hud.BORDER_DISABLED;
            }
            if (model.isSelected()) {
                return face.selectedColor().orElse(Hud.FOREGROUND);
            }
            if (isAwaited(face)) {
                return Hud.FOREGROUND;
            }
            return hot ? Hud.BORDER_HOVER : Hud.BORDER_IDLE;
        });
    }

    private static Color accentBorderFor(ControlFace face, Color accent, ButtonModel model, boolean enabled, boolean hot) {
        if (enabled && model.isSelected()) {
            return accent;
        }
        return enabled && !face.dimmed() ? fullAccent(accent, hot) : Hud.withAlpha(accent, dimShare(enabled, hot));
    }

    /**
     * The accent of a control that shows a value in it, in the states of a tile's border but solid: what a border
     * loses to transparency is mixed into {@code ground} here.
     */
    static Color accentFor(Color accent, Color ground, boolean enabled, boolean dimmed, boolean hot) {
        return enabled && !dimmed ? fullAccent(accent, hot) : Hud.mix(ground, accent, dimShare(enabled, hot));
    }

    private static Color fullAccent(Color accent, boolean hot) {
        return hot ? Hud.mix(accent, Color.WHITE, HOVER_LIGHTEN) : accent;
    }

    /** How much of its accent a disabled or a dimmed control keeps. */
    private static float dimShare(boolean enabled, boolean hot) {
        if (!enabled) {
            return DIM_BORDER / 2;
        }
        // Hover lightens a dimmed accent the way it lightens a full one: part of the way toward opaque.
        return hot ? DIM_BORDER + (1f - DIM_BORDER) * HOVER_LIGHTEN : DIM_BORDER;
    }

    private static Color chipBorderFor(boolean enabled) {
        return enabled ? Hud.CHIP_BORDER : Hud.BORDER_DISABLED;
    }

    /** A chip's ink: plain, red while a tile's price can't be paid, grey while disabled or dimmed for another reason. */
    private static Color chipInkFor(ControlFace face, boolean enabled) {
        if (!enabled) {
            return Hud.TEXT_DISABLED;
        }
        if (!face.dimmed()) {
            return Hud.FOREGROUND;
        }
        return face.tag().filter(TileTag::money).isPresent() ? Hud.SHORT : Hud.TEXT_DISABLED;
    }

    /** Changes the title of a {@link #panelBorder}. */
    public static void setPanelTitle(JComponent panel, String title) {
        ((TitledBorder) panel.getBorder()).setTitle(title);
        panel.repaint();
    }

    /** Recolours the title of a {@link #panelBorder}: panels are built once, and each level has its own voice. */
    public static void setPanelTitleColor(JComponent panel, Color color) {
        ((TitledBorder) panel.getBorder()).setTitleColor(color);
        panel.repaint();
    }

    static Color fillFor(ControlFace face, ButtonModel model, boolean enabled) {
        if (!enabled) {
            return Hud.BACKGROUND;
        }
        if (model.isPressed() && model.isArmed()) {
            return Hud.FILL_PRESSED;
        }
        if (model.isSelected()) {
            return Hud.mix(Hud.BACKGROUND, face.accent().or(face::selectedColor).orElse(Hud.FOREGROUND), Hud.SELECTED_TINT);
        }
        return model.isRollover() ? Hud.FILL_HOVER : Hud.BACKGROUND;
    }

    /** The text colour on {@link #fillFor}: {@code plain}, or the disabled grey. */
    static Color inkFor(ControlFace face, ButtonModel model, boolean enabled, Color plain) {
        return enabled ? plain : Hud.TEXT_DISABLED;
    }

    private static Icon iconFor(AbstractButton button, boolean enabled) {
        if (enabled) {
            return button.getIcon();
        }
        return button.getDisabledIcon() != null ? button.getDisabledIcon() : button.getIcon();
    }

    /**
     * Centred text, or with a tab, a row like the info pane's: the part before it on the left, and the
     * part after it on the right.
     */
    private static void paintCentredText(Graphics2D g2, AbstractButton button, int width, int height, Color ink) {
        String text = button.getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        g2.setFont(button.getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(ink);
        int tab = text.indexOf('	');
        if (tab < 0) {
            g2.drawString(text, (width - metrics.stringWidth(text)) / 2, baseline);
            return;
        }
        RowFace face = rowFace(text.substring(0, tab), text.substring(tab + 1), width, metrics);
        g2.drawString(face.right(), width - ROW_PADDING - metrics.stringWidth(face.right()), baseline);
        g2.drawString(face.left(), ROW_PADDING, baseline);
    }

    /** The two parts of a row-style face as they are drawn. */
    record RowFace(String left, String right) {
    }

    /**
     * Fits a row-style face into {@code width}. The left part, a name, stays whole; the right part
     * gives way first, keeping its end, where a progress count sits. Only when the left part does not
     * fit alone is it shortened, and then the right part is dropped.
     */
    static RowFace rowFace(String left, String right, int width, FontMetrics metrics) {
        int room = width - 2 * ROW_PADDING;
        int rightRoom = room - metrics.stringWidth(left) - ROW_GAP;
        if (rightRoom >= metrics.stringWidth(right)) {
            return new RowFace(left, right);
        }
        if (rightRoom > metrics.stringWidth(ELLIPSIS)) {
            return new RowFace(left, fittedKeepingEnd(right, rightRoom, metrics));
        }
        return new RowFace(fitted(left, room, metrics), "");
    }

    private static String fittedKeepingEnd(String text, int available, FontMetrics metrics) {
        String shortened = text;
        while (!shortened.isEmpty() && metrics.stringWidth(ELLIPSIS + shortened) > available) {
            shortened = shortened.substring(1);
        }
        return ELLIPSIS + shortened.stripLeading();
    }

    /** {@code text}, or as much of its beginning as {@code available} pixels hold, an ellipsis after it. */
    public static String fitted(String text, int available, FontMetrics metrics) {
        if (metrics.stringWidth(text) <= available) {
            return text;
        }
        String shortened = text;
        while (!shortened.isEmpty() && metrics.stringWidth(shortened + "…") > available) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened.stripTrailing() + "…";
    }
}
