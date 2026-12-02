package td.ui.enemy;

import td.ui.being.*;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's signals: flat and upright where a signal must read at 1x, but in the painted
 * hand: no dark boxes, no hard outlines, hairlines over a faint halo, small lit tokens. Lab code.
 */
final class SignalConcepts {

    static final Color HEALTH = new Color(0xece6da);
    static final Color LOST = new Color(0x8a4a42);
    static final Color SHIELD = new Color(0xe8dc8a);

    private SignalConcepts() {
    }

    /**
     * The bars over an enemy at ({@code x}, {@code y}): health a slim capsule whose lost part is a faint groove, a shield a
     * pale sheath laid over it, a cast a thread under it in the cast's colour with a bead at its end.
     */
    static void bars(Graphics2D g, double x, double y, double cell, double health, double shield, double cast, Color castColor) {
        double w = Math.max(20, 0.62 * cell);
        double h = Math.max(2.4, 0.05 * cell);
        double left = x - w / 2;
        g.setColor(alpha(Color.BLACK, 0.28));
        g.fill(new RoundRectangle2D.Double(left - 1, y - 1, w + 2, h + 2, h + 2, h + 2));
        g.setColor(alpha(LOST, 0.55));
        g.fill(new RoundRectangle2D.Double(left, y, w, h, h, h));
        g.setColor(HEALTH);
        g.fill(new RoundRectangle2D.Double(left, y, w * health, h, h, h));
        if (shield > 0) {
            // a sliver of shield still fills a little of the bar, as today's, so a nearly broken shield is seen
            double shown = Math.max(shield, 0.08);
            g.setColor(alpha(SHIELD, 0.9));
            g.fill(new RoundRectangle2D.Double(left, y - h * 0.55, w * shown, h * 0.55, h * 0.55, h * 0.55));
            EffectConcepts.glow(g, left + w * shown, y - h * 0.3, h * 2, SHIELD, 0.5);
        }
        if (cast > 0) {
            castBar(g, left, y + h + Math.max(2, h * 0.9), w, h, cast, castColor, Cast.WALKING, cell);
        }
    }

    /** How a cast stands: winding up as it walks or standing focused, just released, or broken. */
    enum Cast {
        WALKING, FOCUSED, RELEASED, BROKEN
    }

