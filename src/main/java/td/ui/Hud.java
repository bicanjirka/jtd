package td.ui;

import td.path.PathColor;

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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;

/**
 * The HUD's look: palette, fonts, panel border, and how every control paints itself.
 * <p>
 * <strong>Controls paint themselves on purpose.</strong> Platform look-and-feels differ between
 * operating systems, and their disabled text has come out invisible on these dark panels.
 * {@link #paintControl} draws everything itself; the look-and-feel's listeners stay, so pressed,
 * rollover and selected states still work. New controls are {@link HudButton} or
 * {@link HudToggleButton}.
 */
public final class Hud {

    public static final Color BACKGROUND = new Color(13, 14, 16);
    public static final Color FOREGROUND = new Color(234, 234, 239);
    /** Chips, tags, and what is written across a bar. */
    static final int MICRO = 9;
    /** Panel titles and fine print beside a value. */
    static final int CAPTION = 11;
    /** Everything read: sheets, tooltips, controls, rows, fields, the Upgrades panel's words and prices. */
    static final int BODY = 12;
    /** A number or glyph that is the point of its control. */
    static final int TITLE = 15;
    static final int HEADING = 19;
    static final int DISPLAY = 30;
    /** A panel's title, and what shares its title line. */
    static final Font CAPTION_FONT = font(Font.PLAIN, CAPTION);
    static final Font BODY_FONT = font(Font.PLAIN, BODY);
    /** A control's or label's text: the body size, so nothing read is smaller than the sheets. */
    static final Font LABEL_FONT = BODY_FONT;
    static final Font GLYPH_FONT = font(Font.PLAIN, TITLE);
    static final Color BORDER_IDLE = new Color(103, 103, 105);
    static final Color BORDER_DISABLED = new Color(62, 62, 63);
    static final Color BORDER_HOVER = new Color(158, 158, 161);
    static final Color TEXT_DISABLED = new Color(113, 113, 115);
    /** Secondary text: captions, hints, what is not the value itself. */
    static final Color TEXT_DIM = new Color(169, 169, 172);
    /** Sentences. */
    static final Color TEXT_PROSE = new Color(172, 172, 175);
    /** Fine print beside a value. */
    static final Color TEXT_GLOSS = new Color(141, 141, 144);
    /** What floats above a panel: tooltips and popups. */
    static final Color RAISED = new Color(23, 23, 23);
    static final Color FILL_HOVER = new Color(41, 41, 42);
    static final Color FILL_PRESSED = new Color(66, 66, 67);
    static final Color CHIP_BORDER = new Color(141, 141, 144);
    /** A price the player can't pay now. */
    static final Color SHORT = new Color(255, 107, 107);
    static final Font CHIP_FONT = font(Font.BOLD, MICRO);
    /** Every idle border: a control's, a tile's, a node's, an icon's, a chip's, a tag's, a panel's. */
    static final float STROKE = 1f;
    /** A border that is selected, owned or active: one step heavier than {@link #STROKE}. */
    static final float STROKE_STRONG = 2f;
    /** The corner of a control, tile, node or icon, as an arc's width. */
    static final float ARC = 8f;
    /** The corner of a chip or tag, as an arc's width. */
    static final float ARC_SMALL = 5f;
    /** How far a selected or owned thing's fill leans from the ground toward its accent. */
    static final float SELECTED_TINT = 0.25f;
    static final Font PRICE_FONT = font(Font.BOLD, MICRO);
    /** Padding inside a control, since {@link #paintControl} draws the border. */
    private static final Border CONTROL_PADDING = new EmptyBorder(3, 8, 3, 8);
    private static final int CHIP_INSET = 2;
    static final int CHIP_SIZE = 12;
    private static final int CHIP_PADDING = 2;
    private static final int CHIP_GAP = 2;
    private static final float DIM_BORDER = 0.65f;
    private static final float HOVER_LIGHTEN = 0.35f;
    /** Inset and minimum gap of a row-style face's two parts. */
    private static final int ROW_PADDING = 6;
    private static final int ICON_GAP = 4;
    private static final int ROW_GAP = 8;
    private static final String ELLIPSIS = "…";

    private Hud() {
    }

    /**
     * A font of the UI's one family in one of the type scale's sizes ({@link #MICRO} to {@link #DISPLAY}). Every text
     * takes its font from here, never from the look-and-feel, whose default differs between platforms.
     */
    static Font font(int style, int size) {
        return new Font(Font.DIALOG, style, size);
    }

    /**
     * The one-pixel outline every panel and control shares. Not an etched border, whose shading
     * varies by platform.
     */
    public static Border outlineBorder() {
        return BorderFactory.createLineBorder(BORDER_IDLE);
    }

