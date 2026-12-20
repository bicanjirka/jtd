package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.render.TowerGaugeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints the rounds up to a counted one, in a tower's gauge: a cartridge each, brass once fired, the counted one taller
 * and in its round's colour, alight and edged white while it is next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundsGaugeArt {

    /** Rounds up to a counted one, in gauge heights: how far apart, how large, and the counted one, full height. */
    private static final float ROUND_STEP = 0.44f;
    private static final float ROUND_WIDTH = 0.32f;
    private static final float ROUND_HEIGHT = 0.8f;
    private static final float COUNTED_WIDTH = 0.46f;
    /** How lit the counted one is before it is next. */
    private static final float COUNTED_WAITING = 0.45f;
    private static final float ROUND_EDGE = 0.08f;
    private static final Color BRASS = new Color(0xf0c468);
    private static final Color UNFIRED = new Color(0x4a4d56);

    private record RoundsLook(TowerGaugeDraw.Rounds rounds, int steps) {
    }

    private RoundsGaugeArt() {
    }

    /** How wide {@code rounds} are, in gauge heights. */
    static float width(TowerGaugeDraw.Rounds rounds) {
        return (rounds.every() - 1) * ROUND_STEP + COUNTED_WIDTH;
    }

    /** {@code rounds} centred on ({@code x}, {@code y}), {@code h} high, kept at {@code steps} of it. */
    static void paint(Graphics2D g2, TowerGaugeDraw.Rounds rounds, float x, float y, float h, int steps) {
        float width = width(rounds) * h;
        Stamps.paint(g2, new RoundsLook(rounds, steps), x, y, -width, -h, width, h, g -> {
            int before = rounds.every() - 1;
            for (int i = 0; i < before; i++) {
                float at = -width / 2f + (i * ROUND_STEP + ROUND_WIDTH / 2f) * h;
                drawRound(g, at, ROUND_WIDTH, ROUND_HEIGHT, i < rounds.fired() ? BRASS : UNFIRED, h, false);
            }
            boolean next = rounds.fired() == before;
            Color color = SniperShotArt.colorOf(rounds.counted());
            drawRound(g, width / 2f - COUNTED_WIDTH / 2f * h, COUNTED_WIDTH, 1f,
                    next ? color : BeingPainter.mix(Color.BLACK, color, COUNTED_WAITING), h, next);
        });
    }

    /** A cartridge standing on its foot, its nose round; the one that is next is edged white. */
    private static void drawRound(Graphics2D g, float x, float wide, float high, Color color, float h, boolean next) {
        float half = wide / 2f * h;
        float foot = h / 2f;
        float top = foot - high * h;
        float shoulder = top + high * h * 0.45f;
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(x - half, foot);
        shape.lineTo(x - half, shoulder);
        shape.quadTo(x - half * 0.9f, top, x, top);
        shape.quadTo(x + half * 0.9f, top, x + half, shoulder);
        shape.lineTo(x + half, foot);
        shape.closePath();
        g.setColor(Symbols.EDGE);
        g.setStroke(new BasicStroke(2f * ROUND_EDGE * h * (next ? 1.9f : 1f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        if (next) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f * ROUND_EDGE * h, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(shape);
        }
        g.setColor(color);
        g.fill(shape);
    }
}
