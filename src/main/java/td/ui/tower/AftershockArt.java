package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.BlastLook;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.geom.Path2D;

/**
 * The ground bursting again where a shell of powder landed. Nothing comes down and no fireball goes up: a rift across the
 * core glows until it tears open, a curtain of fire jets up along it, and the clods it throws fall back as the fire goes out.
 * The same seed tears the same rift in the tremor and in the burst.
 */
final class AftershockArt {

    // The tremor: the rift comes out from under the shell's blast, glows low, and swells as the burst nears.
    private static final Beat RIFT_SHOWS = new Beat(0.1, 0.4);
    private static final Beat SWELLS = new Beat(0.45, BlastLook.TREMOR_BURSTS);
    private static final Beat TREMOR_GOES = new Beat(BlastLook.TREMOR_BURSTS, 1);
    /** How wide the rift is in its middle, as shares of the core: glowing, swollen, torn open. */
    private static final double GLOWING = 0.045;
    private static final double SWOLLEN = 0.13;
    private static final double TORN = 0.27;

    // The burst.
    private static final Beat FRONT_RUNS = new Beat(0, 0.32);
    private static final Beat SHOCK_GOES = new Beat(0.22, 0.6);
    private static final Beat TEARS = new Beat(0, 0.14);
    private static final Beat CLOSES = new Beat(0.35, 0.95);
    private static final Beat GLOWS = new Beat(0, 0.45);
    private static final Beat GROUND_GOES = new Beat(0.6, 1);

    /** The rift's corners from end to end. */
    private static final int CORNERS = 7;
    /** How far the rift lies from level, in radians: never along a file of enemies, where it would look like a link between them. */
    private static final double LEAST_TILT = 0.42;
    private static final double MOST_TILT = 0.8;
    /** How far the burnt ground shows round the rift, as a share of the core. */
    private static final double LIP = 0.13;
    private static final double ZIGZAG = 0.12;
    private static final double TWIG = 0.42;

    /** The jets along the rift, how high the great one goes in cells, how far it lies off the middle, and how low the rest stay. */
    private static final int JETS = 4;
    private static final double HIGH = 1.75;
    private static final double OFF_MIDDLE = 0.45;
    private static final double LOWER = 0.72;
    /** The curtain's tones from its outside in: how high each reaches and how far along the rift, against the whole. */
    private static final double[] TALL = {1, 0.74, 0.42};
    private static final double[] LONG = {1, 0.84, 0.62};

    private static final double[] CLODS = {0.27, 0.14, 0.19, 0.11};
    private static final int CLOD_CORNERS = 6;

    private final ShellBlast b;
    private final double tilt;
    private final double great;

    private AftershockArt(ShellBlast b) {
        this.b = b;
        this.tilt = (b.chance(602) < 0.5 ? -1 : 1) * b.between(LEAST_TILT, MOST_TILT, 600);
        this.great = b.side() * b.between(0.4, 1, 601) * OFF_MIDDLE;
    }

    /** The shell's ground between its blast and the burst. */
    static void tremor(ShellBlast blast) {
        blast.lying(TREMOR_GOES.left(blast.f()), b -> new AftershockArt(b).glowing());
    }

    static void ground(ShellBlast blast) {
        blast.lying(GROUND_GOES.left(blast.f()), b -> new AftershockArt(b).lying());
    }

    static void standing(ShellBlast b) {
        AftershockArt art = new AftershockArt(b);
        b.pen().glow(0, -0.2, b.core() * 1.9, EffectLook.BLAST_FIRE_HOT, 0.5 * GLOWS.left(b.f()));
        art.clods(false);
        art.curtain();
        art.clods(true);
    }

    private void glowing() {
        double f = this.b.f();
        double shown = RIFT_SHOWS.gone(f);
        double swollen = SWELLS.gone(f);
        double wide = (GLOWING + (SWOLLEN - GLOWING) * swollen) * shown;
        double grown = 0.5 + 0.5 * shown;
        this.rift(wide + LIP, grown, BlastPen.color(EffectLook.BLAST_SCORCH), 0.9 * shown);
        this.rift(wide, grown,
                BlastPen.through(0.66 - 0.32 * swollen, FireballArt.COOLING), shown);
    }

