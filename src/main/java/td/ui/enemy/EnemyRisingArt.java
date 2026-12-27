package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.MarkerLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/**
 * Paints what shows on an enemy while a status runs, each one crisp flat mark in a place of its own, so several can share
 * one enemy: a crown of flame on its top, bubbles at its upper left, a plus sign at its upper right, motes at its sides, stars
 * round its brow, drops behind it. How strong a status is, is its mark's size. Each is a pure function of the clock and
 * the enemy's seed, so nothing is stored, and none has a halo. A wash or a light on the body itself is not drawn here.
 */
final class EnemyRisingArt {

    /** A fire's flat tones: its edge, its body, its inside and its core. */
    private record Fire(Color edge, Color body, Color inside, Color core) {
    }

    /** The most drops of blood that fall at once. */
    private static final int MOST_DROPS = 4;
    private static final Fire BURN = new Fire(new Color(0x7a2410), new Color(0xf0702a), new Color(0xffb84a), new Color(0xfff1c8));
    private static final Fire SOULFIRE = new Fire(new Color(0x1c2c78), new Color(0x4f80ff), new Color(0x9cc0ff), new Color(0xeef4ff));
    private static final Color HEALING = BeingPainter.mix(MarkerLooks.color(MarkerLook.HEAL), Color.WHITE, 0.3);
    /** Pale as a light, so no star is taken for a gold badge of rank. */
    private static final Color DAZE = BeingPainter.mix(MarkerLooks.color(MarkerLook.DAZED), Color.WHITE, 0.7);
    private static final Color BLOOD = new Color(0xc22438);
    private static final Color BLOOD_LIT = new Color(0xf07a80);
    private static final Color SPLAT = new Color(0x881825);
    private static final float SPLAT_SQUASH = 0.45f;

    /** A flame crown's tongues: where each stands, how tall and how wide, as shares of the crown. */
    private static final double[][] TONGUES = {{-0.52, 0.78, 0.3}, {0.5, 0.86, 0.3}, {-0.02, 1.35, 0.4}};
    /** A crown sways through this many kept shapes, so many times a second. */
    private static final int SWAYS = 12;
    private static final double SWAYS_PER_SECOND = 1.1;

    private static final int DAZE_STARS = 3;
    private static final double DAZE_TURNS_PER_SECOND = 0.38;
    private static final int MOTES = 2;

    private static final double SIZE_STEPS_PER_DOUBLING = 8;
    private static final float EDGE = 0.11f;
    /** In board pixels: a smaller mark is not seen, so it is not painted. */
    private static final double LEAST_SEEN = 0.3;

    private static final float FAINTEST = 0.01f;
    /** How far from its place a mark draws, and a crown up and down from its foot, in its own size. */
    private static final double REACH = 1.8;
    private static final double CROWN_UP = 1.75;
    private static final double CROWN_DOWN = 0.5;
    private static final double CROWN_ACROSS = 1.25;

    private EnemyRisingArt() {
    }

    private enum Mark {
        BURN,
        SOULFIRE,
        BUBBLE,
        DROP,
        SPLAT,
        MOTE,
        STAR
    }

    /** One of {@code mark}'s shapes, a crown's sway, else 0, at a kept size. */
    private record Look(Mark mark, int shape, int sizeStep) {
    }

    static void paintEmission(Graphics2D g2, EnemyEmissionDraw emission) {
        float r = MarkShape.body(emission.scale());
        switch (emission.look()) {
            case BURN -> crown(g2, emission, r, Mark.BURN, BURN);
            case SOULFIRE -> crown(g2, emission, r, Mark.SOULFIRE, SOULFIRE);
            case POISON -> bubbles(g2, emission, r);
            case BLEED -> blood(g2, emission, r);
            case HEAL -> plusSign(g2, emission, r);
            case DAZE -> stars(g2, emission, r);
            case IRRADIATED -> motes(g2, emission, r);
        }
    }

    /** Places {@code mark} in {@code shape}, which draws itself in a unit box {@code size} board pixels large. */
    private static void place(Graphics2D g2, Mark mark, int shape, double x, double y, double size, float alpha,
            Consumer<Graphics2D> drawing) {
        place(g2, mark, shape, x, y, size, alpha, REACH, REACH, REACH, drawing);
    }

