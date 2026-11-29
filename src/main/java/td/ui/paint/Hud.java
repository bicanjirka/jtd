package td.ui.paint;

import td.path.PathColor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/**
 * The HUD's tones and type: its palette, its type scale, the stroke and corner every control shares, and the key chip.
 */
public final class Hud {

    public static final Color BACKGROUND = new Color(13, 14, 16);
    public static final Color FOREGROUND = new Color(234, 234, 239);
    /** Chips, tags, and what is written across a bar. */
    public static final int MICRO = 9;
    /** Panel titles and fine print beside a value. */
    public static final int CAPTION = 11;
    /** Everything read: sheets, tooltips, controls, rows, fields, the Upgrades panel's words and prices. */
    public static final int BODY = 12;
    /** A number or glyph that is the point of its control. */
    public static final int TITLE = 15;
    public static final int HEADING = 19;
    public static final int DISPLAY = 30;
    /** A panel's title, and what shares its title line. */
    public static final Font CAPTION_FONT = font(Font.PLAIN, CAPTION);
    public static final Font BODY_FONT = font(Font.PLAIN, BODY);
    /** A control's or label's text: the body size, so nothing read is smaller than the sheets. */
    public static final Font LABEL_FONT = BODY_FONT;
    public static final Font GLYPH_FONT = font(Font.PLAIN, TITLE);
    public static final Color BORDER_IDLE = new Color(103, 103, 105);
    public static final Color BORDER_DISABLED = new Color(62, 62, 63);
    public static final Color BORDER_HOVER = new Color(158, 158, 161);
    public static final Color TEXT_DISABLED = new Color(113, 113, 115);
    /** Secondary text: captions, hints, what is not the value itself. */
    public static final Color TEXT_DIM = new Color(169, 169, 172);
    /** Sentences. */
    public static final Color TEXT_PROSE = new Color(172, 172, 175);
    /** Fine print beside a value. */
    public static final Color TEXT_GLOSS = new Color(141, 141, 144);
    /** What floats above a panel: tooltips and popups. */
    public static final Color RAISED = new Color(23, 23, 23);
    public static final Color FILL_HOVER = new Color(41, 41, 42);
    public static final Color FILL_PRESSED = new Color(66, 66, 67);
    public static final Color CHIP_BORDER = new Color(141, 141, 144);
    /** A price the player can't pay now. */
    public static final Color SHORT = new Color(255, 107, 107);
    public static final Font CHIP_FONT = font(Font.BOLD, MICRO);
    /** Every idle border: a control's, a tile's, a node's, an icon's, a chip's, a tag's, a panel's. */
    public static final float STROKE = 1f;
    /** A border that is selected, owned or active: one step heavier than {@link #STROKE}. */
    public static final float STROKE_STRONG = 2f;
    /** The corner of a control, tile, node or icon, as an arc's width. */
    public static final float ARC = 8f;
    /** The corner of a chip or tag, as an arc's width. */
    public static final float ARC_SMALL = 5f;
    /** How far a selected or owned thing's fill leans from the ground toward its accent. */
    public static final float SELECTED_TINT = 0.25f;
    public static final Font PRICE_FONT = font(Font.BOLD, MICRO);
    public static final int CHIP_INSET = 2;
    public static final int CHIP_SIZE = 12;
    private static final int CHIP_PADDING = 2;
    public static final int CHIP_GAP = 2;

    private Hud() {
    }

    /**
     * A font of the UI's one family in one of the type scale's sizes ({@link #MICRO} to {@link #DISPLAY}). Every text
     * takes its font from here, never from the look-and-feel, whose default differs between platforms.
     */
    public static Font font(int style, int size) {
        return new Font(Font.DIALOG, style, size);
    }

    /** The room a chip takes from the left edge, its gap included. */
    public static int chipRoom(Component control, String label) {
        return CHIP_INSET + chipWidth(control.getFontMetrics(CHIP_FONT), label) + CHIP_GAP;
    }

    private static int chipWidth(FontMetrics metrics, String label) {
        return Math.max(CHIP_SIZE, metrics.stringWidth(label) + 2 * CHIP_PADDING + 2);
    }

    /** {@link #paintChip} centred across {@code centre}, its top at {@code y}. */
    public static void paintChipCentred(Graphics2D g2, String label, float centre, float y, Color border, Color ink) {
        paintChip(g2, label, centre - chipWidth(g2.getFontMetrics(CHIP_FONT), label) / 2f, y, border, ink);
    }

    /**
     * The one keycap every key is shown in, at ({@code x}, {@code y}): dark inside, {@code border} round it, the label
     * in {@code ink}. A chip's state is only its colours: {@link #CHIP_BORDER} and {@link #FOREGROUND} while its key
     * works, {@link #SHORT} ink while what it buys can't be paid for, the owner's colour once it is done, and the
     * disabled greys while it can't be used.
     */
    public static void paintChip(Graphics2D g2, String label, float x, float y, Color border, Color ink) {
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

    /** The colour a loaded level gives the HUD: its card colour, in the tint that reads as small text. */
    public static Color voiceOf(PathColor cardColor) {
        return TextTint.of(colorOf(cardColor));
    }

    public static Color colorOf(PathColor color) {
        return new Color(color.r(), color.g(), color.b());
    }

    public static Color withAlpha(Color color, float alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(255 * alpha));
    }

    /** {@code a} moved {@code t} of the way towards {@code b}, opaque. */
    public static Color mix(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
