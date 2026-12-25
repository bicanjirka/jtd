package td.ui.control;

import td.term.TermNumbers;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The one look of whatever a click buys, an upgrade node and a tower tile alike: its size on screen, border, corner,
 * and the price tag on its bottom edge, in pixels.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class BuyTileLook {

    /** What a price tag says about its price. */
    public enum Tone {
        /** Bought: a tick in the owner's colour. */
        OWNED,
        BUYABLE,
        SHORT_OF_CASH,
        /** Not on offer now: locked, or needing something first. */
        UNAVAILABLE
    }

    public static final float SIZE = 40f;
    public static final float BORDER = Hud.STROKE;
    public static final float BORDER_TAKEN = Hud.STROKE_STRONG;
    /** A square's corner, as an arc's width. */
    public static final float CORNER = Hud.ARC;
    static final float TAG_HEIGHT = 14f;

    private static final Font TAG_FONT = Hud.CAPTION_FONT;
    private static final Font TAG_BOLD = TAG_FONT.deriveFont(Font.BOLD);
    private static final Color TAG_FILL = new Color(16, 16, 18);
    private static final Color TAG_BORDER = new Color(58, 58, 61);
    private static final Color GLOSS = new Color(141, 141, 144);
    private static final float TICK_WIDTH = 16f;
    private static final float TAG_PAD = 7f;
    private static final float TAG_ARC = Hud.ARC_SMALL;
    private static final float BASELINE = 4.5f;
    private static final Font COUNTDOWN_FONT = Hud.LABEL_FONT.deriveFont(Font.BOLD, 16f);
    private static final Color COUNTDOWN_PLATE = new Color(16, 16, 18, 190);
    private static final float COUNTDOWN_PAD = 4f;
    private static final float WAIT_BAR_HEIGHT = 4f;
    private static final float WAIT_BAR_GAP = 2f;

    private BuyTileLook() {
    }

    /**
     * The countdown of a tile {@code width} wide whose square ends at {@code edge}: its digits on a plate in the middle of
     * the square, and under it, where a tag would hang, a bar in {@code accent} that fills toward ready.
     */
    static void paintCountdown(Graphics2D g, float width, float edge, TileCountdown left, Color accent) {
        left.seconds().ifPresent(seconds -> paintDigits(g, width, edge, String.valueOf(seconds)));
        float top = edge + WAIT_BAR_GAP;
        g.setColor(TAG_BORDER);
        g.fill(new RoundRectangle2D.Float(0, top, width, WAIT_BAR_HEIGHT, WAIT_BAR_HEIGHT, WAIT_BAR_HEIGHT));
        g.setColor(accent);
        g.fill(new Rectangle2D.Float(0, top, width * left.share(), WAIT_BAR_HEIGHT));
    }

    private static void paintDigits(Graphics2D g, float width, float edge, String digits) {
        g.setFont(COUNTDOWN_FONT);
        FontMetrics metrics = g.getFontMetrics();
        float wide = metrics.stringWidth(digits);
        float tall = metrics.getAscent();
        g.setColor(COUNTDOWN_PLATE);
        g.fill(new RoundRectangle2D.Float((width - wide) / 2 - COUNTDOWN_PAD, (edge - tall) / 2,
                wide + 2 * COUNTDOWN_PAD, tall, TAG_ARC, TAG_ARC));
        g.setColor(Hud.FOREGROUND);
        Rectangle2D ink = COUNTDOWN_FONT.createGlyphVector(g.getFontRenderContext(), digits).getVisualBounds();
        g.drawString(digits, (width - wide) / 2, (float) (edge / 2 - ink.getCenterY()));
    }

    /** How far a tag hangs below the edge it sits on. */
    public static int tagOverhang() {
        return Math.round(TAG_HEIGHT / 2);
    }

    /**
     * The tag centred at {@code x} on the edge at {@code y}: the price, or a tick in {@code accent} once owned.
     */
    public static void paintTag(Graphics2D g, float x, float y, int price, Tone tone, Color accent) {
        paintTag(g, x, y, TermNumbers.cash(price), tone, accent);
    }

    /** The tag centred at {@code x} on the edge at {@code y}, showing {@code shown}, or a tick once owned. */
    public static void paintTag(Graphics2D g, float x, float y, String shown, Tone tone, Color accent) {
        boolean owned = tone == Tone.OWNED;
        String text = owned ? "✓" : shown;
        Font font = owned || tone == Tone.BUYABLE ? TAG_BOLD : TAG_FONT;
        g.setFont(font);
        float width = owned ? TICK_WIDTH : g.getFontMetrics().stringWidth(text) + TAG_PAD;
        Shape tag = new RoundRectangle2D.Float(Math.round(x - width / 2) + 0.5f, y - TAG_HEIGHT / 2 + 0.5f,
                Math.round(width) - 1f, TAG_HEIGHT - 1f, TAG_ARC, TAG_ARC);
        g.setColor(TAG_FILL);
        g.fill(tag);
        g.setColor(owned ? accent : TAG_BORDER);
        g.setStroke(new BasicStroke(Hud.STROKE));
        g.draw(tag);
        g.setColor(switch (tone) {
            case OWNED -> accent;
            case BUYABLE -> Hud.FOREGROUND;
            case SHORT_OF_CASH -> Hud.SHORT;
            case UNAVAILABLE -> GLOSS;
        });
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2f, y + BASELINE);
    }
}
