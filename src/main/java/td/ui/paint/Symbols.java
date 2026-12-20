package td.ui.paint;

import td.ui.render.MarkerLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/**
 * Symbols for the player rather than things on the board: drawn flat, facing the viewer, never through the board's
 * camera angle and never under the level's light, in one fixed light of their own (lighter above, a crisp dark edge, a
 * small soft shadow under it). Each is drawn in a unit box ({@code -0.5..0.5}) scaled to its height and kept as a
 * picture per look and height; how strong it shows is the composite's, set here, so a sign that fades or dims walks no
 * new pictures and is never painted under a fading composite.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class Symbols {

    /** The fixed light's edge: every symbol's outline leans toward it. */
    public static final Color EDGE = new Color(0x14161a);
    /** The crown's jewel, the warm halo round the upgrade arrow, a char's ember and the strike through a silence. */
    private static final Color JEWEL = new Color(0xe0503c);
    private static final Color WARM = new Color(0xf2c660);
    private static final Color EMBER = new Color(0xe0682a);
    private static final Color STRIKE = new Color(0xff6a5a);
    /** What the unfilled part of a stacking sign leans toward: its hue only a trace, so the filled part stands out. */
    private static final Color EMPTY = new Color(0x111214);

    /** Heights are kept in quarters of a board pixel. */
    private static final float HEIGHT_STEPS = 4f;
    private static final float SHADOW_ALPHA = 0.32f;
    private static final double SHADOW_X = 0.03;
    private static final double SHADOW_Y = 0.06;
    private static final float EDGE_WIDTH = 0.07f;
    private static final float SIGN_EDGE_WIDTH = 0.09f;
    private static final float LIGHTER_ABOVE = 0.32f;
    private static final float DARKER_BELOW = 0.22f;
    private static final float EDGE_LEAN = 0.75f;
    private static final float SIGN_EDGE_LEAN = 0.8f;
    private static final float EMPTY_LEAN = 0.82f;
    /** The halo round a symbol, as far as its height; a symbol's picture must hold it. */
    private static final float HALO_REACH = 1.0f;
    private static final float CAP_HALO_ALPHA = 0.5f;
    private static final float COIN_GLINT_REACH = 0.5f;
    private static final float COIN_GLINT_OFFSET = 0.15f;
    private static final float COIN_GLINT_ALPHA = 0.7f;
    /** The skull's drawn lines (its teeth, its crown's band) against its height, as the pictogram draws them. */
    private static final float BOSS_SKULL_LINE = 1.75f / Pictogram.UNIT;
    /** A digit's crisp dark edge, each side of its stroke, as a share of its height. */
    private static final float DIGIT_EDGE = 0.08f;
    // Below this the transform is not a zoom the board shows; a guard against dividing by nothing.
    private static final double LEAST_ZOOM = 1e-3;
    /** The most strength a stacking sign shows: full, edged white, glowing. */
    public static final int CAPPED = 4;

    private enum Kind {
        RANK,
        BEAD,
        DOT,
        SILENCED,
        RUNE_COUNT,
        PLUS,
        ARROW,
        COIN,
        BELL,
        SIGN,
        DIGIT,
        LETTER
    }

    /** {@code role} is the sign's look, or the colour's RGB where a symbol takes its colour from its caller. */
    private record Look(Kind kind, Object role, int detail, int heightSteps) {
    }

    private Symbols() {
    }

    /**
     * A solid part of a symbol in its unit box: its small shadow, a fill lighter above, a crisp dark edge, in the
     * symbols' fixed light.
     */
    public static void solid(Graphics2D u, Shape shape, Color base) {
        Rectangle2D box = shape.getBounds2D();
        u.setColor(ColorAlpha.withAlpha(Color.BLACK, Math.round(255 * SHADOW_ALPHA)));
        u.fill(AffineTransform.getTranslateInstance(SHADOW_X, SHADOW_Y).createTransformedShape(shape));
        u.setPaint(new GradientPaint(0, (float) box.getMinY(), Tones.toward(base, Color.WHITE, LIGHTER_ABOVE), 0,
                (float) box.getMaxY(), Tones.toward(base, Color.BLACK, DARKER_BELOW)));
        u.fill(shape);
        u.setStroke(new BasicStroke(EDGE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        u.setColor(ColorAlpha.withAlpha(Tones.toward(base, EDGE, EDGE_LEAN), 242));
        u.draw(shape);
    }

    /**
     * The rank over a head, {@code h} pixels tall, in {@code metal}: one chevron, two, a star, a crown with its jewel,
     * and past them a Boss's horned skull.
     */
    public static void rank(Graphics2D g2, int rank, Color metal, float x, float y, float h) {
        paintKept(g2, new Look(Kind.RANK, metal.getRGB(), rank, steps(h)), x, y, h, 1f, u -> {
            switch (rank) {
                case 1, 2 -> {
                    for (int i = 0; i < rank; i++) {
                        double top = (rank == 1 ? -0.18 : -0.38) + i * 0.4;
                        solid(u, poly(-0.5, top + 0.3, 0, top, 0.5, top + 0.3, 0.5, top + 0.54, 0, top + 0.24, -0.5, top + 0.54),
                                metal);
                    }
                }
                case 3 -> solid(u, star(0.04, 0.55, 0.24, 5), metal);
                case 4 -> {
                    solid(u, poly(-0.55, 0.38, -0.6, -0.32, -0.27, 0.02, 0, -0.48, 0.27, 0.02, 0.6, -0.32, 0.55, 0.38), metal);
                    solid(u, disc(0, 0.16, 0.12), JEWEL);
                }
                default -> bossSkull(u, metal);
            }
        });
    }

    /**
     * The horned skull with a small crown that a Boss round wears in the Waves panel, flat in the symbols' light and
     * without the panel's glow, since a glow round an enemy means a hex.
     */
    private static void bossSkull(Graphics2D u, Color color) {
        Pictogram skull = PictogramCatalogue.of(StatusPictograms.SKULL_BOSS).orElseThrow();
        AffineTransform toUnit = AffineTransform.getScaleInstance(1 / Pictogram.UNIT, 1 / Pictogram.UNIT);
        toUnit.translate(-Pictogram.UNIT / 2, -Pictogram.UNIT / 2);
        Area head = new Area();
        for (Pictogram.Layer layer : skull.layers()) {
            if (layer.op() == Pictogram.Op.FILL) {
                head.add(new Area(toUnit.createTransformedShape(layer.shape())));
            }
        }
        solid(u, head, color);
        for (Pictogram.Layer layer : skull.layers()) {
            Shape shape = toUnit.createTransformedShape(layer.shape());
            switch (layer.op()) {
                case KNOCK_OUT -> {
                    u.setColor(EDGE);
                    u.fill(shape);
                }
                case KNOCK_OUT_STROKE -> line(u, shape, EDGE, BOSS_SKULL_LINE);
                case FILL, EVEN_ODD, STROKE, THIN, DIM -> {
                }
            }
        }
    }

    /**
     * A plain bead of a sign, {@code h} pixels across, in its colour and one of a few shapes, so signs of near hues are
     * told apart without it; a char's has its ember inside.
     */
    public static void bead(Graphics2D g2, MarkerLook look, float x, float y, float h, float alpha) {
        paintKept(g2, new Look(Kind.BEAD, look, 0, steps(h)), x, y, h, alpha, u -> {
            solid(u, SignShapes.beadOf(look), MarkerLooks.color(look));
            if (look == MarkerLook.SCORCHED) {
                u.setColor(EMBER);
                u.fill(disc(0, 0, 0.32));
            }
        });
    }

    /** A plain dot of {@code color}, {@code h} pixels across: there is more than is shown. */
    public static void dot(Graphics2D g2, Color color, float x, float y, float h, float alpha) {
        paintKept(g2, new Look(Kind.DOT, color.getRGB(), 0, steps(h)), x, y, h, alpha, u -> solid(u, disc(0, 0, 0.5), color));
    }

    /** The silenced mark over a head, {@code h} pixels tall: a speech bubble of {@code color} struck through. */
    public static void silenced(Graphics2D g2, Color color, float x, float y, float h, float alpha) {
        paintKept(g2, new Look(Kind.SILENCED, color.getRGB(), 0, steps(h)), x, y, h, alpha, u -> {
            Area bubble = new Area(new RoundRectangle2D.Double(-0.5, -0.42, 1, 0.68, 0.5, 0.5));
            bubble.add(new Area(poly(-0.22, 0.2, -0.32, 0.48, 0.02, 0.24)));
            solid(u, bubble, Tones.toward(color, Color.WHITE, 0.45f));
            u.setColor(Tones.toward(color, EDGE, 0.5f));
            for (int i = 0; i < 3; i++) {
                u.fill(disc(-0.22 + i * 0.22, -0.08, 0.06));
            }
            Line2D strike = new Line2D.Double(-0.55, 0.38, 0.55, -0.5);
            line(u, strike, EDGE, 0.2f);
            line(u, strike, STRIKE, 0.1f);
        });
    }

    /**
     * A rune's count in {@code color}, {@code h} pixels tall: a ring cut into {@code parts} segments round a rune's
     * stroke, the first {@code filled} of them solid from the top clockwise, the rest a faint outline.
     */
    public static void runeCount(Graphics2D g2, Color color, int parts, int filled, float x, float y, float h,
            float alpha) {
        paintKept(g2, new Look(Kind.RUNE_COUNT, color.getRGB(), parts * 64 + filled, steps(h)), x, y, h, alpha, u -> {
            double gap = 360.0 / parts * 0.22;
            for (int i = 0; i < parts; i++) {
                Area part = new Area(new Arc2D.Double(-0.5, -0.5, 1, 1, 90 - i * 360.0 / parts - gap / 2,
                        -(360.0 / parts - gap), Arc2D.PIE));
                part.subtract(new Area(disc(0, 0, 0.3)));
                if (i < filled) {
                    solid(u, part, color);
                } else {
                    u.setColor(ColorAlpha.withAlpha(Tones.toward(color, EDGE, 0.4f), 150));
                    u.setStroke(new BasicStroke(EDGE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    u.draw(part);
                }
            }
            line(u, new Line2D.Double(0, -0.16, 0, 0.16), Tones.toward(color, Color.WHITE, 0.45f), 0.1f);
        });
    }

    /** A plus sign of {@code color}, {@code h} pixels tall: what rises off a healing body. */
    public static void plus(Graphics2D g2, Color color, float x, float y, float h, float alpha) {
        paintKept(g2, new Look(Kind.PLUS, color.getRGB(), 0, steps(h)), x, y, h, alpha, u -> {
            Area plus = new Area(new RoundRectangle2D.Double(-0.16, -0.5, 0.32, 1, 0.14, 0.14));
            plus.add(new Area(new RoundRectangle2D.Double(-0.5, -0.16, 1, 0.32, 0.14, 0.14)));
            solid(u, plus, color);
        });
    }

    /** The upgrade arrow of {@code color}, {@code h} pixels tall. Its bob is the caller's. */
    public static void arrow(Graphics2D g2, Color color, float x, float y, float h) {
        paintKept(g2, new Look(Kind.ARROW, color.getRGB(), 0, steps(h)), x, y, h, 1f, u -> {
            solid(u, poly(0, -0.5, 0.45, -0.02, 0.17, -0.02, 0.17, 0.5, -0.17, 0.5, -0.17, -0.02, -0.45, -0.02), color);
        });
    }

    /** The refund coin of {@code color}, {@code h} pixels across, and its white glint at {@code glint} of its strength. */
    public static void coin(Graphics2D g2, Color color, float x, float y, float h, float glint) {
        paintKept(g2, new Look(Kind.COIN, color.getRGB(), 0, steps(h)), x, y, h, 1f, u -> {
            solid(u, disc(0, 0, 0.5), color);
            Color stamped = Tones.toward(color, EDGE, 0.5f);
            u.setColor(ColorAlpha.withAlpha(stamped, 230));
            u.setStroke(new BasicStroke(0.08f));
            u.draw(disc(0, 0, 0.32));
            line(u, new Line2D.Double(0, -0.18, 0, 0.18), stamped, 0.1f);
        });
        if (glint > 0f) {
            Glows.paint(g2, x - h * COIN_GLINT_OFFSET, y - h * COIN_GLINT_OFFSET, h * COIN_GLINT_REACH, Color.WHITE,
                    COIN_GLINT_ALPHA * glint);
        }
    }

    /** A bell of {@code color}, {@code h} pixels tall, solid in the symbols' fixed light: an alarm that sounds. */
    public static void bell(Graphics2D g2, Color color, float x, float y, float h) {
        paintKept(g2, new Look(Kind.BELL, color.getRGB(), 0, steps(h)), x, y, h, 1f,
                u -> solid(u, SignShapes.bell(), color));
    }

    /**
     * One sign of {@code look}, {@code h} pixels tall: one bold silhouette in its colour, with no detail finer than its
     * edge. A stacking sign fills from below a quarter a step of {@code strength} over its own colour dimmed, and at
     * {@link #CAPPED} is full, edged white and glows; {@code strength} 0 is a sign that does not stack, shown full.
     */
    public static void sign(Graphics2D g2, MarkerLook look, int strength, float x, float y, float h, float alpha) {
        int step = Math.clamp(strength, 0, CAPPED);
        paintKept(g2, new Look(Kind.SIGN, look, step, steps(h)), x, y, h, alpha, u -> drawSign(u, look, step));
    }

    private static void drawSign(Graphics2D u, MarkerLook look, int strength) {
        Color color = MarkerLooks.color(look);
        boolean capped = strength == CAPPED;
        if (capped) {
            halo(u, HALO_REACH, color, CAP_HALO_ALPHA);
        }
        double fill = strength == 0 ? 1 : strength / (double) CAPPED;
        Shape shape = SignShapes.of(look);
        Rectangle2D box = shape.getBounds2D();
        u.setColor(ColorAlpha.withAlpha(Color.BLACK, Math.round(255 * SHADOW_ALPHA)));
        u.fill(AffineTransform.getTranslateInstance(SHADOW_X, SHADOW_Y).createTransformedShape(shape));
        u.setColor(Tones.toward(color, EMPTY, EMPTY_LEAN));
        u.fill(shape);
        Area full = new Area(shape);
        double level = box.getMaxY() - box.getHeight() * fill;
        full.intersect(new Area(new Rectangle2D.Double(box.getMinX() - 1, level, box.getWidth() + 2, 2)));
        // the filled part bright from top to bottom, so even a quarter of it reads against the dark rest
        u.setPaint(new GradientPaint(0, (float) box.getMinY(), Tones.toward(color, Color.WHITE, capped ? 0.6f : 0.45f), 0,
                (float) box.getMaxY(), Tones.toward(color, Color.WHITE, 0.12f)));
        u.fill(full);
        u.setStroke(new BasicStroke(SIGN_EDGE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        u.setColor(capped ? ColorAlpha.withAlpha(Color.WHITE, 242)
                : ColorAlpha.withAlpha(Tones.toward(color, EDGE, SIGN_EDGE_LEAN), 242));
        u.draw(shape);
        if (look == MarkerLook.SCORCHED) {
            // char alone is too dark to find on a dark floor: an ember just inside its edge
            Shape clip = u.getClip();
            u.clip(shape);
            line(u, shape, EMBER, 0.12f);
            u.setClip(clip);
        }
    }

    /**
     * One of the game's own digits, {@code h} pixels tall and centred on {@code x, y}, in {@code color}: a stroke lighter
     * above, with a crisp dark edge; {@code heavy} for a crit's.
     */
    public static void digit(Graphics2D g2, int digit, Color color, boolean heavy, float x, float y, float h,
            float alpha) {
        paintKept(g2, new Look(Kind.DIGIT, color.getRGB(), digit * 2 + (heavy ? 1 : 0), steps(h)), x, y, h, alpha,
                u -> drawStrokes(u, DigitShapes.skeleton(digit), color, heavy));
    }

    /** One of the game's own capitals, drawn as its digits are: {@link #digit} says how. */
    public static void letter(Graphics2D g2, char letter, Color color, boolean heavy, float x, float y, float h,
            float alpha) {
        paintKept(g2, new Look(Kind.LETTER, color.getRGB(), letter * 2 + (heavy ? 1 : 0), steps(h)), x, y, h, alpha,
                u -> drawStrokes(u, DigitShapes.letter(letter), color, heavy));
    }

    private static void drawStrokes(Graphics2D u, Shape skeleton, Color color, boolean heavy) {
        float weight = heavy ? DigitShapes.HEAVY_WEIGHT : DigitShapes.WEIGHT;
        u.setColor(EDGE);
        u.fill(new BasicStroke(weight + 2 * DIGIT_EDGE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                .createStrokedShape(skeleton));
        Shape body = new BasicStroke(weight, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(skeleton);
        Rectangle2D box = body.getBounds2D();
        u.setPaint(new GradientPaint(0, (float) box.getMinY(), Tones.toward(color, Color.WHITE, LIGHTER_ABOVE), 0,
                (float) box.getMaxY(), Tones.toward(color, Color.BLACK, DARKER_BELOW)));
        u.fill(body);
    }

    /** How many device pixels a board pixel is under {@code g2}'s transform: the zoom a symbol's least size is read at. */
    public static double zoomOf(Graphics2D g2) {
        return Math.max(LEAST_ZOOM, g2.getTransform().getScaleX());
    }

    /**
     * Places the kept picture of {@code look}, drawing it first in its unit box {@code h} pixels tall when it is new.
     * {@code alpha} is its own strength: the composite is set here, not multiplied.
     */
    private static void paintKept(Graphics2D g2, Look look, float x, float y, float h, float alpha,
            Consumer<Graphics2D> unit) {
        if (alpha <= 0f || h <= 0f) {
            return;
        }
        float kept = look.heightSteps() / HEIGHT_STEPS;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, look, x, y, kept * HALO_REACH + 1, g -> {
            g.scale(kept, kept);
            unit.accept(g);
        });
        g2.setComposite(composite);
    }

    private static int steps(float h) {
        return Math.max(1, Math.round(h * HEIGHT_STEPS));
    }

    private static void halo(Graphics2D u, float reach, Color color, float alpha) {
        u.setPaint(new RadialGradientPaint(0f, 0f, reach, new float[] {0f, 0.4f, 1f},
                new Color[] {ColorAlpha.withAlpha(color, Math.round(255 * alpha)),
                        ColorAlpha.withAlpha(color, Math.round(255 * alpha * 0.45f)), ColorAlpha.withAlpha(color, 0)}));
        u.fill(disc(0, 0, reach));
    }

    private static void line(Graphics2D u, Shape shape, Color color, float width) {
        u.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        u.setColor(color);
        u.draw(shape);
    }

    static Path2D.Double poly(double... xy) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            path.lineTo(xy[i], xy[i + 1]);
        }
        path.closePath();
        return path;
    }

    static Ellipse2D.Double disc(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    static Path2D.Double star(double y, double outer, double inner, int points) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double r = i % 2 == 0 ? outer : inner;
            double a = -Math.PI / 2 + i * Math.PI / points;
            if (i == 0) {
                path.moveTo(Math.cos(a) * r, y + Math.sin(a) * r);
            } else {
                path.lineTo(Math.cos(a) * r, y + Math.sin(a) * r);
            }
        }
        path.closePath();
        return path;
    }
}