    /** A faint line across the top, splitting one part of a panel from the part above it. */
    static Border ruleAboveBorder(int gap) {
        return BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_DISABLED),
                new EmptyBorder(gap, 0, 0, 0));
    }

    /** The titled border every HUD panel wears. */
    public static Border panelBorder(String title) {
        return BorderFactory.createTitledBorder(outlineBorder(), title, TitledBorder.DEFAULT_JUSTIFICATION,
                TitledBorder.DEFAULT_POSITION, CAPTION_FONT, FOREGROUND);
    }

    /** Shared control setup: colours, font, padding, and no look-and-feel chrome. */
    static void styleControl(AbstractButton button) {
        button.setBackground(BACKGROUND);
        button.setForeground(FOREGROUND);
        button.setFont(LABEL_FONT);
        button.setBorder(CONTROL_PADDING);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setOpaque(true);
    }

    /**
     * Draws a control: a flat fill reacting to the mouse, its border, its icon or else its text, centred, and its
     * key chip in the top-left corner. A button has a neutral border; a tile is drawn as an upgrade node is, its accent
     * for a border and its price on a tag hanging from its bottom edge. Hover brightens the border; selected, on a
     * button and a tile alike, thickens it in the accent (a button's selected colour) and tints the fill toward it.
     * A button with an icon and a
     * row-style text (one with a tab) paints the icon first and the row beside it. Text keeps clear of a chip when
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

        g2.setColor(BACKGROUND);
        g2.fillRect(0, 0, width, height);
        float stroke = enabled && model.isSelected() ? STROKE_STRONG : STROKE;
        int body = face.price().isPresent() ? height - BuyTileLook.tagOverhang() : height;
        g2.setColor(fillFor(face, model, enabled));
        g2.fill(outline(width, body, 0f));
        g2.setColor(borderFor(face, model, enabled));
        g2.setStroke(new BasicStroke(stroke));
        g2.draw(outline(width, body, stroke / 2));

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
            int clear = face.hasChip() ? chipRoom(button, face.chip()) : 0;
            int textWidth = text == null ? 0 : button.getFontMetrics(button.getFont()).stringWidth(text);
            if (clear > 0 && textWidth <= width - 2 * clear) {
                paintCentredText(g2, button, width, height, ink);
            } else if (clear > 0 && textWidth <= width - clear - CHIP_GAP) {
                Graphics2D beside = (Graphics2D) g2.create();
                beside.translate(clear, 0);
                paintCentredText(beside, button, width - clear - CHIP_GAP, height, ink);
                beside.dispose();
            } else {
                paintCentredText(g2, button, width, height, ink);
            }
        }
        if (face.hasChip()) {
            paintChip(g2, face.chip(), CHIP_INSET, CHIP_INSET, chipBorderFor(enabled), chipInkFor(face, enabled));
        }
        face.price().ifPresent(price -> paintPriceTag(g2, face, enabled, width / 2f, body, price));
        g2.dispose();
    }

    private static void paintPriceTag(Graphics2D g2, ControlFace face, boolean enabled, float x, int edge, int price) {
        Graphics2D tag = (Graphics2D) g2.create();
        tag.translate(x, edge);
        BuyTileLook.Tone tone = !enabled ? BuyTileLook.Tone.UNAVAILABLE
                : face.dimmed() ? BuyTileLook.Tone.SHORT_OF_CASH : BuyTileLook.Tone.BUYABLE;
        BuyTileLook.paintTag(tag, 0f, 0f, price, tone, face.accent().orElse(FOREGROUND));
        tag.dispose();
    }

    /**
     * Control padding with room on the left for a chip of {@code label}, for a control whose chip comes and goes
     * often enough that it should never cover the text.
     */
    static Border paddingForChip(Component control, String label) {
        Insets padding = CONTROL_PADDING.getBorderInsets(control);
        return new EmptyBorder(padding.top, padding.left + chipRoom(control, label), padding.bottom, padding.right);
    }

    /** The room a chip takes from the left edge, its gap included. */
    static int chipRoom(Component control, String label) {
        return CHIP_INSET + chipWidth(control.getFontMetrics(CHIP_FONT), label) + CHIP_GAP;
    }

    private static int chipWidth(FontMetrics metrics, String label) {
        return Math.max(CHIP_SIZE, metrics.stringWidth(label) + 2 * CHIP_PADDING + 2);
    }

    /** {@link #paintChip} centred across {@code centre}, its top at {@code y}. */
    static void paintChipCentred(Graphics2D g2, String label, float centre, float y, Color border, Color ink) {
        paintChip(g2, label, centre - chipWidth(g2.getFontMetrics(CHIP_FONT), label) / 2f, y, border, ink);
    }

    /**
     * The one keycap every key is shown in, at ({@code x}, {@code y}): dark inside, {@code border} round it, the label
     * in {@code ink}. A chip's state is only its colours: {@link #CHIP_BORDER} and {@link #FOREGROUND} while its key
     * works, {@link #SHORT} ink while what it buys can't be paid for, the owner's colour once it is done, and the
     * disabled greys while it can't be used.
     */
    static void paintChip(Graphics2D g2, String label, float x, float y, Color border, Color ink) {
        Graphics2D chip = (Graphics2D) g2.create();
        chip.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        chip.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        chip.setFont(CHIP_FONT);
        FontMetrics metrics = chip.getFontMetrics();
        float width = chipWidth(metrics, label);
        Shape cap = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1, CHIP_SIZE - 1, ARC_SMALL, ARC_SMALL);
        chip.setColor(BACKGROUND);
        chip.fill(cap);
        chip.setColor(border);
        chip.setStroke(new BasicStroke(STROKE));
        chip.draw(cap);
        chip.setColor(ink);
        chip.drawString(label, x + (width - metrics.stringWidth(label)) / 2f,
                y + (CHIP_SIZE - metrics.getAscent() - metrics.getDescent()) / 2f + metrics.getAscent());
        chip.dispose();
    }

    /** A control's outline grown inward by {@code inset}, with the one corner of {@link #ARC}. */
    private static Shape outline(int width, int height, float inset) {
        float arc = Math.max(0f, ARC - 2 * inset);
        return new RoundRectangle2D.Float(inset, inset, width - 2 * inset, height - 2 * inset, arc, arc);
    }

    /** The rounded one-pixel outline of a control that is not a button, such as a text field. */
    static Border controlBorder(int padTopBottom, int padSides) {
        return BorderFactory.createCompoundBorder(new RoundedLineBorder(), new EmptyBorder(padTopBottom, padSides,
                padTopBottom, padSides));
    }

    /** {@link #STROKE} in {@link #BORDER_IDLE} with the control corner, inside a one-pixel inset. */
    private static final class RoundedLineBorder extends AbstractBorder {

        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public void paintBorder(Component component, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BORDER_IDLE);
                g2.setStroke(new BasicStroke(STROKE));
                g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, ARC, ARC));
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

    static Color borderFor(ControlFace face, ButtonModel model, boolean enabled) {
        boolean hot = model.isRollover() || model.isPressed();
        return face.accent().map(accent -> accentBorderFor(face, accent, model, enabled, hot)).orElseGet(() -> {
            if (!enabled) {
                return BORDER_DISABLED;
            }
            if (model.isSelected()) {
                return face.selectedColor().orElse(FOREGROUND);
            }
            return hot ? BORDER_HOVER : BORDER_IDLE;
        });
    }

    private static Color accentBorderFor(ControlFace face, Color accent, ButtonModel model, boolean enabled, boolean hot) {
        if (!enabled) {
            return withAlpha(accent, DIM_BORDER / 2);
        }
        if (model.isSelected()) {
            return accent;
        }
        if (hot) {
            // Hover lightens a dimmed border the way it lightens a full one: part of the way toward opaque.
            return face.dimmed() ? withAlpha(accent, DIM_BORDER + (1f - DIM_BORDER) * HOVER_LIGHTEN)
                    : mix(accent, Color.WHITE, HOVER_LIGHTEN);
        }
        return face.dimmed() ? withAlpha(accent, DIM_BORDER) : accent;
    }

    private static Color chipBorderFor(boolean enabled) {
        return enabled ? CHIP_BORDER : BORDER_DISABLED;
    }

    /** A chip's ink: plain, red while a tile's price can't be paid, grey while disabled. */
    private static Color chipInkFor(ControlFace face, boolean enabled) {
        if (!enabled) {
            return TEXT_DISABLED;
        }
        return face.dimmed() ? SHORT : FOREGROUND;
    }

    /** The colour a loaded level gives the HUD: its card colour, in the tint that reads as small text. */
    public static Color voiceOf(PathColor cardColor) {
        return TextTint.of(colorOf(cardColor));
    }

    /** Recolours the title of a {@link #panelBorder}: panels are built once, and each level has its own voice. */
    public static void setPanelTitleColor(JComponent panel, Color color) {
        ((TitledBorder) panel.getBorder()).setTitleColor(color);
        panel.repaint();
    }

    public static Color colorOf(PathColor color) {
        return new Color(color.r(), color.g(), color.b());
    }

    static Color withAlpha(Color color, float alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(255 * alpha));
    }

    /** {@code a} moved {@code t} of the way towards {@code b}, opaque. */
    static Color mix(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    static Color fillFor(ControlFace face, ButtonModel model, boolean enabled) {
        if (!enabled) {
            return BACKGROUND;
        }
        if (model.isPressed() && model.isArmed()) {
            return FILL_PRESSED;
        }
        if (model.isSelected()) {
            return mix(BACKGROUND, face.accent().or(face::selectedColor).orElse(FOREGROUND), SELECTED_TINT);
        }
        return model.isRollover() ? FILL_HOVER : BACKGROUND;
    }

    /** The text colour on {@link #fillFor}: {@code plain}, or the disabled grey. */
    static Color inkFor(ControlFace face, ButtonModel model, boolean enabled, Color plain) {
        return enabled ? plain : TEXT_DISABLED;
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

    private static String fitted(String text, int available, FontMetrics metrics) {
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
