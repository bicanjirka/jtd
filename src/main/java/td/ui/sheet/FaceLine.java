package td.ui.sheet;

import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;

/**
 * A line as high as a row's face, painted whole: a text line sits on the baseline, so only painting the face and
 * its words together centres the words on the face.
 */
final class FaceLine {

    private static final int GAP = 6;

    private FaceLine() {
    }

    /** How wide {@link #paint} is for {@code name} in {@code font}. */
    static int widthOf(Font font, String name) {
        return TermIconPainter.ROW + GAP + textWidth(font, name);
    }

    static int textWidth(Font font, String text) {
        return (int) Math.ceil(font.getStringBounds(text, new FontRenderContext(null, true, true)).getWidth());
    }

    /** The face with its top left at the origin, then {@code name} centred on it. */
    static void paint(Graphics2D g2, IconFace face, String name, Font font, Color color) {
        Graphics2D picture = (Graphics2D) g2.create();
        TermIconPainter.paint(picture, face, TermIconPainter.ROW);
        picture.dispose();
        paintText(g2, name, font, color, TermIconPainter.ROW + GAP);
    }

    /** {@code text} at {@code x}, its middle on the middle of a face-high box whose top left is the origin. */
    static void paintText(Graphics2D g2, String text, Font font, Color color, int x) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, x, (TermIconPainter.ROW + metrics.getAscent() - metrics.getDescent()) / 2f);
    }
}
