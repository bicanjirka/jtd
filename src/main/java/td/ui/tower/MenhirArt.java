package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.render.MenhirDraw;
import td.ui.render.TowerLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * A Menhir as a flat standing stone in the Obelisk's grey: lit on its left, its rune a dark notch, cracks for each step
 * of its wear. It drops from above onto its shadow, and sinks and fades as it ends.
 */
final class MenhirArt {

    private static final Color LIT = new Color(0x7a7590);
    private static final Color SHADOW = new Color(0, 0, 0, 90);
    private static final Color EDGE = new Color(0x221f2b);
    /** How tall and broad the stone stands, and how high it falls from, in cells. */
    private static final float TALL = 0.95f;
    private static final float BROAD = 0.42f;
    private static final float FALLS = 1.6f;
    /** Its wear shows in this many steps of cracks. */
    private static final int WEAR_STEPS = 3;

    private MenhirArt() {
    }

    static void paint(Graphics2D g2, MenhirDraw stone) {
        float cell = stone.cell();
        float landed = (float) Easing.stepped(stone.landed());
        float lift = (1f - landed) * FALLS * cell;
        float tall = TALL * cell * (1f - 0.6f * stone.gone());
        float half = BROAD * cell / 2;
        Composite before = g2.getComposite();
        float alpha = Math.clamp(1f - stone.gone(), 0f, 1f);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        float shade = 0.5f + 0.5f * landed;
        g2.setColor(SHADOW);
        g2.fill(new Ellipse2D.Float(stone.x() - half * 1.3f * shade, stone.y() - half * 0.45f * shade,
                half * 2.6f * shade, half * 0.9f * shade));
        float foot = stone.y() - lift;
        Path2D.Float body = outline(stone.x(), foot, half, tall);
        g2.setColor(MenhirCut.STONE);
        g2.fill(body);
        Path2D.Float face = new Path2D.Float();
        face.moveTo(stone.x() - half, foot);
        face.lineTo(stone.x() - half * 0.9f, foot - tall * 0.7f);
        face.lineTo(stone.x() - half * 0.2f, foot - tall * 0.98f);
        face.lineTo(stone.x() - half * 0.05f, foot);
        face.closePath();
        g2.setColor(LIT);
        g2.fill(face);
        g2.setStroke(new BasicStroke(Math.max(1f, cell / 40f)));
        g2.setColor(EDGE);
        g2.draw(body);
        g2.setColor(MenhirCut.GROOVE);
        rune(g2, stone.look(), stone.x(), foot - tall * 0.5f, half * 0.45f);
        int cracks = Math.min(WEAR_STEPS, (int) Math.floor(stone.worn() * (WEAR_STEPS + 1)));
        for (int i = 0; i < cracks; i++) {
            float side = i % 2 == 0 ? 1f : -1f;
            float top = foot - tall * (0.85f - 0.25f * i);
            Path2D.Float crack = new Path2D.Float();
            crack.moveTo(stone.x() + side * half * 0.75f, top);
            crack.lineTo(stone.x() + side * half * 0.35f, top + tall * 0.08f);
            crack.lineTo(stone.x() + side * half * 0.5f, top + tall * 0.16f);
            crack.lineTo(stone.x() + side * half * 0.15f, top + tall * 0.22f);
            g2.draw(crack);
        }
        g2.setComposite(before);
    }

    private static Path2D.Float outline(float x, float foot, float half, float tall) {
        Path2D.Float body = new Path2D.Float();
        body.moveTo(x - half, foot);
        body.lineTo(x - half * 0.9f, foot - tall * 0.7f);
        body.quadTo(x - half * 0.6f, foot - tall, x + half * 0.1f, foot - tall * 0.98f);
        body.quadTo(x + half * 0.8f, foot - tall * 0.9f, x + half * 0.88f, foot - tall * 0.62f);
        body.lineTo(x + half, foot);
        body.closePath();
        return body;
    }

    /** The stone's rune, small, as a few strokes: an arrow, two rings, a broken cross, or a plain notch. */
    private static void rune(Graphics2D g2, TowerLook look, float x, float y, float r) {
        Path2D.Float mark = new Path2D.Float();
        if (look == TowerLook.RUNE_OF_STILLNESS) {
            mark.moveTo(x, y + r);
            mark.lineTo(x, y - r);
            mark.moveTo(x - r * 0.6f, y - r * 0.4f);
            mark.lineTo(x, y - r);
            mark.lineTo(x + r * 0.6f, y - r * 0.4f);
        } else if (look == TowerLook.RUNE_OF_AGES) {
            g2.draw(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r));
            g2.draw(new Ellipse2D.Float(x - r / 2, y - r / 2, r, r));
        } else if (look == TowerLook.RUNE_OF_SHADOW) {
            mark.moveTo(x - r, y);
            mark.lineTo(x - r * 0.2f, y);
            mark.moveTo(x + r * 0.2f, y);
            mark.lineTo(x + r, y);
            mark.moveTo(x, y - r);
            mark.lineTo(x, y + r);
        } else {
            mark.moveTo(x, y - r);
            mark.lineTo(x, y + r);
        }
        g2.draw(mark);
    }
}
