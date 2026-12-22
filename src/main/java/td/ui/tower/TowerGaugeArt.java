package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.EffectLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.Stamps;
import td.ui.paint.SymbolSize;
import td.ui.paint.Symbols;
import td.ui.render.EffectLook;
import td.ui.render.FlameDraw;
import td.ui.render.LoadedShell;
import td.ui.render.Palette;
import td.ui.render.TowerGaugeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Paints a tower's gauges as symbols for the player, as the enemy's belt is: flat, in one fixed light with a crisp dark
 * edge, as tall as a belt's sign at every zoom, and lower where they stand in rows one under another. Below the zoom of
 * full detail each shape keeps its form, smaller: a tally gives a pip per full five, as it does wherever its strokes
 * would be too wide; a queue gives the shells behind the front ones as dots. No digits: the board carries no text. Every
 * part is a kept picture; the tally is one, its fading stack in a few steps of strength.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TowerGaugeArt {

    private static final Color INK = new Color(242, 238, 228);
    private static final Color SHELL_GLINT = new Color(255, 255, 255, 120);
    /** The widest a tally of strokes may be, in cells: past it the tally takes its pip form. */
    private static final float TALLY_MOST_CELLS = 0.75f;
    /** A tally's strokes and their gates, in gauge heights. */
    private static final float STROKE = 0.13f;
    private static final float STROKE_EDGE = 0.07f;
    private static final float STROKE_GAP = 0.32f;
    private static final float GATE_GAP = 0.45f;
    private static final float STRIKE_LEFT = 0.35f;
    private static final float STRIKE_RIGHT = 0.55f;
    private static final float STRIKE_LOW = 0.28f;
    private static final float STRIKE_HIGH = -0.28f;
    /** At less than full detail: a pip per five, this share of the height round, so far apart in radii. */
    private static final float GATE_PIP = 0.38f;
    private static final float GATE_PIP_STEP = 2.6f;
    private static final float GATE_PIP_TUCK = 0.6f;
    private static final float SHORT_STROKE = 0.35f;
    /** What the stack that fades next keeps of itself at the end of its wait, and the steps it dims in. */
    private static final float FADED = 0.43f;
    private static final int FADE_STEPS = 4;
    /** A queue's shells in gauge heights: the front ones wider and taller, a gap behind them, the rest as dots. */
    private static final float SHELL_STEP = 0.75f;
    private static final float FRONT_WIDTH = 0.62f;
    private static final float QUEUED_WIDTH = 0.5f;
    private static final float QUEUED_HEIGHT = 0.8f;
    private static final float FRONT_GAP = 0.2f;
    private static final float SHELL_EDGE = 0.08f;
    private static final float DOT = 0.2f;
    private static final float DOT_STEP = 2.9f;
    private static final float DOT_GAP = 0.35f;
    private static final float DOT_DROP = 0.1f;
    /** A fill's bar in gauge heights, its edge as thick, its empty part this much of its colour. */
    private static final float BAR_WIDTH = 2.4f;
    private static final float BAR_HEIGHT = 0.5f;
    private static final float BAR_EDGE = 0.09f;
    private static final float BAR_EMPTY = 0.3f;
    private static final float BAR_GLINT = 0.35f;
    private static final int BAR_STEPS = 40;
    /** A day's notch in gauge heights: so tall, so far from the next; an empty one keeps this much of its strength. */
    private static final float NOTCH_HEIGHT = 0.7f;
    private static final float NOTCH_STEP = 0.36f;
    private static final float NOTCH_EMPTY = 0.3f;
    /** A notch fills and takes the backward day's colour in this many steps. */
    private static final int NOTCH_STEPS = 9;
    private static final Color BACKWARD = EffectLooks.color(EffectLook.YESTERDAY);
    /** Rows one under another are this share of a lone one's height, and so far apart in their own. */
    private static final float ROW_HEIGHT = 0.75f;
    private static final float ROW_GAP = 0.16f;
    /** How far apart gauges side by side are, in gauge heights. */
    private static final float SIDE_GAP = 0.28f;
    /** Heights are kept in quarters of a board pixel. */
    private static final float HEIGHT_STEPS = 4f;

    private record TallyLook(int stacks, boolean strokes, int fadeStep, int heightSteps) {
    }

    private record ShellLook(LoadedShell kind, boolean front, int heightSteps) {
    }

    private record DotLook(LoadedShell kind, int heightSteps) {
    }

    private record BarLook(int fillSteps, FlameDraw.Fire fire, int heightSteps) {
    }

    private record NotchLook(int days, int fullSteps, int backwardSteps, int heightSteps) {
    }

    private TowerGaugeArt() {
    }

    static void paint(Graphics2D g2, TowerGaugeDraw draw, int scale) {
        double zoom = Symbols.zoomOf(g2);
        List<TowerGaugeDraw.Row> rows = draw.rows();
        float height = SymbolSize.height(scale, zoom) * (rows.size() > 1 ? ROW_HEIGHT : 1f);
        int steps = Math.max(1, Math.round(height * HEIGHT_STEPS));
        Size size = new Size(steps / HEIGHT_STEPS, steps, SymbolSize.fullDetailAt(zoom), scale);
        float top = draw.y();
        for (int i = 0; i < rows.size(); i++) {
            paintRow(g2, rows.get(i).gauges(), draw.x(), top, size);
            top += size.h() * (1f + ROW_GAP);
        }
    }

    /**
     * How large a row's gauges are painted.
     *
     * @param h     how tall, in board pixels
     * @param steps the same as their pictures are kept
     * @param full  whether the board is seen near enough for their full detail
     * @param scale a cell in board pixels
     */
    private record Size(float h, int steps, boolean full, int scale) {
    }

    private static void paintRow(Graphics2D g2, List<TowerGaugeDraw.Gauge> gauges, float x, float top, Size size) {
        if (gauges.size() == 1) {
            paint(g2, gauges.getFirst(), x, top, size);
            return;
        }
        float gap = SIDE_GAP * size.h();
        float wide = -gap;
        for (int i = 0; i < gauges.size(); i++) {
            wide += gap + widthOf(gauges.get(i), size);
        }
        float left = x - wide / 2f;
        for (int i = 0; i < gauges.size(); i++) {
            float own = widthOf(gauges.get(i), size);
            paint(g2, gauges.get(i), left + own / 2f, top, size);
            left += own + gap;
        }
    }

    /** {@code gauge} centred on {@code x}, its top at {@code top}. */
    private static void paint(Graphics2D g2, TowerGaugeDraw.Gauge gauge, float x, float top, Size size) {
        float h = size.h();
        int steps = size.steps();
        float middle = top + h / 2f;
        switch (gauge) {
            case TowerGaugeDraw.Tally tally -> paintTally(g2, tally, x, middle, size);
            case TowerGaugeDraw.Rounds rounds -> RoundsGaugeArt.paint(g2, rounds, x, middle, h, steps);
            case TowerGaugeDraw.Charges charges -> SpellPipArt.paint(g2, charges.pips(), x, middle, h, steps);
            case TowerGaugeDraw.Queue queue -> paintQueue(g2, queue, x, top, h, steps, size.full());
            case TowerGaugeDraw.Fill fill -> paintFill(g2, fill, x, middle, h, steps);
            case TowerGaugeDraw.Notches notches -> paintNotches(g2, notches, x, middle, h, steps);
            case TowerGaugeDraw.Nest nest -> NestGaugeArt.paint(g2, nest, x, middle, h, steps);
        }
    }

    /** How wide {@code gauge} is painted, in board pixels. */
    private static float widthOf(TowerGaugeDraw.Gauge gauge, Size size) {
        return size.h() * switch (gauge) {
            case TowerGaugeDraw.Tally tally -> strokesFit(tally.stacks(), size) ? tallyWidth(tally.stacks())
                    : gatePipWidth(tally.stacks());
            case TowerGaugeDraw.Rounds rounds -> RoundsGaugeArt.width(rounds);
            case TowerGaugeDraw.Charges charges -> SpellPipArt.width(charges.pips().size());
            case TowerGaugeDraw.Queue queue -> queueWidth(queue, size.full());
            case TowerGaugeDraw.Fill _ -> BAR_WIDTH;
            case TowerGaugeDraw.Notches notches -> (notches.days() - 1) * NOTCH_STEP + STROKE;
            case TowerGaugeDraw.Nest nest -> NestGaugeArt.width(nest);

        };
    }

    /**
     * A short stroke for each day, the full ones bright and the rest faint; as the day comes that the sun runs backward
     * all of them cross over to the shadow's own colour, and back as it goes.
     */
    private static void paintNotches(Graphics2D g2, TowerGaugeDraw.Notches notches, float x, float y, float h,
            int steps) {
        float reach = (notches.days() - 1) * NOTCH_STEP * h / 2f + h;
        int fullSteps = Math.round(notches.full() * NOTCH_STEPS);
        int backwardSteps = Math.round(notches.backward() * NOTCH_STEPS);
        Stamps.paint(g2, new NotchLook(notches.days(), fullSteps, backwardSteps, steps), x, y, -reach, -h,
                reach, h, g -> {
                float left = -(notches.days() - 1) * NOTCH_STEP * h / 2f;
                float half = NOTCH_HEIGHT * h / 2f;
                float backward = backwardSteps / (float) NOTCH_STEPS;
                Color ink = BeingPainter.mix(INK, BACKWARD, backward);
                for (int i = 0; i < notches.days(); i++) {
                    float at = left + i * NOTCH_STEP * h;
                    Line2D notch = new Line2D.Float(at, -half, at, half);
                    float filled = Math.max(backward, Math.clamp(fullSteps / (float) NOTCH_STEPS - i, 0f, 1f));
                    edgedLine(g, notch, h, NOTCH_EMPTY + (1f - NOTCH_EMPTY) * filled, ink);
                }
            });
    }

    private static boolean strokesFit(int stacks, Size size) {
        return size.full() && tallyWidth(stacks) * size.h() <= TALLY_MOST_CELLS * size.scale();
    }

    private static void paintTally(Graphics2D g2, TowerGaugeDraw.Tally tally, float x, float y, Size size) {
        boolean strokes = strokesFit(tally.stacks(), size);
        float h = size.h();
        int fadeStep = Math.round(tally.fading() * FADE_STEPS);
        float reach = (strokes ? tallyWidth(tally.stacks()) : gatePipWidth(tally.stacks())) * h / 2f + h;
        Stamps.paint(g2, new TallyLook(tally.stacks(), strokes, fadeStep, size.steps()), x, y, -reach, -h, reach, h, g -> {
            float last = 1f - fadeStep / (float) FADE_STEPS * (1f - FADED);
            if (strokes) {
                drawStrokes(g, tally.stacks(), h, last);
            } else {
                drawGatePips(g, tally.stacks(), h, last);
            }
        });
    }

    /** A tally of {@code stacks} in strokes, as wide as so many gauge heights. */
    private static float tallyWidth(int stacks) {
        return strokesRight(stacks) - strokesLeft(stacks);
    }

    /** Where the first stroke's left edge, or the first strike's, lies from the first stroke, in gauge heights. */
    private static float strokesLeft(int stacks) {
        return -STROKE / 2f - (stacks > 4 ? STRIKE_LEFT * STROKE_GAP : 0f);
    }

    /** Where the last stroke's right edge, or the last strike's, lies from the first stroke, in gauge heights. */
    private static float strokesRight(int stacks) {
        int gates = stacks / 5;
        int rest = stacks % 5;
        float gate = 4 * STROKE_GAP + GATE_GAP - STROKE_GAP;
        if (rest == 0) {
            return (gates - 1) * gate + 4 * STROKE_GAP - STRIKE_RIGHT * STROKE_GAP + STROKE / 2f;
        }
        return gates * gate + (rest - 1) * STROKE_GAP + STROKE / 2f;
    }

    private static float gatePipWidth(int stacks) {
        return stacks / 5 * GATE_PIP * GATE_PIP_STEP + stacks % 5 * STROKE_GAP;
    }

    /** Four strokes and a fifth struck across them, gate by gate; the last stack at {@code last} of its strength. */
    private static void drawStrokes(Graphics2D g, int stacks, float h, float last) {
        float x = -(strokesLeft(stacks) + strokesRight(stacks)) * h / 2f;
        int drawn = 0;
        while (drawn < stacks) {
            float gateLeft = x;
            int inGate = Math.min(4, stacks - drawn);
            for (int i = 0; i < inGate; i++) {
                drawn++;
                edgedLine(g, new Line2D.Float(x, -h / 2f, x, h / 2f), h, drawn == stacks ? last : 1f);
                x += STROKE_GAP * h;
            }
            if (inGate == 4 && drawn < stacks) {
                drawn++;
                edgedLine(g, new Line2D.Float(gateLeft - STRIKE_LEFT * STROKE_GAP * h, STRIKE_LOW * h,
                        x - STRIKE_RIGHT * STROKE_GAP * h, STRIKE_HIGH * h), h, drawn == stacks ? last : 1f);
                x += (GATE_GAP - STROKE_GAP) * h;
            }
        }
    }

    /** A pip per full five, then a short stroke per stack past them; the last at {@code last} of its strength. */
    private static void drawGatePips(Graphics2D g, int stacks, float h, float last) {
        int gates = stacks / 5;
        int rest = stacks % 5;
        float r = GATE_PIP * h;
        float x = -gatePipWidth(stacks) * h / 2f + r;
        for (int i = 0; i < gates; i++) {
            float strength = rest == 0 && i == gates - 1 ? last : 1f;
            g.setColor(withStrength(Symbols.EDGE, strength));
            g.fill(disc(x, 0, r + STROKE_EDGE * h));
            g.setColor(withStrength(INK, strength));
            g.fill(disc(x, 0, r));
            x += r * GATE_PIP_STEP;
        }
        x -= gates > 0 ? r * GATE_PIP_TUCK : r;
        for (int i = 0; i < rest; i++) {
            edgedLine(g, new Line2D.Float(x, -SHORT_STROKE * h, x, SHORT_STROKE * h), h, i == rest - 1 ? last : 1f);
            x += STROKE_GAP * h;
        }
    }

    private static void edgedLine(Graphics2D g, Line2D line, float h, float strength) {
        edgedLine(g, line, h, strength, INK);
    }

    private static void edgedLine(Graphics2D g, Line2D line, float h, float strength, Color ink) {
        g.setStroke(new BasicStroke((STROKE + 2 * STROKE_EDGE) * h, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(withStrength(Symbols.EDGE, strength));
        g.draw(line);
        g.setStroke(new BasicStroke(STROKE * h, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(withStrength(ink, strength));
        g.draw(line);
    }

    /** How wide a queue is, in gauge heights. */
    private static float queueWidth(TowerGaugeDraw.Queue queue, boolean full) {
        return frontRow(queue) + backRow(queue, full);
    }

    private static float frontRow(TowerGaugeDraw.Queue queue) {
        return (queue.front() - 1) * SHELL_STEP + FRONT_WIDTH;
    }

    private static float backRow(TowerGaugeDraw.Queue queue, boolean full) {
        int behind = queue.shells().size() - queue.front();
        if (behind == 0) {
            return 0f;
        }
        return full ? FRONT_GAP + SHELL_STEP * behind - (SHELL_STEP - QUEUED_WIDTH) / 2f
                : DOT_GAP + DOT * DOT_STEP * (behind - 1) + 2 * DOT;
    }

    private static void paintQueue(Graphics2D g2, TowerGaugeDraw.Queue queue, float x, float top, float h, int steps,
            boolean full) {
        List<LoadedShell> shells = queue.shells();
        int front = queue.front();
        int behind = shells.size() - front;
        float left = x - queueWidth(queue, full) * h / 2f;
        float middle = top + h / 2f;
        for (int i = 0; i < front; i++) {
            paintShell(g2, shells.get(i), true, left + (FRONT_WIDTH / 2f + i * SHELL_STEP) * h, middle, h, steps);
        }
        float after = left + frontRow(queue) * h;
        for (int i = 0; i < behind; i++) {
            LoadedShell kind = shells.get(front + i);
            if (full) {
                paintShell(g2, kind, false, after + (FRONT_GAP + QUEUED_WIDTH / 2f + i * SHELL_STEP) * h, middle, h,
                        steps);
            } else {
                paintDot(g2, kind, after + (DOT_GAP + DOT + i * DOT * DOT_STEP) * h, middle + DOT_DROP * h, h, steps);
            }
        }
    }

    /** A shell standing on the gauge's bottom edge: a front one as tall as the gauge, a queued one shorter. */
    private static void paintShell(Graphics2D g2, LoadedShell kind, boolean front, float x, float y, float h,
            int steps) {
        float w = (front ? FRONT_WIDTH : QUEUED_WIDTH) * h;
        float tall = (front ? 1f : QUEUED_HEIGHT) * h;
        float e = SHELL_EDGE * h;
        float bottom = h / 2f;
        Color color = MortarShells.colourOf(kind);
        Stamps.paint(g2, new ShellLook(kind, front, steps), x, y, h, g -> {
            g.setColor(Symbols.EDGE);
            g.fill(capsule(-w / 2f - e, bottom - tall - e, w + 2 * e, tall + 2 * e));
            g.setColor(color);
            g.fill(capsule(-w / 2f, bottom - tall, w, tall));
            g.setColor(SHELL_GLINT);
            g.fill(new RoundRectangle2D.Float(-w * 0.3f, bottom - tall * 0.88f, w * 0.25f, tall * 0.38f, w * 0.24f,
                    w * 0.24f));
        });
    }

    private static void paintDot(Graphics2D g2, LoadedShell kind, float x, float y, float h, int steps) {
        float r = DOT * h;
        Color color = MortarShells.colourOf(kind);
        Stamps.paint(g2, new DotLook(kind, steps), x, y, h, g -> {
            g.setColor(Symbols.EDGE);
            g.fill(disc(0, 0, r + SHELL_EDGE * h));
            g.setColor(color);
            g.fill(disc(0, 0, r));
        });
    }

    private static void paintFill(Graphics2D g2, TowerGaugeDraw.Fill fill, float x, float y, float h, int steps) {
        int fillSteps = Math.round(Math.clamp(fill.share(), 0f, 1f) * BAR_STEPS);
        float w = BAR_WIDTH * h;
        float tall = BAR_HEIGHT * h;
        float e = BAR_EDGE * h;
        float reach = w / 2f + h;
        Stamps.paint(g2, new BarLook(fillSteps, fill.fire(), steps), x, y, -reach, -h, reach, h, g -> {
            g.setColor(Symbols.EDGE);
            g.fill(new Rectangle2D.Float(-w / 2f - e, -tall / 2f - e, w + 2 * e, tall + 2 * e));
            Color tone = RoleColors.colorFor(toneOf(fill.fire()));
            g.setColor(BeingPainter.mix(Color.BLACK, tone, BAR_EMPTY));
            g.fill(new Rectangle2D.Float(-w / 2f, -tall / 2f, w, tall));
            float filled = w * fillSteps / BAR_STEPS;
            g.setColor(tone);
            g.fill(new Rectangle2D.Float(-w / 2f, -tall / 2f, filled, tall));
            g.setColor(SHELL_GLINT);
            g.fill(new Rectangle2D.Float(-w / 2f, -tall / 2f, filled, tall * BAR_GLINT));
        });
    }

    /** A tank's colour: the fire it burns as, the Dragon's in the oil's orange. */
    private static Palette toneOf(FlameDraw.Fire fire) {
        return switch (fire) {
            case SOUL -> Palette.TOWER_TANK_SOUL;
            case COLD -> Palette.TOWER_TANK_COLD;
            case FLAME, DRAGON -> Palette.TOWER_STREAM_MIDDLE;
        };
    }

    private static Shape capsule(float x, float y, float w, float h) {
        return new RoundRectangle2D.Float(x, y, w, h, w, w);
    }

    static Ellipse2D disc(float x, float y, float r) {
        return new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r);
    }

    private static Color withStrength(Color color, float strength) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                Math.round(color.getAlpha() * Math.clamp(strength, 0f, 1f)));
    }
}
