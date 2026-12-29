package td.ui.board;

import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemySprites;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HoneyCatchDraw;
import td.ui.render.HoneyDraw;
import td.ui.tower.BlastPen;
import td.ui.tower.BlastShapes;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Paints the wall of honey: a heavy lip rolling down the comb, its foot at the line where it takes whoever it meets, with
 * long drips hanging ahead of that and light coming through where it is thin; whoever stands in it has it up round the feet.
 * Behind it lies a sheet that thins, its upper edge parting into beads that slide after it. In cells, across from the board's west side and
 * down from its north.
 */
final class HoneyArt {

    /** How tall the lip is over its foot, and how much of that its lit crest. */
    private static final double LIP = HoneyDraw.LIP_CELLS;
    private static final double CREST = 0.5;
    private static final double DRIP_APART = 0.42;
    private static final double GROWS_OVER = 1.4;
    /** How far the honey stands out past the sides of the ground it covers. */
    private static final double PAST = 0.3;

    /** The beads that part from the sheet: over how far a way of the front each slides, how far, and the largest's radius. */
    private static final int BEADS = 13;
    private static final double BEAD_LASTS = 8;
    private static final double BEAD_SLIDES = 2.6;
    private static final double BEAD = 0.25;

    /** The upper edge of the honey that stands up before a body in it, and the light on that; a unit is the body's radius. */
    private static final double[][] SWALLOWS = {{-1.5, 0.25}, {-1.0, -0.12}, {-0.55, -0.3}, {-0.1, -0.12}, {0.35, -0.34}, {0.9, -0.16}, {1.5, 0.25}};
    private static final double[][] EDGE = {{-1.35, 0.16}, {-1.0, -0.12}, {-0.55, -0.3}, {-0.1, -0.12}, {0.35, -0.34}, {0.9, -0.16}, {1.35, 0.16},
        {0.85, 0}, {0.35, -0.14}, {-0.1, 0.06}, {-0.55, -0.1}, {-0.95, 0.04}};

    private static final double SWALLOW_FOOT = 0.62;
    /** How much deeper it reaches before a large body, whose feet stand wide, and between which sizes, in cells, it does. */
    private static final double SWALLOW_DEEPER = 1.1;
    private static final double SMALL_BODY = 0.22;
    private static final double LARGE_BODY = 0.36;
    /** How far below its feet a carried body can show, in bodies. */
    private static final double OUT_OF_SIGHT = 3;
    /** How far over its foot the lip is honey through and through. */
    private static final double LIP_RIM = 0.1;

    private final BlastPen pen;
    private final HoneyDraw honey;
    private final double wide;
    private final double foot;
    private final double front;

    /**
     * A tone of the sheet: how strong it shows, how far behind the front its upper edge starts, how far past the foot the front
     * is when the last of it has run off, how far apart its runs are and how far they stand out, in cells.
     */
    private enum Tone {
        THIN(EffectLook.HONEY_DEEP, 0.5, 3.6, 17, 1.5, 0.9),
        BODY(EffectLook.HONEY_BODY, 0.72, 2.5, 11, 1.25, 0.75),
        THICK(EffectLook.HONEY_LIT, 0.55, 1.5, 5.5, 1.0, 0.5);

        private final EffectLook look;
        private final double seen;
        private final double lag;
        private final double past;
        private final double apart;
        private final double run;

        Tone(EffectLook look, double seen, double lag, double past, double apart, double run) {
            this.look = look;
            this.seen = seen;
            this.lag = lag;
            this.past = past;
            this.apart = apart;
            this.run = run;
        }

        /** Its own row of chance. */
        int kind() {
            return 3 + 2 * this.ordinal();
        }

        /** How fast its upper edge runs down a board {@code foot} long, against the front: the thinner, the slower. */
        double pace(double foot) {
            return (foot + 2.6 * this.run + 0.4) / (foot + this.past - this.lag);
        }
    }

    private record Drip(double x, double half, double reach) {
    }

    private HoneyArt(BlastPen pen, HoneyDraw honey) {
        this.pen = pen;
        this.honey = honey;
        this.wide = honey.edge() / honey.cell();
        this.foot = honey.foot() / honey.cell();
        this.front = honey.front() / honey.cell();
    }

