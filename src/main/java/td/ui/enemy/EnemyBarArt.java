package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.GlyphShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.paint.Tones;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.MarkerLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.OptionalInt;

/**
 * Paints the bars under an enemy as symbols, flat and in their own light, on one dark plate with cut corners, whose rim
 * is what keeps the bars of two enemies side by side apart. Health comes first, its doomed part, at its end, in the
 * Doom's colour, with the Doom's skull before it when that is all of it, and what a turn of time wound up will bring back, past
 * its end, in that cast's colour up to a pin; then a shield, then a cast in its own colour.
 * What is lost keeps a dark tone of its own, so it is never taken for the plate of a neighbour. Every height and edge is a whole number of screen pixels, so a row never blurs; a
 * plate and a row are each a kept picture, so a crowd of bars is placed, not filled.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class EnemyBarArt {

    /** In board pixels, as is every size here; each is raised to whole screen pixels, and a cast's to its least. */
    static final float HEALTH_HEIGHT = EnemyBarsDraw.HEALTH_HEIGHT;
    private static final float SHIELD_HEIGHT = 1.25f;
    private static final float THREAD_HEIGHT = 1.4f;
    private static final int THREAD_LEAST_PIXELS = 2;
    private static final float ROW_GAP = 0.5f;
    /** How far the plate stands out round its rows; as much is cut off its corners. */
    private static final float RIM = EnemyBarsDraw.RIM;
    private static final float RELEASE_GLOW_ALPHA = 0.6f;
    private static final float RELEASE_GLOW_SHARE = 0.6f;
    /** The diamond past a cast's end shows only from this device zoom: smaller, hollow and filled look alike. */
    private static final double MARK_FROM_ZOOM = 1.5;
    private static final float MARK_RADIUS = 1.6f;
    private static final float MARK_GAP = 1.4f;
    private static final float MARK_STROKE = 0.55f;
    private static final float NOTCH_WIDTH = 0.8f;
    private static final float NOTCH_STANDS_OUT = 0.9f;
    /** A phase dot's radius and its ring's stroke, never smaller on screen than the least. */
    private static final float DOT_RADIUS = 1.5f;
    private static final float DOT_LEAST_PIXELS = 2.2f;
    private static final float DOT_STROKE = 0.55f;
    private static final float DOT_STROKE_LEAST_PIXELS = 1f;
    private static final float DOT_GAP = 1.1f;
    static final Color NOTCH = new Color(0xFFD468);
    static final Color EDGE = new Color(0x14161a);
    private static final Color PLATE = new Color(0x08090b);
    private static final Color HEALTH_LOST = new Color(0x6e3530);
    /** How far the empty part of any other row leans from its fill to the plate. */
    private static final float LOST_LEAN = 0.72f;
    private static final Color BACK = EnemyLooks.barColor(new EnemyBarsDraw.Bar(EnemyBarLook.CAST_REWIND, 0f));
    /** How far what is to come back leans to the plate: it is not there yet. */
    private static final float BACK_LEAN = 0.4f;
    private static final float PIN_WIDTH = 0.8f;
    /** How wide its head is to each side, and how high it stands over the row. */
    private static final float PIN_HEAD = 1.7f;
    private static final float PIN_HIGH = 1.6f;
    private static final Color DOOM = MarkerLooks.color(MarkerLook.DOOM);
    /** The skull before a health bar its Doom will empty, as tall as this many health bars. */
    private static final float SKULL_HEIGHTS = 2.2f;

    /** The plate's kept picture, its rows' width and whole height in screen pixels. */
    private record Plate(int width, int height) {
    }

    private record Look(EnemyBarLook look, int rgb, Steps steps, EnemyBarsDraw.BarMark mark) {
    }

    /** The kept picture of a Doom's skull before a bar. */
    private enum Skull {
        DOOM
    }

    /** The row of phase dots at a radius and stroke, in board pixels. */
    private record Dots(EnemyBarsDraw.PhaseDots phases, float radius, float stroke) {
    }

    /** How wide a bar is in screen pixels, what fills it, and where it is notched. */
    private record Steps(int width, Filling filling, List<Float> notches) {
    }

    /** How many of a bar's screen pixels are filled, how many of those are doomed, and how many will be filled once turned back. */
    private record Filling(int filled, int doomed, OptionalInt back) {
    }

    private EnemyBarArt() {
    }

    /**
     * How many of a bar's {@code width} screen pixels a {@code fill} full shows: every pixel, so a slow loss shows as it
     * goes, and any fill at all at least one.
     */
    static int filledPixels(float fill, int width) {
        if (fill <= 0f) {
            return 0;
        }
        return Math.clamp(Math.round(fill * width), 1, width);
    }

    static void paint(Graphics2D g2, EnemyBarsDraw bars) {
        Composite composite = g2.getComposite();
        if (bars.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(bars.alpha(), 0f, 1f)));
        }
        double zoom = zoomOf(g2);
        // Even, so that both ends stand on a pixel's edge with the centre on one.
        int width = Math.max(2, (int) Math.round(bars.width() * zoom / 2) * 2);
        float half = (float) (width / zoom / 2);
        float gap = whole(ROW_GAP, zoom);
        float rows = -gap;
        for (int i = 0; i < bars.bars().size(); i++) {
            rows += heightOf(bars.bars().get(i).look(), zoom) + gap;
        }
        float rim = whole(RIM, zoom);
        // Rounded once for the whole stack: a plate and rows rounded each by itself would shift by a pixel as it walks.
        double shift = g2.getTransform().getTranslateY();
        float top = (float) ((Math.round(shift + bars.y() * zoom) - shift) / zoom);
        float full = rows;
        Stamps.paint(g2, new Plate(width, (int) Math.round(rows * zoom)), bars.x(), top, -half - rim, -rim, half + rim, full + rim,
                g -> plate(g, half, full, rim));
        for (int i = 0; i < bars.bars().size(); i++) {
            EnemyBarsDraw.Bar bar = bars.bars().get(i);
            float height = heightOf(bar.look(), zoom);
            row(g2, bars, bar, width, top, height);
            top += height + gap;
        }
        g2.setComposite(composite);
    }

    /** One bar of {@code bars}, its top at {@code top}, with what stands past its ends. */
    private static void row(Graphics2D g2, EnemyBarsDraw bars, EnemyBarsDraw.Bar bar, int width, float top, float height) {
        float half = (float) (width / zoomOf(g2) / 2);
        float middle = top + height / 2f;
        int filled = filledPixels(bar.fill(), width);
        int doomed = bar.doom().kills() ? filled : Math.min(filled, filledPixels(bar.doom().share(), width));
        OptionalInt back = bar.backTo().isPresent() ? OptionalInt.of(filledPixels((float) bar.backTo().getAsDouble(), width))
                : OptionalInt.empty();
        Look look = new Look(bar.look(), EnemyLooks.barColor(bar).getRGB(), new Steps(width, new Filling(filled, doomed, back), bar.notches()),
                bar.mark());
        float reach = reachOf(bar.look(), half);
        Stamps.paint(g2, look, bars.x(), top, -half - reach, -reach, half + reach + MARK_GAP + MARK_RADIUS * 2, height + reach,
                g -> draw(g, look, half, height));
        if (bar.seal().isPresent()) {
            EnemySealArt.paint(g2, bar.seal().get(), bars.x() - half + half * 2 * bar.seal().get().at(), bars.x() + half, middle);
        }
        if (bar.look() == EnemyBarLook.HEALTH && bars.dots().count() > 0) {
            dots(g2, bars.dots(), bars.x() + half, middle);
        }
        if (bar.doom().kills()) {
            float r = HEALTH_HEIGHT * SKULL_HEIGHTS / 2;
            Stamps.paint(g2, Skull.DOOM, bars.x() - half - MARK_GAP - r, middle, r * 1.5, EnemyBarArt::skull);
        }
    }

    private static double zoomOf(Graphics2D g2) {
        return Math.max(1e-6, g2.getTransform().getScaleX());
    }

    /** {@code size} board pixels as a whole number of screen pixels, at least one, in board pixels again. */
    private static float whole(float size, double zoom) {
        return (float) (Math.max(1, Math.round(size * zoom)) / zoom);
    }

    /** The plate under rows {@code half} wide to each side and {@code height} tall, from the origin down. */
    private static void plate(Graphics2D g, float half, float height, float rim) {
        Path2D.Float plate = new Path2D.Float();
        float x = half + rim;
        plate.moveTo(-half, -rim);
        plate.lineTo(half, -rim);
        plate.lineTo(x, 0);
        plate.lineTo(x, height);
        plate.lineTo(half, height + rim);
        plate.lineTo(-half, height + rim);
        plate.lineTo(-x, height);
        plate.lineTo(-x, 0);
        plate.closePath();
        g.setColor(PLATE);
        g.fill(plate);
    }

    /**
     * A short row of dots past the health bar's end, one for each phase of the fight: filled for those it has come to,
     * a ring for those still ahead. Flat and in its own light, like the bar.
     */
    private static void dots(Graphics2D g2, EnemyBarsDraw.PhaseDots phases, float barEnd, float middle) {
        double zoom = zoomOf(g2);
        float r = (float) Math.max(DOT_RADIUS, DOT_LEAST_PIXELS / zoom);
        float stroke = (float) Math.max(DOT_STROKE, DOT_STROKE_LEAST_PIXELS / zoom);
        Dots dots = new Dots(phases, r, stroke);
        float step = r * 2 + DOT_GAP;
        float reach = r + stroke;
        Stamps.paint(g2, dots, barEnd + MARK_GAP + r, middle, -reach, -reach, step * (phases.count() - 1) + reach, reach,
                g -> drawDots(g, dots, step));
    }

    private static void drawDots(Graphics2D g, Dots dots, float step) {
        float r = dots.radius();
        g.setStroke(new BasicStroke(dots.stroke(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < dots.phases().count(); i++) {
            Ellipse2D.Float dot = new Ellipse2D.Float(i * step - r, -r, r * 2, r * 2);
            g.setColor(EDGE);
            g.fill(new Ellipse2D.Float(i * step - r - dots.stroke(), -r - dots.stroke(), (r + dots.stroke()) * 2,
                    (r + dots.stroke()) * 2));
            if (i < dots.phases().reached()) {
                g.setColor(NOTCH);
                g.fill(dot);
            } else {
                Ellipse2D.Float ring = new Ellipse2D.Float(i * step - r + dots.stroke() / 2, -r + dots.stroke() / 2,
                        r * 2 - dots.stroke(), r * 2 - dots.stroke());
                g.setColor(NOTCH);
                g.draw(ring);
            }
        }
    }

    private static float heightOf(EnemyBarLook look, double zoom) {
        return switch (look) {
            case HEALTH -> whole(HEALTH_HEIGHT, zoom);
            case SHIELD -> whole(SHIELD_HEIGHT, zoom);
            case HEIR, CAST_HEAL, CAST_WARD, CAST_BOON, CAST_SUMMON, CAST_SHOVE, CAST_REWIND, CAST_HEX, CAST_FROST, CAST_RELEASED,
                 CAST_BROKEN -> Math.max(whole(THREAD_HEIGHT, zoom), (float) (THREAD_LEAST_PIXELS / zoom));
        };
    }

    /** How far round a bar its picture reaches: a cast's release glows wide. */
    private static float reachOf(EnemyBarLook look, float half) {
        return look == EnemyBarLook.CAST_RELEASED ? half * RELEASE_GLOW_SHARE * 2 : MARK_RADIUS + MARK_STROKE;
    }

    /** A row's fill from the origin down, {@code height} tall, and what is marked on it. */
    private static void draw(Graphics2D g, Look look, float half, float height) {
        float fill = look.steps().filling().filled() / (float) look.steps().width();
        boolean released = look.look() == EnemyBarLook.CAST_RELEASED;
        Color ink = released ? Color.WHITE : new Color(look.rgb(), true);
        double zoom = zoomOf(g);
        float end = onPixel(-half + half * 2 * fill, zoom);
        g.setColor(look.look() == EnemyBarLook.HEALTH ? HEALTH_LOST : Tones.toward(ink, PLATE, LOST_LEAN));
        g.fill(new Rectangle2D.Float(end, 0, half - end, height));
        g.setColor(ink);
        g.fill(new Rectangle2D.Float(-half, 0, end + half, height));
        if (look.steps().filling().doomed() > 0) {
            float from = onPixel(-half + half * 2 * (look.steps().filling().filled() - look.steps().filling().doomed()) / look.steps().width(), zoom);
            g.setColor(DOOM);
            g.fill(new Rectangle2D.Float(from, 0, end - from, height));
        }
        float back = -half + half * 2 * look.steps().filling().back().orElse(0) / look.steps().width();
        if (look.steps().filling().back().isPresent() && back > end) {
            g.setColor(Tones.toward(BACK, PLATE, BACK_LEAN));
            g.fill(new Rectangle2D.Float(end, 0, back - end, height));
        }
        look.steps().notches().forEach(at -> notch(g, -half + half * 2 * at, height));
        if (look.steps().filling().back().isPresent()) {
            pin(g, back, height);
        }
        if (released) {
            Glows.paint(g, 0, height / 2, half * RELEASE_GLOW_SHARE * 2, Color.WHITE, RELEASE_GLOW_ALPHA);
        }
        if (look.mark() != EnemyBarsDraw.BarMark.NONE && zoom >= MARK_FROM_ZOOM) {
            mark(g, look.mark(), half + MARK_GAP + MARK_RADIUS, height / 2, ink);
        }
    }

    private static float onPixel(float x, double zoom) {
        return (float) (Math.round(x * zoom) / zoom);
    }

    /** The Doom's skull, flat in its colour on a dark edge, centred on the origin. */
    private static void skull(Graphics2D g) {
        float r = HEALTH_HEIGHT * SKULL_HEIGHTS / 2;
        Shape skull = GlyphShapes.skullShape(r);
        g.setColor(EDGE);
        g.setStroke(new BasicStroke(r * 0.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(skull);
        g.setColor(DOOM);
        g.fill(skull);
    }

    /** A cut right through a row {@code height} tall, its ends standing out of it, so it reads over the fill and the plate alike. */
    private static void notch(Graphics2D g, float x, float height) {
        double pixel = 1 / zoomOf(g);
        float wide = (float) Math.max(NOTCH_WIDTH, pixel);
        g.setColor(EDGE);
        g.fill(new Rectangle2D.Float(x - wide, -NOTCH_STANDS_OUT, wide * 2, height + NOTCH_STANDS_OUT * 2));
        g.setColor(NOTCH);
        g.fill(new Rectangle2D.Float(x - wide / 2, -NOTCH_STANDS_OUT, wide, height + NOTCH_STANDS_OUT * 2));
    }

    /** A pin through a row {@code height} tall, its head pointing down on the row: where it will be filled to. */
    private static void pin(Graphics2D g, float x, float height) {
        float half = (float) Math.max(PIN_WIDTH, 1 / zoomOf(g)) / 2;
        Path2D.Float pin = new Path2D.Float();
        pin.moveTo(x - PIN_HEAD, -PIN_HIGH);
        pin.lineTo(x + PIN_HEAD, -PIN_HIGH);
        pin.lineTo(x + half, 0);
        pin.lineTo(x + half, height);
        pin.lineTo(x - half, height);
        pin.lineTo(x - half, 0);
        pin.closePath();
        g.setStroke(new BasicStroke(RIM, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(EDGE);
        g.draw(pin);
        g.setColor(BACK);
        g.fill(pin);
    }

    /** A diamond past the thread's end: hollow while the caster walks as it casts, filled while it stands. */
    private static void mark(Graphics2D g, EnemyBarsDraw.BarMark mark, float x, float y, Color ink) {
        float r = MARK_RADIUS;
        Path2D.Float diamond = new Path2D.Float();
        diamond.moveTo(x, y - r);
        diamond.lineTo(x + r * 0.75f, y);
        diamond.lineTo(x, y + r);
        diamond.lineTo(x - r * 0.75f, y);
        diamond.closePath();
        g.setStroke(new BasicStroke(MARK_STROKE * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(EDGE, 110));
        g.draw(diamond);
        g.setColor(ink);
        if (mark == EnemyBarsDraw.BarMark.FILLED) {
            g.fill(diamond);
        } else {
            g.setStroke(new BasicStroke(MARK_STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(diamond);
        }
    }
}
