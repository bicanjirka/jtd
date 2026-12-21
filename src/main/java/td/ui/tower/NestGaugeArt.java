package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.render.LoadedMissile;
import td.ui.render.TowerGaugeDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints the places of an Aerie's nest in its gauge: an upright crystal a place, in the colour of the missile it holds,
 * hollow while it is empty; the next to load fills from its foot in the colour of the missile it will hold.

 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class NestGaugeArt {

    /** A place, in gauge heights: so far from the next, so wide and so tall; its edge as thick. */
    private static final float STEP = 0.62f;
    private static final float WIDTH = 0.48f;
    private static final float HEIGHT = 0.9f;
    private static final float EDGE = 0.09f;
    /**
     * An empty place is one neutral hollow on every look, rimmed this thick, so that no missile's colour, however dark,
     * reads as empty.
     */
    private static final Color HOLLOW = new Color(0x262a31);
    private static final Color HOLLOW_RIM = new Color(0x737c8c);
    private static final float RIM = 0.06f;
    /** The lit face of a held crystal: its left half this much lighter. */
    private static final float LIT_FACE = 0.3f;
    private static final int FILL_STEPS = 12;

    private record PlaceLook(LoadedMissile held, boolean empty, int fillSteps, int steps) {
    }

    private NestGaugeArt() {
    }

    /** How wide {@code nest} is, in gauge heights. */
    static float width(TowerGaugeDraw.Nest nest) {
        return (nest.places() - 1) * STEP + WIDTH;
    }

    /** {@code nest} centred on ({@code x}, {@code y}), {@code h} high, kept at {@code steps} of it. */
    static void paint(Graphics2D g2, TowerGaugeDraw.Nest nest, float x, float y, float h, int steps) {
        float first = x - (nest.places() - 1) * STEP * h / 2f;
        int held = nest.held().size();
        for (int i = 0; i < nest.places(); i++) {
            PlaceLook look;
            if (i < held) {
                look = new PlaceLook(nest.held().get(i), false, FILL_STEPS, steps);
            } else {
                int fill = i == held ? Math.min(FILL_STEPS - 1, Math.round(nest.share() * FILL_STEPS)) : 0;
                look = new PlaceLook(nest.coming(), true, fill, steps);
            }
            Stamps.paint(g2, look, first + i * STEP * h, y, h, g -> drawPlace(g, look, h));
        }
    }

    /** A crystal standing in its place, lit on its left face; an empty one hollow, filling from its foot as it loads. */
    private static void drawPlace(Graphics2D g, PlaceLook look, float h) {
        float w = WIDTH * h / 2f;
        float t = HEIGHT * h / 2f;
        float e = EDGE * h;
        g.setColor(Symbols.EDGE);
        g.fill(crystal(w + e, t + e * 1.4f));
        Color color = EffectLooks.color(look.held().look());
        Shape inner = crystal(w, t);
        if (!look.empty()) {
            g.setColor(color);
            g.fill(inner);
            g.setColor(BeingPainter.mix(color, Color.WHITE, LIT_FACE));
            Area lit = new Area(inner);
            lit.intersect(new Area(new Rectangle2D.Float(-w, -t, w, 2 * t)));
            g.fill(lit);
            return;
        }
        float r = RIM * h;
        g.setColor(HOLLOW_RIM);
        g.fill(inner);
        g.setColor(HOLLOW);
        g.fill(crystal(w - r, t - r * 1.4f));
        if (look.fillSteps() > 0) {
            float top = t - 2 * t * look.fillSteps() / FILL_STEPS;
            Area filled = new Area(inner);
            filled.intersect(new Area(new Rectangle2D.Float(-w, top, 2 * w, t - top)));
            g.setColor(color);
            g.fill(filled);
        }
    }

    /** An upright crystal, a lozenge {@code w} to each side and {@code t} up and down. */
    private static Shape crystal(float w, float t) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(0, -t);
        p.lineTo(w, -t * 0.35f);
        p.lineTo(w, t * 0.55f);
        p.lineTo(0, t);
        p.lineTo(-w, t * 0.55f);
        p.lineTo(-w, -t * 0.35f);
        p.closePath();
        return p;
    }
}