    static void paint(Graphics2D g2, HoneyDraw honey) {
        BlastPen.round(g2, 0, 0, honey.cell(), pen -> {
            HoneyArt art = new HoneyArt(pen, honey);
            if (honey.lies()) {
                art.sheet();
            } else {
                art.lip();
            }
        });
    }

    /** What the front leaves on the ground: three tones, the thinnest lying longest; and its light and shade ahead of it. */
    private void sheet() {
        for (Tone tone : Tone.values()) {
            this.pen.fill(this.runs(tone), tone.look, tone.seen);
        }
        this.lights();
        for (int i = 0; i < BEADS; i++) {
            this.bead(i);
        }
        if (this.lipShows()) {
            this.glow();
            AffineTransform cells = this.pen.g().getTransform();
            this.pen.g().translate(0.06, 0.2);
            this.pen.fill(this.wall(this.drips(), 1, 0, 0), EffectLook.HONEY_DARK, 0.45);
            this.pen.g().setTransform(cells);
        }
    }

    private boolean lipShows() {
        return this.front - LIP - 0.4 <= this.foot;
    }

    /** One bead that the thin upper edge leaves behind: it slides after it, slower, and is spent on its way. */
    private void bead(int i) {
        double born = (i + 0.8 * Noise.of(81, i)) / BEADS * this.foot;
        double along = (this.front - born / Tone.THIN.pace(this.foot) - Tone.THIN.lag) / BEAD_LASTS;
        double size = Easing.inOut(-0.25, 0.05, along) * (1 - Easing.inOut(0.45, 1, along));
        if (size <= 0.05) {
            return;
        }
        double r = BEAD * (0.6 + 0.4 * Noise.of(82, i)) * size;
        double x = 0.25 + ((i * 0.382 + 0.1 * Noise.of(83, i)) % 1) * (this.wide - 0.5);
        double y = born + BEAD_SLIDES * along;
        double tail = r * (3 + 5 * Easing.inOut(0, 0.6, along));
        // The thread it draws out of the sheet, thin and dark, then the bead on it: lit from below, where the light comes through.
        this.pen.fill(FlatShapes.sliver(x, y, x + 0.05, y - tail - r, r * 0.75), EffectLook.HONEY_DEEP, 0.75);
        this.pen.fill(BlastShapes.drop(x, y, x + 0.03, y - tail * 0.45, r), EffectLook.HONEY_DEEP, 1);
        this.pen.fill(new Ellipse2D.Double(x - r * 0.9, y - r * 0.98, r * 1.62, r * 1.72), EffectLook.HONEY_BODY, 1);
        AffineTransform cells = this.pen.g().getTransform();
        this.pen.g().translate(x, y);
        this.pen.fill(BlastShapes.streak(r * 0.8, Math.PI * 0.12, Math.PI * 0.66, r * 0.34), EffectLook.HONEY_LIT, 1);
        this.pen.g().setTransform(cells);
        this.light(x - r * 0.55, y - r * 0.6, r * 0.26, r * 0.62, 1);
    }

    /** All of the sheet that still has {@code tone}. */
    private Path2D.Double runs(Tone tone) {
        double bottom = Math.min(this.front - LIP * 0.5, this.foot + 0.5);
        Path2D.Double p = new Path2D.Double();
        double west = -PAST;
        double east = this.wide + 0.1;
        p.moveTo(west, bottom);
        double x = west;
        double from = this.ends(tone, 0, 0, bottom);
        p.lineTo(x, from);
        // A run is as wide as the honey in it, and narrows as that drains out of it from under its round end.
        for (int i = 0; x < east - 0.3; i++) {
            double to = Math.min(east, x + tone.apart * (0.7 + 0.7 * Noise.of(tone.kind(), i)));
            double next = this.ends(tone, i + 1, 0, bottom);
            double tip = this.ends(tone, i, 1, bottom);
            double at = (x + to) / 2;
            double half = Math.min((to - x) * (0.18 + 0.06 * Noise.of(tone.kind(), 40 + i)), Math.max(0, (Math.min(from, next) - tip) / 1.6));
            double round = tip + half;
            p.curveTo(x + (at - half - x) * 0.6, from, at - half * 2, from - (from - round) * 0.5, at - half, round);
            p.curveTo(at - half, tip + half * 0.4, at - half * 0.55, tip, at, tip);
            p.curveTo(at + half * 0.55, tip, at + half, tip + half * 0.4, at + half, round);
            p.curveTo(at + half * 2, next - (next - round) * 0.5, to - (to - at - half) * 0.6, next, to, next);
            from = next;
            x = to;
        }
        p.lineTo(east, from);
        // Its east side runs along the comb's last cells, never straight.
        double y = p.getCurrentPoint().getY();
        for (int k = 0; y < bottom; k++) {
            double step = Math.min(bottom, y + 0.9);
            double bulge = 0.28 * (Noise.of(tone.kind(), 90 + (int) Math.floor(y)) - 0.3);
            p.quadTo(east + bulge, (y + step) / 2, east, step);
            y = step;
        }
        p.closePath();
        return p;
    }