    /**
     * The cast thread under the bars: its wind-up in the cast's colour with a bead at its end; past its end a diamond,
     * hollow while the caster walks as it casts and filled while it stands; white for a moment on release; drained grey
     * when the cast is broken. The thread is never under about two pixels, and the diamond shows only from 1.5x: at
     * play size it is too small to tell hollow from filled and only crowds the bar.
     */
    static void castBar(Graphics2D g, double left, double cy, double w, double h, double share, Color castColor, Cast state,
            double cell) {
        double t = Math.max(2.1, h * 0.6);
        Color c = switch (state) {
            case RELEASED -> Color.WHITE;
            case BROKEN -> new Color(0x8a8c90);
            default -> castColor;
        };
        g.setColor(alpha(Color.BLACK, 0.3));
        g.fill(new RoundRectangle2D.Double(left - 0.5, cy - 0.5, w + 1, t + 1, t, t));
        g.setColor(alpha(c, 0.25));
        g.fill(new RoundRectangle2D.Double(left, cy, w, t, t, t));
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(left, cy, w * share, t, t, t));
        if (state == Cast.RELEASED) {
            EffectConcepts.glow(g, left + w / 2, cy + t / 2, w * 0.6, Color.WHITE, 0.6);
        } else if (state != Cast.BROKEN) {
            EffectConcepts.glow(g, left + w * share, cy + t / 2, h * 2.2, castColor, 0.8);
        }
        if (cell < 1.5 * EffectConceptSheets.CELL) {
            return;
        }
        double d = Math.max(2.6, h * 1.1);
        double dx = left + w + d * 1.1;
        double dy = cy + t / 2;
        Path2D.Double diamond = new Path2D.Double();
        diamond.moveTo(dx, dy - d);
        diamond.lineTo(dx + d * 0.75, dy);
        diamond.lineTo(dx, dy + d);
        diamond.lineTo(dx - d * 0.75, dy);
        diamond.closePath();
        g.setColor(alpha(Color.BLACK, 0.4));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(diamond);
        g.setColor(c);
        if (state == Cast.WALKING) {
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(diamond);
        } else {
            g.fill(diamond);
        }
    }

    /** The rank over the head as a symbol: flat, facing the viewer, in the fixed light. */
    static void rank(Graphics2D g, int rank, double x, double y, double h) {
        SymbolConcepts.rank(g, rank, x, y, h);
    }

    /** An affix pip as a symbol: a coin of the affix colour, its mark on it, a dot per tier. */
    static void pip(Graphics2D g, double x, double y, double r, Color c, int tier) {
        SymbolConcepts.pip(g, x, y, r * 2, c, tier);
    }

    /** The selection under an enemy: a hairline ring at its feet over a faint halo, a soft light under it. */
    static void selectEnemy(Graphics2D g, double x, double y, double cell) {
        EffectConcepts.glow(g, x, y, 0.45 * cell, Color.WHITE, 0.18);
        g.setStroke(new BasicStroke((float) Math.max(3, 0.06 * cell)));
        g.setColor(alpha(Color.WHITE, 0.15));
        g.draw(new Ellipse2D.Double(x - 0.38 * cell, y - 0.2 * cell, 0.76 * cell, 0.4 * cell));
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(alpha(Color.WHITE, 0.9));
        g.draw(new Ellipse2D.Double(x - 0.38 * cell, y - 0.2 * cell, 0.76 * cell, 0.4 * cell));
    }

    /** A selected tower: its footing softly lit, its reach a hairline in its own colour, its dead zone a darker field. */
    static void selectTower(Graphics2D g, double x, double y, double cell, Color identity, double range, double dead) {
        EffectConcepts.glow(g, x, y, 0.75 * cell, mix(identity, Color.WHITE, 0.5), 0.3);
        if (dead > 0) {
            g.setColor(alpha(new Color(0x0a0c10), 0.22));
            g.fill(new Ellipse2D.Double(x - dead * cell, y - dead * cell, dead * 2 * cell, dead * 2 * cell));
            EffectConcepts.ring(g, x, y, dead * cell, mix(identity, Color.BLACK, 0.2), 0.35);
        }
        EffectConcepts.ring(g, x, y, range * cell, mix(identity, Color.WHITE, 0.25), 0.95);
    }

    /** The upgrade arrow over the tower, a symbol. */
    static void upgradeArrow(Graphics2D g, double x, double y, double h, double t) {
        SymbolConcepts.arrow(g, x, y, h, t);
    }

    /** A dash of the dim trail that traces the whole course of a lane, flat on it. */
    static void dash(Graphics2D g, double x, double y, double size, double heading, Color lane, double a) {
        java.awt.geom.AffineTransform before = g.getTransform();
        g.translate(x, y);
        g.rotate(heading);
        g.setColor(alpha(lane, a));
        g.fill(new RoundRectangle2D.Double(-size * 0.5, -size * 0.12, size, size * 0.24, size * 0.24, size * 0.24));
        g.setTransform(before);
    }

    /** A path chevron flat on the lane: a soft arrowhead of the lane's colour. */
    static void chevron(Graphics2D g, double x, double y, double size, double heading, Color lane, double a) {
        Path2D.Double head = new Path2D.Double();
        head.moveTo(-size * 0.5, -size * 0.6);
        head.lineTo(size * 0.45, 0);
        head.lineTo(-size * 0.5, size * 0.6);
        head.lineTo(-size * 0.2, 0);
        head.closePath();
        java.awt.geom.AffineTransform before = g.getTransform();
        g.translate(x, y);
        g.rotate(heading);
        g.setColor(alpha(lane, a));
        g.fill(head);
        g.setTransform(before);
    }

    /** Where a tower may go: green to build, amber on a free cell the credits don't cover yet, red where nothing builds. */
    enum Placing {
        BUILD, SHORT, BLOCKED
    }

    /**
     * The placement ghost: the tower see-through on its cell, its footing lit green, amber or red, its reach a hairline
     * on every cell it hovers (so a blocked cell still shows what a tower there would reach).
     */
    static void ghost(Graphics2D g, Being tower, double x, double y, double cell, SceneLight light, Placing placing, double range) {
        Color tone = switch (placing) {
            case BUILD -> new Color(0x9cff8a);
            case SHORT -> new Color(0xffb44a);
            case BLOCKED -> new Color(0xff6a5a);
        };
        EffectConcepts.glow(g, x, y, 0.6 * cell, tone, 0.3);
        g.setColor(alpha(tone, 0.14));
        g.fill(new RoundRectangle2D.Double(x - cell / 2, y - cell / 2, cell, cell, cell * 0.25, cell * 0.25));
        java.awt.geom.AffineTransform before = g.getTransform();
        java.awt.Composite was = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
        g.translate(x, y);
        BeingPainter.paint(g, tower, 0, cell, light, 11);
        g.setComposite(was);
        g.setTransform(before);
        EffectConcepts.ring(g, x, y, range * cell, tone, placing == Placing.BLOCKED ? 0.35 : 0.6);
    }

    /** The guides along the hovered cell's row and column, across the board, faint. */
    static void guides(Graphics2D g, double x, double y, double cell, double left, double top, double right, double bottom) {
        g.setStroke(new BasicStroke(1f));
        for (int side = -1; side <= 1; side += 2) {
            g.setColor(alpha(Color.WHITE, 0.12));
            g.draw(new java.awt.geom.Line2D.Double(left, y + side * cell / 2, right, y + side * cell / 2));
            g.draw(new java.awt.geom.Line2D.Double(x + side * cell / 2, top, x + side * cell / 2, bottom));
        }
    }

    /** The refund mark at the tower's foot, a symbol. */
    static void refund(Graphics2D g, double x, double y, double h, double t) {
        SymbolConcepts.coin(g, x, y, h, t);
    }

    /** The colour of what the enemies do against towers: the HEX cast family's, a jam's, a blinding's. */
    static final Color DISRUPTION = new Color(235, 90, 200);

    /** How far the jam's glow may reach from the tower's middle, in cells: about 1.3 times its footing. */
    private static final double JAM_REACH = 0.55;
    private static final Color LAMP_FLARE = new Color(0xfff4dc);

    /**
     * A tower jammed {@code strength} hard (0 to 1), in the hex aura's grammar: a soft glow of the disruption colour
     * hugging the tower's outline, wider and more solid the harder it is jammed, breathing slowly, never further from its
     * middle {@code cx} than about 1.3 times its footing; its lamp guttering ({@link #gutter}); one small pale spark.
     * {@code outline} is in board pixels.
     */
    static void jammed(Graphics2D g, java.awt.Shape outline, double cx, double cell, double strength, double flare, double t) {
        double breath = 0.85 + 0.15 * Math.sin(t * 2.1);
        java.awt.geom.Rectangle2D box = outline.getBounds2D();
        // faded out sideways past about 1.3 times the footing, so a long barrel never drags the glow along it
        java.awt.Paint mask = new java.awt.LinearGradientPaint((float) (cx - JAM_REACH * cell), 0f,
                (float) (cx + JAM_REACH * cell), 0f, new float[] {0f, 0.25f, 0.75f, 1f},
                new Color[] {alpha(Color.BLACK, 0), Color.BLACK, Color.BLACK, alpha(Color.BLACK, 0)});
        SignConcepts.halo(g, outline, cell, DISRUPTION, 0.2 + 0.18 * strength, (0.25 + 0.55 * strength) * breath, mask);
        gutter(g, outline, cell, flare);
        double flick = (t * 0.9) % 1;
        double px = box.getMinX() + box.getWidth() * (0.25 + 0.5 * ((Math.floor(t * 0.9) * 0.618) % 1));
        double py = box.getMinY() + box.getHeight() * 0.18;
        ShotConcepts.lightning(g, px, py, px + 0.07 * cell, py + 0.035 * cell, mix(DISRUPTION, Color.WHITE, 0.65),
                Math.max(0.8, 0.008 * cell), 40 + (long) (t * 0.9), 0.7 * (1 - flick));
    }

    /** How far through a flare a guttering lamp is at {@code t}: mostly dim (0), a short flare now and then (to 1). */
    static double flare(double t) {
        double phase = (t * 0.8) % 1;
        return phase > 0.78 ? Math.sin((phase - 0.78) / 0.22 * Math.PI) : 0;
    }

    /**
     * A tower whose lamp gutters, jammed or blinded: dimmed whole while the lamp is low, then a short flare of light at
     * its head. Lab stand-in: the tower lab's own lamps don't gutter yet.
     */
    static void gutter(Graphics2D g, java.awt.Shape outline, double cell, double flare) {
        java.awt.geom.Rectangle2D box = outline.getBounds2D();
        g.setColor(alpha(new Color(0x0c0e14), 0.3 * (1 - flare)));
        g.fill(outline);
        if (flare > 0) {
            double x = box.getCenterX();
            double y = box.getMinY() + box.getHeight() * 0.22;
            EffectConcepts.glow(g, x, y, 0.26 * cell, LAMP_FLARE, 0.85 * flare);
            g.setColor(alpha(Color.WHITE, flare));
            double r = Math.max(1.5, 0.05 * cell);
            g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        }
    }

    /** A jammed tower's pose: its lamp guttering, low and unsteady, and its head sagging where it has one. */
    static TowerConcepts.Pose guttering(TowerConcepts.Pose pose, double t) {
        double flicker = Math.max(0, Math.sin(t * 7.3) * Math.sin(t * 3.1));
        return pose.awake(0.12 + 0.18 * flicker).with(TowerConcepts.Pick.JAMMED, pose.picks().toArray(new TowerConcepts.Pick[0]));
    }

    static EnemyLook walker() {
        return EnemyLook.CIRCLE;
    }
}