    /** What the burst lays on the ground: its shock out to the edge, and the rift torn open, closing as it cools. */
    private void lying() {
        double f = this.b.f();
        double front = this.b.edge() * (0.62 + 0.38 * FRONT_RUNS.thrown(f));
        this.b.struck(front, EffectLook.BLAST_REACH, 0.35, EffectLook.BLAST_SCORCH, 0.6);
        this.b.pen().ring(front, 0.035 + 0.1 * FRONT_RUNS.left(f), BlastPen.through(0.15 + f, FireballArt.COOLING),
                0.9 * SHOCK_GOES.left(f));
        double wide = SWOLLEN + (TORN - SWOLLEN) * TEARS.thrown(f) - (TORN - GLOWING) * CLOSES.gone(f);
        this.rift(wide + LIP, 1, BlastPen.through(0.6 + 0.4 * f, FireballArt.COOLING), 1);
        this.rift(wide, 1, BlastPen.through(0.15 + 0.75 * f, FireballArt.COOLING), 1);
    }

    /** The rift {@code wide} cores in its middle, closing to a point at both ends, with a twig to each side. */
    private void rift(double wide, double grown, Color tone, double alpha) {
        double half = wide * this.b.core() / 2;
        double[][] round = new double[CORNERS * 2 - 2][];
        for (int i = 0; i < CORNERS; i++) {
            double along = 2.0 * i / (CORNERS - 1) - 1;
            double open = half * Math.sqrt(Math.max(0, 1 - along * along)) * this.b.between(0.7, 1.2, i + 620);
            double[] at = this.onRift(along * grown);
            round[i] = new double[] {at[0], at[1] - open};
            if (i > 0 && i < CORNERS - 1) {
                round[round.length - i] = new double[] {at[0], at[1] + open};
            }
        }
        this.b.pen().fill(FlatShapes.polygon(round), tone, alpha);
        this.twig(-0.34, -1, half, grown, tone, alpha);
        this.twig(0.33, 1, half, grown, tone, alpha);
    }

    /** A crack off the rift from {@code along} it, bent once, to its {@code side}. */
    private void twig(double along, int side, double half, double grown, Color tone, double alpha) {
        double[] from = this.onRift(along * grown);
        double out = TWIG * this.b.core() * grown * this.b.between(0.7, 1.1, side + 640);
        double lean = this.b.between(-0.5, 0.5, side + 644);
        double w = half * 0.4;
        double[] knee = {from[0] + out * (0.35 + lean * 0.2), from[1] + side * out * 0.45};
        double[] tip = {from[0] + out * (lean * 0.8), from[1] + side * out};
        this.b.pen().fill(FlatShapes.polygon(new double[] {from[0] - w, from[1]}, new double[] {knee[0] - w * 0.6, knee[1]}, tip,
                new double[] {knee[0] + w * 0.6, knee[1]}, new double[] {from[0] + w, from[1]}), tone, alpha);
    }

    /** Where the rift runs, {@code along} it from -1 at one end to 1 at the other. */
    private double[] onRift(double along) {
        double corner = (Math.clamp(along, -1, 1) + 1) / 2 * (CORNERS - 1);
        int from = Math.min((int) corner, CORNERS - 2);
        double aside = this.aside(from) + (this.aside(from + 1) - this.aside(from)) * (corner - from);
        return BlastShapes.beside(this.tilt, along * this.b.core() * 0.95, aside);
    }

    private double aside(int corner) {
        return this.b.core() * ZIGZAG * (corner % 2 == 0 ? 1 : -1) * this.b.between(-0.1, 1.5, corner + 630);
    }

    /** The fire up out of the rift, one sheet of it with a jet to each point, hottest at its foot. */
    private void curtain() {
        double f = this.b.f();
        for (int tone = 0; tone < TALL.length; tone++) {
            Path2D.Double sheet = this.sheet(TALL[tone], LONG[tone]);
            if (sheet != null) {
                this.b.pen().fill(sheet, BlastPen.through(0.6 - 0.28 * tone + 0.5 * f, FireballArt.COOLING), 1);
            }
        }
    }