    /** Where up the board {@code tone} ends in its {@code i}th run, at its tip or in the valley before it. */
    private double ends(Tone tone, int i, int tip, double bottom) {
        double edge = (this.front - tone.lag) * tone.pace(this.foot) - tone.run * 1.1 * Noise.of(tone.kind() + 20, i);
        double out = tip == 0 ? 0 : tone.run * (0.35 + 0.65 * Noise.of(tone.kind() + 30, i)) * (0.85 + 0.15 * Math.sin(this.front * 0.7 + i * 2));
        return Math.min(bottom, edge - out);
    }

    /** A light with round ends lying on the honey, {@code tall} down from {@code x, y} or {@code across} from there. */
    private void light(double x, double y, double across, double tall, double seen) {
        double end = Math.min(across, tall);
        this.pen.fill(new RoundRectangle2D.Double(x, y, across, tall, end, end), EffectLook.HONEY_GLOSS, seen);
    }

    /** Long lights lying on the wet of it, sliding down slower than the front runs. */
    private void lights() {
        double bottom = Math.min(this.front - LIP, this.foot);
        for (int i = 0; i < 9; i++) {
            double x = (i + 0.2 + 0.6 * Noise.of(61, i)) * this.wide / 9;
            double born = Noise.of(62, i) * this.foot;
            double behind = this.front - LIP - born;
            if (behind <= 0) {
                continue;
            }
            double at = born + behind * 0.28;
            double left = 1 - behind / 9;
            double honeyed = at - (this.front - Tone.BODY.lag) * Tone.BODY.pace(this.foot);
            double tall = Math.min(Math.min(behind * 0.5, 1.7) * Math.max(0, left), honeyed * 2);
            if (tall > 0.05 && at + tall / 2 < bottom + 0.4) {
                this.light(x, at - tall / 2, 0.075, tall, 0.6);
            }
        }
    }

    private void lip() {
        if (!this.lipShows()) {
            return;
        }
        List<Drip> drips = this.drips();
        AffineTransform cells = this.pen.g().getTransform();
        this.pen.fill(this.wall(drips, 1, 0, 0), EffectLook.HONEY_DEEP, 1);
        this.pen.g().translate(-0.025, 0);
        this.pen.fill(this.wall(drips, 0.7, 0.13, 0.1), EffectLook.HONEY_BODY, 1);
        this.pen.g().setTransform(cells);
        for (Drip drip : drips) {
            this.hanging(drip);
        }
        this.crest();
    }

    /** Its light on the ground it is about to cover. */
    private void glow() {
        double from = this.front;
        double to = this.front + 1.9;
        Color lit = EffectLooks.color(EffectLook.HONEY_LIT);
        Paint kept = this.pen.g().getPaint();
        this.pen.g().setPaint(new GradientPaint(0, (float) from, ColorAlpha.faded(lit, 0.34), 0, (float) to, ColorAlpha.faded(lit, 0)));
        this.pen.g().fill(new Rectangle2D.Double(-PAST, from - 0.3, this.wide + PAST + 0.1, to - from + 0.3));
        this.pen.g().setPaint(kept);
    }

