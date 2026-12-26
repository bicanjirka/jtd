package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;

import javax.swing.AbstractButton;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/** The icons of the bar at the left and of the level select, each painted round its centre in the colour set. */
final class SideIcons {

    private static final int SIZE = 26;
    /** An icon under a key's chip stands off the button's middle, clear of the corner the chip is in. */
    private static final int CLEAR_OF_CHIP = 3;

    private SideIcons() {
    }

    /** Has {@code button} show {@code icon}, dimmed while it is disabled. */
    static void put(AbstractButton button, ControlFace face, Consumer<Graphics2D> icon) {
        int shift = face.hasChip() ? CLEAR_OF_CHIP : 0;
        button.setIcon(icon(icon, shift, Hud.FOREGROUND));
        button.setDisabledIcon(icon(icon, shift, Hud.TEXT_DISABLED));
    }

    private static PaintedIcon icon(Consumer<Graphics2D> icon, int shift, Color ink) {
        return new PaintedIcon(SIZE, SIZE, g2 -> {
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(shift, shift);
            g2.setColor(ink);
            icon.accept(g2);
        });
    }

    /** Its lines stand low, clear of a chip as wide as the button's half. */
    static void paintMenu(Graphics2D g2) {
        g2.setStroke(round(2f));
        for (int y = -2; y <= 7; y += 4) {
            g2.draw(new Line2D.Float(-7, y, 7, y));
        }
    }

    /** An arrow back round to where it began. */
    static void paintRestart(Graphics2D g2) {
        g2.setStroke(round(2f));
        g2.draw(new Arc2D.Float(-6, -6, 12, 12, 130, 280, Arc2D.OPEN));
        Path2D.Float head = new Path2D.Float();
        head.moveTo(-7.5f, -7.5f);
        head.lineTo(-0.5f, -5.5f);
        head.lineTo(-5.8f, -0.6f);
        head.closePath();
        g2.fill(head);
    }

    static void paintSound(Graphics2D g2) {
        paintSpeaker(g2);
        g2.setStroke(round(1.7f));
        g2.draw(new Arc2D.Float(-3.5f, -4, 8, 8, -45, 90, Arc2D.OPEN));
        g2.draw(new Arc2D.Float(-6, -7.5f, 15, 15, -45, 90, Arc2D.OPEN));
    }

    static void paintSoundOff(Graphics2D g2) {
        paintSpeaker(g2);
        g2.setStroke(round(1.8f));
        g2.draw(new Line2D.Float(3, -3, 9, 3));
        g2.draw(new Line2D.Float(3, 3, 9, -3));
    }

    private static void paintSpeaker(Graphics2D g2) {
        Path2D.Float speaker = new Path2D.Float();
        speaker.moveTo(-8, -2.5f);
        speaker.lineTo(-5, -2.5f);
        speaker.lineTo(-0.5f, -6.5f);
        speaker.lineTo(-0.5f, 6.5f);
        speaker.lineTo(-5, 2.5f);
        speaker.lineTo(-8, 2.5f);
        speaker.closePath();
        g2.fill(speaker);
    }

    static void paintGear(Graphics2D g2) {
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        for (int tooth = 0; tooth < 8; tooth++) {
            double angle = tooth * Math.PI / 4;
            g2.draw(new Line2D.Double(5 * Math.cos(angle), 5 * Math.sin(angle), 8.4 * Math.cos(angle), 8.4 * Math.sin(angle)));
        }
        g2.draw(new Ellipse2D.Float(-4.5f, -4.5f, 9, 9));
    }

    /** The rounds of a level, a line each. */
    static void paintRounds(Graphics2D g2) {
        g2.setStroke(round(1.8f));
        for (int y = -5; y <= 5; y += 5) {
            g2.fill(new Ellipse2D.Float(-8, y - 1.4f, 2.8f, 2.8f));
            g2.draw(new Line2D.Float(-2.5f, y, 7, y));
        }
    }

    static void paintWrench(Graphics2D g2) {
        g2.setStroke(round(3.4f));
        g2.draw(new Line2D.Float(-6, 6, 1.5f, -1.5f));
        g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Float(-0.4f, -8.4f, 8.8f, 8.8f, 75, -330, Arc2D.OPEN));
    }

    private static BasicStroke round(float width) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
}
