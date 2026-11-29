package td.ui.paint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;

/** A line on the ground (a range, a ring), thin and soft: a hairline over a faint halo of its own colour. */
public final class SoftLine {

    private static final Stroke HAIRLINE = new BasicStroke(0.8f);
    private static final Stroke HALO = new BasicStroke(3.5f);
    private static final float HALO_SHARE = 0.18f;

    private SoftLine() {
    }

    public static void paint(Graphics2D g2, Shape line, Color color) {
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(color, Math.round(color.getAlpha() * HALO_SHARE)));
        g2.setStroke(HALO);
        g2.draw(line);
        g2.setColor(color);
        g2.setStroke(HAIRLINE);
        g2.draw(line);
        g2.setStroke(defaultStroke);
    }
}
