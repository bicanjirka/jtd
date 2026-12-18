package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.GlyphShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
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
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Paints the bars under an enemy as symbols, flat and in their own light: health a slim capsule on a soft shadow whose
 * lost part is a faint groove and whose doomed part, at its end, is the Doom's colour, with the Doom's skull before it
 * when that is all of it; a shield a pale sheath laid along its top, a cast a thread in the cast's colour with a
 * bead of light at its end. Each bar is a kept picture per look, width and fill, so a crowd of bars is placed, not
 * filled.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class EnemyBarArt {

    /** A bar's fill is kept in this many steps. */
    static final int FILL_STEPS = 16;
    private static final float WIDTH_STEPS_PER_PIXEL = 2f;
    /** In board pixels; a thread is never thinner on screen than {@link #THREAD_LEAST_PIXELS}. */
    static final float CAPSULE_HEIGHT = 2.2f;
    private static final float SHEATH_HEIGHT = 1.25f;
    private static final float THREAD_HEIGHT = 1.4f;
    private static final float THREAD_LEAST_PIXELS = 2f;
    private static final float ROW_GAP = 0.6f;
    private static final float SHADOW_SPREAD = 0.6f;
    private static final float SHADOW_DROP = 0.45f;
    private static final float SHADOW_ALPHA = 0.3f;
    private static final float GROOVE_ALPHA = 0.55f;
    private static final float THREAD_TRACK_ALPHA = 0.25f;
    private static final float SHEATH_ALPHA = 0.92f;
    private static final float SHEATH_GLOW_ALPHA = 0.5f;
    private static final float BEAD_GLOW_ALPHA = 0.8f;
    private static final float RELEASE_GLOW_ALPHA = 0.6f;
    private static final float RELEASE_GLOW_SHARE = 0.6f;
    private static final float TOP_LIGHT = 0.3f;
    /** The diamond past a cast's end shows only from this device zoom: smaller, hollow and filled look alike. */
    private static final double MARK_FROM_ZOOM = 1.5;
    private static final float MARK_RADIUS = 1.6f;
    private static final float MARK_GAP = 1.4f;
    private static final float MARK_STROKE = 0.55f;
    private static final float NOTCH_WIDTH = 0.8f;
    private static final float NOTCH_STANDS_OUT = 0.9f;
    /** A phase dot's radius and its ring's stroke, in board pixels, never smaller on screen than the least. */
    private static final float DOT_RADIUS = 1.5f;
    private static final float DOT_LEAST_PIXELS = 2.2f;
    private static final float DOT_STROKE = 0.55f;
    private static final float DOT_STROKE_LEAST_PIXELS = 1f;
    private static final float DOT_GAP = 1.1f;
    static final Color NOTCH = new Color(0xFFD468);
    static final Color EDGE = new Color(0x14161a);
    private static final Color DOOM = MarkerLooks.color(MarkerLook.DOOM);
    /** The skull before a health bar its Doom will empty, as tall as this many capsules. */
    private static final float SKULL_CAPSULES = 2.2f;

    private record Look(EnemyBarLook look, int rgb, Steps steps, EnemyBarsDraw.BarMark mark) {
    }

    /** The kept picture of a Doom's skull before a bar. */
    private enum Skull {
        DOOM
    }

    /** The row of phase dots at a radius and stroke, in board pixels. */
    private record Dots(EnemyBarsDraw.PhaseDots phases, float radius, float stroke) {
    }

    /** How wide a bar is, how much of it is filled and how much of that is doomed, each in its own steps, and where it is notched. */
    private record Steps(int width, int filled, int doomed, List<Float> notches) {
    }

    private EnemyBarArt() {
    }

    /** How many of {@link #FILL_STEPS} a bar {@code fill} full shows: any fill at all shows at least one. */
    static int filledSteps(float fill) {
        if (fill <= 0f) {
            return 0;
        }
        return Math.clamp(Math.round(fill * FILL_STEPS), 1, FILL_STEPS);
    }

    static void paint(Graphics2D g2, EnemyBarsDraw bars) {
        Composite composite = g2.getComposite();
        if (bars.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(bars.alpha(), 0f, 1f)));
        }
        int widthSteps = Math.max(1, Math.round(bars.width() * WIDTH_STEPS_PER_PIXEL));
        float half = widthSteps / WIDTH_STEPS_PER_PIXEL / 2f;
        float top = bars.y();
        for (EnemyBarsDraw.Bar bar : bars.bars()) {
            float height = heightOf(bar.look());
            int filled = filledSteps(bar.fill());
            int doomed = bar.doom().kills() ? filled : Math.min(filled, filledSteps(bar.doom().share()));
            Look look = new Look(bar.look(), EnemyLooks.barColor(bar).getRGB(), new Steps(widthSteps, filled, doomed, bar.notches()),
                    bar.mark());
            float reach = reachOf(bar.look(), half);
            float middle = top + height / 2f;
            // a sheath lies right on the capsule under it
            top += bar.look() == EnemyBarLook.SHIELD ? height : height + ROW_GAP;
            Stamps.paint(g2, look, bars.x(), middle, -half - reach, -reach, half + reach + MARK_GAP + MARK_RADIUS * 2,
                    reach, g -> draw(g, look, half));
            if (bar.seal().isPresent()) {
                EnemySealArt.paint(g2, bar.seal().get(), bars.x() - half + half * 2 * bar.seal().get().at(), bars.x() + half, middle);
            }
            if (bar.look() == EnemyBarLook.HEALTH && bars.dots().count() > 0) {
                dots(g2, bars.dots(), bars.x() + half, middle);
            }
            if (bar.doom().kills()) {
                float r = CAPSULE_HEIGHT * SKULL_CAPSULES / 2;
                Stamps.paint(g2, Skull.DOOM, bars.x() - half - MARK_GAP - r, middle, r * 1.5, EnemyBarArt::skull);
            }
        }
        g2.setComposite(composite);
    }

    /**
     * A short row of dots past the health bar's end, one for each phase of the fight: filled for those it has come to,
     * a ring for those still ahead. Flat and in its own light, like the bar.
     */
    private static void dots(Graphics2D g2, EnemyBarsDraw.PhaseDots phases, float barEnd, float middle) {
        double zoom = Math.max(1e-6, g2.getTransform().getScaleX());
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
                Ellipse2D
.Float ring = new Ellipse2D.Float(i * step - r + dots.stroke() / 2, -r + dots.stroke() / 2,
                        r * 2 - dots.stroke(), r * 2 - dots.stroke());
                g.setColor(NOTCH);
                g.draw(ring);
            }
        }
    }

    private static float heightOf(EnemyBarLook look) {
        return switch (look) {
            case HEALTH -> CAPSULE_HEIGHT;
            case SHIELD -> SHEATH_HEIGHT;
            case HEIR, CAST_HEAL, CAST_WARD, CAST_BOON, CAST_SUMMON, CAST_SHOVE, CAST_REWIND, CAST_HEX, CAST_FROST, CAST_RELEASED,
                 CAST_BROKEN -> THREAD_HEIGHT;
        };
    }

    /** How far round a bar its picture reaches: a cast's release glows wide. */
    private static float reachOf(EnemyBarLook look, float half) {
        return look == EnemyBarLook.CAST_RELEASED ? half * RELEASE_GLOW_SHARE * 2 : CAPSULE_HEIGHT * 3;
    }

    private static void draw(Graphics2D g, Look look, float half) {
        float fill = look.steps().filled() / (float) FILL_STEPS;
        Color color = new Color(look.rgb(), true);
        switch (look.look()) {
            case HEALTH -> {
                capsule(g, half, fill, color);
                doomed(g, half, fill, look.steps().doomed() / (float) FILL_STEPS);
                look.steps().notches().forEach(at -> notch(g, -half + half * 2 * at, CAPSULE_HEIGHT));
            }
            case SHIELD -> sheath(g, half, fill, color);
            case HEIR -> {
                thread(g, look, half, fill, color);
                look.steps().notches().forEach(at -> notch(g, -half + half * 2 * at, THREAD_HEIGHT));
            }
            case CAST_HEAL, CAST_WARD, CAST_BOON, CAST_SUMMON, CAST_SHOVE, CAST_REWIND, CAST_HEX, CAST_FROST, CAST_RELEASED,
                 CAST_BROKEN -> thread(g, look, half, fill, color);
        }
    }

    private static void capsule(Graphics2D g, float half, float fill, Color color) {
        float h = CAPSULE_HEIGHT;
        g.setColor(ColorAlpha.withAlpha(Color.BLACK, Math.round(255 * SHADOW_ALPHA)));
        g.fill(pill(-half - SHADOW_SPREAD, -h / 2 - SHADOW_SPREAD + SHADOW_DROP, half * 2 + SHADOW_SPREAD * 2,
                h + SHADOW_SPREAD * 2));
        g.setColor(ColorAlpha.withAlpha(EnemyLooks.barGroove(), Math.round(255 * GROOVE_ALPHA)));
        g.fill(pill(-half, -h / 2, half * 2, h));
        g.setColor(color);
        g.fill(pill(-half, -h / 2, half * 2 * fill, h));
        g.setColor(BeingPainter.mix(color, Color.WHITE, TOP_LIGHT));
        g.fill(pill(-half + h * 0.3f, -h / 2 + h * 0.1f, Math.max(0f, half * 2 * fill - h * 0.6f), h * 0.3f));
    }

    /** The Doom's skull, flat in its colour on a dark edge, centred on the origin. */
    private static void skull(Graphics2D g) {
        float r = CAPSULE_HEIGHT * SKULL_CAPSULES / 2;
        Shape skull = GlyphShapes.skullShape(r);
        g.setColor(EDGE);
        g.setStroke(new BasicStroke(r * 0.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(skull);
        g.setColor(DOOM);
        g.fill(skull);
    }

    /** The end of the capsule's fill a Doom will take, in the Doom's colour. */
    private static void doomed(Graphics2D g, float half, float fill, float doomed) {
        if (doomed <= 0f) {
            return;
        }
        float h = CAPSULE_HEIGHT;
        Shape filled = pill(-half, -h / 2, half * 2 * fill, h);
        Shape clip = g.getClip();
        g.clip(new Rectangle2D.Float(-half + half * 2 * (fill - doomed), -h, half * 2 * doomed, h * 2));
        g.setColor(DOOM);
        g.fill(filled);
        g.setClip(clip);
    }

    /** A cut right through the capsule, its ends standing out of it, so it reads over the fill and the groove alike. */
    private static void notch(Graphics2D g, float x, float height) {
        double pixel = 1 / Math.max(1e-6, g.getTransform().getScaleX());
        float wide = (float) Math.max(NOTCH_WIDTH, pixel);
        float tall = height + NOTCH_STANDS_OUT * 2;
        g.setColor(EDGE);
        g.fill(new Rectangle2D.Float(x - wide, -tall / 2, wide * 2, tall));
        g.setColor(NOTCH);
        g.fill(new Rectangle2D.Float(x - wide / 2, -tall / 2, wide, tall));
    }

    private static void sheath(Graphics2D g, float half, float fill, Color color) {
        float h = SHEATH_HEIGHT;
        float end = -half + half * 2 * fill;
        Glows.paint(g, end, 0, h * 2.4, color, SHEATH_GLOW_ALPHA);
        g.setColor(ColorAlpha.withAlpha(color, Math.round(255 * SHEATH_ALPHA)));
        g.fill(pill(-half, -h / 2, half * 2 * fill, h));
    }

    private static void thread(Graphics2D g, Look look, float half, float fill, Color color) {
        double zoom = Math.max(1e-6, g.getTransform().getScaleX());
        float t = (float) Math.max(THREAD_LEAST_PIXELS / zoom, THREAD_HEIGHT);
        boolean released = look.look() == EnemyBarLook.CAST_RELEASED;
        Color ink = released ? Color.WHITE : color;
        g.setColor(ColorAlpha.withAlpha(Color.BLACK, Math.round(255 * SHADOW_ALPHA)));
        g.fill(pill(-half - 0.4f, -t / 2 - 0.4f + SHADOW_DROP * 0.5f, half * 2 + 0.8f, t + 0.8f));
        g.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * THREAD_TRACK_ALPHA)));
        g.fill(pill(-half, -t / 2, half * 2, t));
        g.setColor(ink);
        g.fill(pill(-half, -t / 2, half * 2 * fill, t));
        if (released) {
            Glows.paint(g, 0, 0, half * RELEASE_GLOW_SHARE * 2, Color.WHITE, RELEASE_GLOW_ALPHA);
        } else if (look.look() != EnemyBarLook.CAST_BROKEN) {
            Glows.paint(g, -half + half * 2 * fill, 0, CAPSULE_HEIGHT * 2.2, color, BEAD_GLOW_ALPHA);
        }
        if (look.mark() != EnemyBarsDraw.BarMark.NONE && zoom >= MARK_FROM_ZOOM) {
            mark(g, look.mark(), half + MARK_GAP + MARK_RADIUS, ink);
        }
    }

    /** A diamond past the thread's end: hollow while the caster walks as it casts, filled while it stands. */
    private static void mark(Graphics2D g, EnemyBarsDraw.BarMark mark, float x, Color ink) {
        float r = MARK_RADIUS;
        Path2D.Float diamond = new Path2D.Float();
        diamond.moveTo(x, -r);
        diamond.lineTo(x + r * 0.75f, 0);
        diamond.lineTo(x, r);
        diamond.lineTo(x - r * 0.75f, 0);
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

    private static RoundRectangle2D.Float pill(float x, float y, float w, float h) {
        return new RoundRectangle2D.Float(x, y, w, h, h, h);
    }

}
