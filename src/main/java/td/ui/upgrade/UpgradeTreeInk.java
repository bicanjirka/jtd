package td.ui.upgrade;

import td.ui.paint.Hud;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;

/** The ink the tree's painters share: the tones and type more than one of them draws in, a dashed line, a centred word. */
final class UpgradeTreeInk {

    static final Color WHITE = Color.WHITE;
    static final Color GLOSS = new Color(141, 141, 144);
    static final Color DROP = new Color(255, 90, 90);
    static final Color BAND_FILL = new Color(24, 24, 26);
    static final Font NUMERAL_FONT = Hud.font(Font.BOLD, Hud.TITLE);

    private UpgradeTreeInk() {
    }

    static void centred(Graphics2D g, String text, Font font, float x, float baseline) {
        g.setFont(font);
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2f, baseline);
    }

    static Stroke dashed(float width, float on, float off) {
        return new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{on, off}, 0f);
    }
}