    private List<Drip> drips() {
        double grown = Math.min(1, this.front / GROWS_OVER);
        List<Drip> drips = new ArrayList<>();
        int count = (int) Math.round(this.wide / DRIP_APART);
        for (int i = 0; i < count; i++) {
            double x = (i + 0.5 + 0.5 * (Noise.of(this.honey.seed(), i) - 0.5)) * this.wide / count;
            double heavy = Noise.of(this.honey.seed(), 100 + i);
            double half = 0.075 + 0.085 * heavy;
            double beat = 0.82 + 0.18 * Math.sin(this.front * 0.9 + i * 2.4);
            drips.add(new Drip(x, half, Math.max(half * 1.8, (0.22 + 1.25 * heavy * heavy) * beat) * grown));
        }
        return drips;
    }

    /**
     * The lip with its drips, each {@code thin} times as wide and {@code shorter} less long, the foot between them
     * {@code higher}.
     */
    private Path2D.Double wall(List<Drip> drips, double thin, double shorter, double higher) {
        double y = this.front - higher;
        double top = this.front - LIP;
        Path2D.Double p = new Path2D.Double();
        double west = -PAST;
        double east = this.wide + 0.12 - higher;
        p.moveTo(west, top);
        p.lineTo(west, y);
        for (Drip drip : drips) {
            double h = drip.half() * thin;
            double far = Math.max(h * 1.4, drip.reach() - shorter + higher);
            double x = drip.x();
            double end = y + far;
            double before = p.getCurrentPoint().getX();
            double root = Math.max(before + 0.01, x - h * 2);
            p.quadTo((before + root) / 2, y - 0.1, root, y);
            p.curveTo(x - h, y + 0.02, x - h * 0.8, y + far * 0.3, x - h * 0.8, Math.max(y + 0.02, end - h * 2.2));
            p.curveTo(x - h * 0.85, end - h * 1.7, x - h * 1.08, end - h * 1.4, x - h * 1.08, end - h);
            p.curveTo(x - h * 1.08, end - h * 0.4, x - h * 0.6, end, x, end);
            p.curveTo(x + h * 0.6, end, x + h * 1.08, end - h * 0.4, x + h * 1.08, end - h);
            p.curveTo(x + h * 1.08, end - h * 1.4, x + h * 0.85, end - h * 1.7, x + h * 0.8, Math.max(y + 0.02, end - h * 2.2));
            p.curveTo(x + h * 0.8, y + far * 0.3, x + h, y + 0.02, x + h * 2, y);
        }
        p.lineTo(Math.max(east - 0.2, p.getCurrentPoint().getX()), y);
        p.curveTo(east + 0.05, y, east + 0.12, y - 0.3, east, y - 0.5);
        p.curveTo(east - 0.06, y - 0.8, east + 0.06, top + 0.2, east - 0.15, top);
        // Its crest heaves in slow swells.
        for (int i = 6; i >= 0; i--) {
            double to = west + (east - 0.15 - west) * i / 7;
            double from = west + (east - 0.15 - west) * (i + 1) / 7;
            p.quadTo((from + to) / 2, top - 0.16 - 0.1 * Math.sin(this.front * 1.1 + i * 2), to, top);
        }
        p.closePath();
        return p;
    }

    /** The light in the bulb of a drip, coming through from behind, and the light on its side. */
    private void hanging(Drip drip) {
        double end = this.front + drip.reach();
        double h = drip.half();
        this.pen.fill(BlastPen.circle(drip.x() + h * 0.12, end - h * 0.98, h * 0.62), EffectLook.HONEY_LIT, 1);
        double tall = Math.min(0.5, drip.reach() * 0.6);
        this.light(drip.x() - h * 0.62, end - h * 1.1 - tall, h * 0.34, tall, 0.95);
    }