    private static void place(Graphics2D g2, Mark mark, int shape, double x, double y, double size, float alpha,
            double across, double up, double down, Consumer<Graphics2D> drawing) {
        if (size < LEAST_SEEN || alpha <= FAINTEST) {
            return;
        }
        int sizeStep = (int) Math.round(Math.log(size) / Math.log(2) * SIZE_STEPS_PER_DOUBLING);
        double kept = Math.pow(2, sizeStep / SIZE_STEPS_PER_DOUBLING);
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new Look(mark, shape, sizeStep), (float) x, (float) y, -across * kept - 1, -up * kept - 1, across * kept + 1,
                down * kept + 1, g -> {
            g.scale(kept, kept);
            drawing.accept(g);
        });
        g2.setComposite(composite);
    }

    /** A crown of three tongues on its top, the middle one tallest, larger the more fuel is left. */
    private static void crown(Graphics2D g2, EnemyEmissionDraw e, float r, Mark mark, Fire fire) {
        double size = MarkShape.crownSize(e.scale(), e.amount());
        double sway = EnemyEffects.frac(e.seconds() * SWAYS_PER_SECOND + e.seed());
        int shape = (int) (sway * SWAYS) % SWAYS;
        place(g2, mark, shape, e.x(), e.y() - r * MarkShape.CROWN_FOOT, size, e.alpha(), CROWN_ACROSS, CROWN_UP, CROWN_DOWN, g -> {
            double at = shape * EnemyEffects.TAU / SWAYS;
            Path2D outer = flames(at, 1);
            g.setColor(fire.edge());
            g.setStroke(new BasicStroke(EDGE * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(outer);
            g.setColor(fire.body());
            g.fill(outer);
            g.setColor(fire.inside());
            g.fill(flames(at, 0.66));
            g.setColor(fire.core());
            g.fill(flames(at, 0.36));
        });
    }

    /** The crown's outline at {@code at} of its sway, {@code share} of the whole: one mass, its tongues' tips waving. */
    private static Path2D flames(double at, double share) {
        Area all = new Area();
        for (int i = 0; i < TONGUES.length; i++) {
            double tall = TONGUES[i][1] * share * (1 + 0.1 * Math.sin(at + i * 2.1));
            double wide = TONGUES[i][2] * (0.35 + 0.65 * share);
            double x = TONGUES[i][0] * (0.55 + 0.45 * share);
            double tip = x + 0.16 * share * Math.sin(at + i * 2.1 + 1.2) + TONGUES[i][0] * 0.2 * share;
            Path2D.Double tongue = new Path2D.Double();
            tongue.moveTo(x - wide, 0);
            tongue.curveTo(x - wide * 1.15, -tall * 0.45, tip - wide * 0.1, -tall * 0.6, tip, -tall);
            tongue.curveTo(tip + wide * 0.25, -tall * 0.6, x + wide * 1.15, -tall * 0.45, x + wide, 0);
            tongue.curveTo(x + wide, wide * 0.75, x - wide, wide * 0.75, x - wide, 0);
            tongue.closePath();
            all.add(new Area(tongue));
        }
        return new Path2D.Double(all);
    }

    /** Two bubbles at its upper left, a large and a small one by turns, each swelling as it rises and thinning at its end. */
    private static void bubbles(Graphics2D g2, EnemyEmissionDraw e, float r) {
        Color poison = MarkerLooks.color(MarkerLook.POISON);
        for (int i = 0; i < 2; i++) {
            double rise = EnemyEffects.frac(e.seconds() * 0.5 + i * 0.5 + e.seed());
            double size = r * (i == 0 ? 0.36 : 0.25) * MarkShape.sizeAt(e.amount()) * Math.sqrt(Math.sin(rise * Math.PI));
            double x = e.x() - r * (i == 0 ? 0.72 : 0.3) + Math.sin(e.seconds() * 2.2 + i * 2) * r * 0.05;
            place(g2, Mark.BUBBLE, 0, x, e.y() - r * (0.55 + 0.85 * rise), size, e.alpha(), g -> {
                g.setColor(BeingPainter.mix(poison, Color.BLACK, 0.72));
                g.fill(disc(0, 0, 1.18));
                g.setColor(poison);
                g.fill(disc(0, 0, 0.95));
                g.setColor(BeingPainter.mix(poison, Color.BLACK, 0.45));
                g.fill(disc(0.06, 0.08, 0.58));
                g.setColor(BeingPainter.mix(poison, Color.WHITE, 0.75));
                g.fill(disc(-0.34, -0.36, 0.24));
            });
        }
    }

    /** Drops falling from the body to the ground behind it as it walks, as many as it bleeds hard, and the two it left there. */
    private static void blood(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double ground = e.y() + r;
        double backX = -Math.cos(e.headingRadians()) * r;
        double backY = -Math.sin(e.headingRadians()) * r;
        for (int i = 0; i < 2; i++) {
            double behind = 0.65 + 0.9 * i;
            place(g2, Mark.SPLAT, 0, e.x() + backX * behind, ground + backY * behind + r * (i == 0 ? 0.12 : -0.06),
                    r * (0.34 - 0.08 * i), e.alpha(), g -> {
                        g.setColor(SPLAT);
                        g.fill(new Ellipse2D.Double(-1, -SPLAT_SQUASH, 2, 2 * SPLAT_SQUASH));
                    });
        }
        int drops = Math.max(1, Math.round(e.amount() * MOST_DROPS));
        for (int i = 0; i < drops; i++) {
            double fall = EnemyEffects.frac(e.seconds() * 1.1 + e.seed() + (double) i / drops);
            double behind = 0.65 + 0.3 * i;
            place(g2, Mark.DROP, 0, e.x() + backX * behind, e.y() + backY * behind + (ground - e.y()) * fall * fall, r * 0.24,
                    e.alpha(), g -> {
                        edged(g, drop(), BLOOD, 0.2);
                        g.setColor(BLOOD_LIT);
                        g.fill(disc(-0.28, 0.1, 0.22));
                    });
        }
    }

    private static Shape drop() {
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(0, -1.6);
        drop.curveTo(0.3, -0.8, 0.8, -0.4, 0.8, 0.15);
        drop.curveTo(0.8, 1.2, -0.8, 1.2, -0.8, 0.15);
        drop.curveTo(-0.8, -0.4, -0.3, -0.8, 0, -1.6);
        drop.closePath();
        return drop;
    }

    /** One plus sign rising at its upper right, larger as it heals faster; it grows as it starts and shrinks as it ends. */
    private static void plusSign(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double rise = EnemyEffects.frac(e.seconds() * 0.55 + e.seed());
        double shown = Math.min(1, Math.min(rise, 1 - rise) * 14);
        float h = (float) (Math.max(6, r * 0.64) * MarkShape.sizeAt(e.amount()) * Easing.inOut(shown));
        Symbols.plus(g2, HEALING, e.x() + r * 0.72f, (float) (e.y() - r * (0.5 + rise * 0.95)), h,
                e.alpha());
    }

    /** Three stars circling its brow, under a crown of flame and any badge, the ones behind it smaller. */
    private static void stars(Graphics2D g2, EnemyEmissionDraw e, float r) {
        for (int i = 0; i < DAZE_STARS; i++) {
            double angle = (e.seconds() * DAZE_TURNS_PER_SECOND + i / (double) DAZE_STARS) * EnemyEffects.TAU;
            double near = 0.5 + 0.5 * Math.sin(angle);
            place(g2, Mark.STAR, 0, e.x() + Math.cos(angle) * r * 1.12, e.y() - r * 0.72 + Math.sin(angle) * r * 0.26,
                    r * (0.15 + 0.1 * near), e.alpha(), g -> edged(g, star(), DAZE, 0.26));
        }
    }

    private static Shape star() {
        Path2D.Double star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double out = i % 2 == 0 ? 1.15 : 0.52;
            double a = -Math.PI / 2 + i * Math.PI / 5;
            if (i == 0) {
                star.moveTo(Math.cos(a) * out, Math.sin(a) * out);
            } else {
                star.lineTo(Math.cos(a) * out, Math.sin(a) * out);
            }
        }
        star.closePath();
        return star;
    }

    /** Two motes rising by turns at its flanks, larger the more of the dose is left: hard splinters of light. */
    private static void motes(Graphics2D g2, EnemyEmissionDraw e, float r) {
        Color hazard = MarkerLooks.color(MarkerLook.IRRADIATED);
        for (int i = 0; i < MOTES; i++) {
            double rise = EnemyEffects.frac(e.seconds() * 0.4 + i / (double) MOTES + e.seed());
            double size = r * 0.3 * MarkShape.sizeAt(e.amount()) * Math.sqrt(Math.sin(rise * Math.PI));
            place(g2, Mark.MOTE, 0, e.x() + (i == 0 ? -1.12 : 1.12) * r, e.y() + r * (0.45 - 1.35 * rise), size, e.alpha(), g -> {
                edged(g, splinter(1), hazard, 0.24);
                g.setColor(BeingPainter.mix(hazard, Color.WHITE, 0.8));
                g.fill(splinter(0.45));
            });
        }
    }

    private static Shape splinter(double size) {
        Path2D.Double mote = new Path2D.Double();
        mote.moveTo(0, -1.3 * size);
        mote.lineTo(0.75 * size, 0);
        mote.lineTo(0, 1.3 * size);
        mote.lineTo(-0.75 * size, 0);
        mote.closePath();
        return mote;
    }

    /** {@code shape} in one tone, with a crisp dark edge of its own hue {@code width} wide outside it. */
    private static void edged(Graphics2D g, Shape shape, Color color, double width) {
        g.setColor(BeingPainter.mix(color, Color.BLACK, 0.75));
        g.setStroke(new BasicStroke((float) width * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setColor(color);
        g.fill(shape);
    }

    private static Shape disc(double x, double y, double radius) {
        return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
    }
}
