package td.ui.control;

import td.ui.paint.Hud;

import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** What the HUD's text inputs share: their tones, their ground and the ghost after the caret. A disabled one reads as text. */
final class FieldLook {

    private static final Color BACKGROUND = new Color(29, 29, 30);
    private static final Color GHOST = new Color(128, 128, 131);

    private FieldLook() {
    }

    static void style(JTextComponent field) {
        field.setFont(Hud.LABEL_FONT);
        field.setBackground(BACKGROUND);
        field.setForeground(Hud.FOREGROUND);
        field.setDisabledTextColor(Hud.TEXT_DIM);
        field.setCaretColor(Hud.FOREGROUND);
        field.setSelectionColor(Hud.FILL_PRESSED);
        field.setSelectedTextColor(Hud.FOREGROUND);
        field.setBorder(HudControls.controlBorder(2, 4));
        field.setOpaque(false);
    }

    /** The fill inside the rounded border, which an opaque field would square off; a field that takes no input has none. */
    static void paintGround(Graphics g, JTextComponent field) {
        if (!field.isEnabled()) {
            return;
        }
        Graphics2D fill = (Graphics2D) g.create();
        try {
            fill.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            fill.setColor(field.getBackground());
            fill.fill(new RoundRectangle2D.Float(0, 0, field.getWidth(), field.getHeight(), Hud.ARC, Hud.ARC));
        } finally {
            fill.dispose();
        }
    }

    static void paintGhost(Graphics g, JTextComponent field, String ghost) {
        if (ghost.isEmpty()) {
            return;
        }
        Rectangle2D caret = placeOf(field, field.getCaretPosition());
        g.setFont(field.getFont());
        g.setColor(GHOST);
        g.drawString(ghost, (int) caret.getX() + 1, (int) caret.getY() + g.getFontMetrics().getAscent());
    }

    /** Where {@code field} draws the place before its character {@code position}. */
    static Rectangle2D placeOf(JTextComponent field, int position) {
        try {
            return field.modelToView2D(position);
        } catch (BadLocationException e) {
            throw new IllegalStateException("No such place in the text: " + position, e);
        }
    }
}