    /** The roll of its top, where the light lies, and the runs of light down its face from there. */
    private void crest() {
        double top = this.front - LIP;
        Path2D.Double roll = new Path2D.Double();
        double east = this.wide - 0.02;
        roll.moveTo(-PAST, top + 0.1);
        for (int i = 0; i < 7; i++) {
            double from = -PAST + (east + PAST) * i / 7;
            double to = -PAST + (east + PAST) * (i + 1) / 7;
            roll.quadTo((from + to) / 2, top - 0.04 - 0.1 * Math.sin(this.front * 1.1 + i * 2), to, top + 0.1);
        }
        double x = east;
        for (int i = 0; x > -PAST; i++) {
            double step = 0.35 + 0.5 * Noise.of(this.honey.seed(), 200 + i);
            double to = Math.max(-PAST, x - step);
            double low = top + CREST * (0.7 + 0.9 * Noise.of(this.honey.seed(), 230 + i)) + 0.05 * Math.sin(this.front * 1.4 + i);
            roll.curveTo(x, low, to, low, to, top + CREST * 0.45);
            x = to;
        }
        roll.closePath();
        this.pen.fill(roll, EffectLook.HONEY_LIT, 1);
        double at = 0.1;
        for (int i = 0; at < east - 0.4; i++) {
            double wideLight = 0.35 + 0.75 * Noise.of(this.honey.seed(), 300 + i);
            double to = Math.min(east - 0.1, at + wideLight);
            this.light(at, top + 0.13 - 0.05 * Math.sin(this.front * 1.1 + at), to - at, 0.08, 1);
            at = to + 0.15 + 0.3 * Noise.of(this.honey.seed(), 330 + i);
        }
    }

    /** One body in the lip: leaning where the honey carries it, and the honey up round its feet. */
    static void paintCatch(Graphics2D g2, HoneyCatchDraw held, SceneLight light) {
        EnemyBodyDraw body = held.body();
        double unit = Math.max(body.scale(), held.cell() * 0.2);
        AffineTransform swallows = AffineTransform.getTranslateInstance(body.x(), body.y() + SWALLOW_FOOT * unit);
        swallows.scale(unit * 0.8 * Math.min(1, 2 * held.sunk()), unit * held.sunk());
        swallows.translate(0, -SWALLOW_FOOT);
        Shape kept = g2.getClip();
        if (held.carried()) {
            // What is under the honey is cut off it, not painted over: it is borne past towers too, where no honey lies.
            if (held.sunk() > 0) {
                Rectangle2D.Double round = new Rectangle2D.Double(body.x() - 5 * unit, body.y() - 7 * unit, 10 * unit, 14 * unit);
                g2.clip(BlastShapes.ring(new Path2D.Double(round), swallows.createTransformedShape(swallowed(OUT_OF_SIGHT))));
            }
            double lift = EnemyExtents.of(body.look(), body.rank()).centre() * body.scale();
            double x = body.x() - lift * Math.sin(held.turned());
            double y = body.y() - lift + lift * Math.cos(held.turned());
            EnemySprites.paintTumbling(g2, body.at((float) x, (float) y, body.headingRadians()), held.turned(), 1, light,
                    EffectLooks.color(EffectLook.HONEY_DARK), 0);
            g2.setClip(kept);
        }
        if (held.sunk() <= 0) {
            return;
        }
        // It stands up out of the lip in the lip's own tone, so only its lit edge parts it from there, and ends where the lip does.
        double bottom = held.front() - LIP_RIM * held.cell();
        g2.clip(new Rectangle2D.Double(-held.cell(), body.y() - 7 * unit, held.edge() + held.cell(), Math.max(0, bottom - body.y() + 7 * unit)));
        BlastPen.round(g2, 0, 0, 1, pen -> {
            if (!held.carried()) {
                double deeper = SWALLOW_DEEPER * Easing.inOut(SMALL_BODY, LARGE_BODY, body.scale() / held.cell());
                pen.fill(swallows.createTransformedShape(swallowed(SWALLOW_FOOT + deeper)), EffectLook.HONEY_BODY, 1);
            }
            pen.fill(swallows.createTransformedShape(FlatShapes.smooth(EDGE)), EffectLook.HONEY_LIT, 1);
        });
        g2.setClip(kept);
    }

    /** What the honey hides of a body in it, as far as {@code deep} below where it stands. */
    private static Shape swallowed(double deep) {
        double[][] points = Arrays.copyOf(SWALLOWS, SWALLOWS.length + 2);
        points[SWALLOWS.length] = new double[] {0.9 + 0.3 * (deep - SWALLOW_FOOT), deep};
        points[SWALLOWS.length + 1] = new double[] {-0.9 - 0.3 * (deep - SWALLOW_FOOT), deep};
        return FlatShapes.smooth(points);
    }
}