    private Path2D.Double sheet(double tall, double share) {
        double highest = 0;
        double[] high = new double[JETS];
        for (int i = 0; i < JETS; i++) {
            high[i] = this.jet(i) * tall;
            highest = Math.max(highest, high[i]);
        }
        if (highest <= 0) {
            return null;
        }
        double wide = 2.0 / JETS;
        double risen = Easing.clamp01(highest * 3);
        double foot = 0.1 * risen;
        double far = share * (0.4 + 0.6 * risen);
        Path2D.Double p = new Path2D.Double();
        double[] start = this.onRift(-far);
        p.moveTo(start[0], start[1]);
        for (int i = 0; i < JETS; i++) {
            double middle = this.along(i);
            double[] tip = this.onRift(middle * far);
            double[] next = this.onRift((-1 + wide * (i + 1)) * far);
            double[] from = this.onRift((-1 + wide * i) * far);
            double lean = middle * 0.22 * high[i];
            double valley = i < JETS - 1 ? 0.3 * Math.min(high[i], high[i + 1]) : 0;
            p.quadTo(from[0] * 0.35 + tip[0] * 0.65 + lean * 0.3, tip[1] - high[i] * 0.45, tip[0] + lean, tip[1] - high[i]);
            p.quadTo(next[0] * 0.35 + tip[0] * 0.65 + lean * 0.3, tip[1] - high[i] * 0.45, next[0], next[1] - valley);
        }
        for (int i = CORNERS - 2; i > 0; i--) {
            double along = 2.0 * i / (CORNERS - 1) - 1;
            double[] at = this.onRift(along * far);
            p.lineTo(at[0], at[1] + foot * (1 - along * along));
        }
        p.closePath();
        return p;
    }

    /** Where along the rift jet {@code i} has its tip. */
    private double along(int i) {
        return (2.0 * i + this.b.between(0.6, 1.4, i + 665)) / JETS - 1;
    }

    /** How high jet {@code i} stands: shot up at once, the great one first, and sinking in its own moment. */
    private double jet(int i) {
        double off = Easing.clamp01(Math.abs(this.along(i) - this.great) * 1.3);
        double late = 0.05 * off + this.b.between(0, 0.03, i + 650);
        double up = new Beat(late - 0.02, late + 0.2).thrown(this.b.f());
        double down = new Beat(late + 0.14, late + this.b.between(0.42, 0.56, i + 655)).gone(this.b.f());
        return HIGH * (1 - LOWER * Math.sqrt(off)) * this.b.between(0.7, 1.1, i + 660) * up * (1 - down);
    }

    /** The clods torn off the rift's far side, or its near one, thrown up and away from it and left where they fall. */
    private void clods(boolean near) {
        for (int i = 0; i < CLODS.length; i++) {
            if (i % 2 == 0 == near) {
                this.clod(i, near ? 1 : -1);
            }
        }
    }

    private void clod(int i, int side) {
        double f = this.b.f();
        double k = Easing.clamp01((f - 0.02) / this.b.between(0.5, 0.7, i + 670));
        double r = CLODS[i] * Easing.out(k * 6) * new Beat(0.72, 1).left(f);
        if (k <= 0 || r <= 0) {
            return;
        }
        double along = this.b.side() * ((i + 0.5) / CLODS.length * 1.6 - 0.8) + this.b.between(-0.15, 0.15, i + 675);
        double[] from = this.onRift(along);
        double gone = 1 - (1 - k) * (1 - k);
        double x = from[0] + gone * (along * 0.8 + this.b.between(-0.15, 0.15, i + 680)) * this.b.core();
        double y = from[1] + gone * side * this.b.between(0.3, 0.65, i + 685) * this.b.core();
        double up = this.b.between(0.5, 1.2, i + 690) * 4 * k * (1 - k);
        double turn = k * this.b.between(1.5, 3, i + 695) * (along < 0 ? -1 : 1) + i;
        this.chip(i, x, y - up + r * 0.22, r, turn, BlastPen.through(0.25 + 0.75 * f, FireballArt.COOLING));
        this.chip(i, x, y - up, r * 0.94, turn, BlastPen.color(EffectLook.BLAST_SCORCH));
        this.chip(i, x - r * 0.12, y - up - r * 0.2, r * 0.66, turn,
                BeingPainter.mix(BlastPen.color(EffectLook.CONCUSSION_BACK), BlastPen.color(EffectLook.BLAST_REACH), 0.45));
    }

    private void chip(int i, double x, double y, double r, double turn, Color tone) {
        double[][] corners = new double[CLOD_CORNERS][];
        for (int c = 0; c < CLOD_CORNERS; c++) {
            int own = i * CLOD_CORNERS + c;
            double[] at = BlastShapes.at(turn + (c + this.b.between(-0.3, 0.3, own + 700)) * Math.PI * 2 / CLOD_CORNERS,
                    r * this.b.between(0.7, 1.15, own + 740));
            corners[c] = new double[] {x + at[0], y + at[1] * 0.85};
        }
        this.b.pen().fill(FlatShapes.polygon(corners), tone, 1);
    }
}
