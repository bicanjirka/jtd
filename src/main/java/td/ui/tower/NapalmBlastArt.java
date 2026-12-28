package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Burning oil splashed out of a shell: a pool of fire fills the core and throws a few uneven arms out to the edge, and large
 * flames leap up off them, leaning away from the burst. The arms burn out first; the pool burns through into islands of
 * embers on charred ground, which is the ground it leaves.
 */
final class NapalmBlastArt {

    private static final int ARMS = 9;
    private static final int PUDDLES = 8;
    private static final int FLAMES = 6;
    private static final int ISLANDS = 10;
    private static final int BLOB_POINTS = 8;
    private static final double GOLDEN_ANGLE = 2.39996;
    /** How large an island is while the pool is still whole, as a share of the core. */
    private static final double WHOLE = 0.75;
    /** How much likelier a short arm is than a long one, and how likely one of the lower flames is missing. */
    private static final double SHORT = 2.6;
    private static final double NO_FLAME = 0.35;
    /** The flames that are always there, the tallest, and how many of them stand at the back, where they hide the least. */
    private static final int TALL_FLAMES = 3;

    private static final Beat FLASHES = new Beat(0, 0.13);
    private static final Beat SPLASHES = new Beat(0, 0.2);
    private static final Beat PUDDLES_LAND = new Beat(0.1, 0.22);
    private static final Beat POOL_REDDENS = new Beat(0.08, 0.5);
    private static final Beat ARMS_BURN_OUT = new Beat(0.22, 0.66);
    private static final Beat POOL_BREAKS = new Beat(0.24, 0.8);
    private static final double ISLANDS_SHRINK = 0.62;
    private static final double SHRINK_FOR = 0.24;
    private static final Beat GROUND_GOES = new Beat(0.72, 1);

    private final ShellBlast b;

    private NapalmBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast blast) {
        blast.lying(GROUND_GOES.left(blast.f()), b -> new NapalmBlastArt(b).lying());
    }

    static void standing(ShellBlast b) {
        double flash = FLASHES.left(b.f());
        b.pen().glow(0, -0.2, b.edge() * 1.2, EffectLook.BLAST_FIRE_HOT, 0.55 * flash);
        NapalmBlastArt art = new NapalmBlastArt(b);
        art.gobs();
        for (int i = 0; i < FLAMES; i++) {
            art.flame(i);
        }
        double r = 0.6 * (0.7 + 0.3 * FLASHES.thrown(b.f())) * flash;
        int kind = Math.floorMod(b.seed(), 11);
        b.pen().burst(0, 0.3, r, 8, b.f() * 20, kind, EffectLook.BLAST_FIRE_HOT);
        b.pen().burst(0, 0.3, r * 0.6, 6, b.f() * 20, kind + 1, EffectLook.BLAST_FIRE_CORE);
    }

    private void lying() {
        double out = 0.15 + 0.85 * SPLASHES.thrown(this.b.f());
        this.b.struck(this.b.edge() * out, EffectLook.BLAST_REACH, 0.5, EffectLook.BLAST_SCORCH, 1);
        this.b.pen().ring(this.b.edge() * out, 0.05, BlastPen.through(0.25 + this.b.f() * 0.5, FireballArt.COOLING), 0.8);
        this.arms(out);
        this.pool(this.b.core() * out);
    }

    /** The fire beyond the core: arms in two tones and a few puddles, gone from their ends inward. */
    private void arms(double out) {
        double back = ARMS_BURN_OUT.gone(this.b.f());
        if (back >= 1) {
            return;
        }
        for (int i = 0; i < PUDDLES; i++) {
            double r = this.b.between(0.05, 0.2, i + 110) * PUDDLES_LAND.gone(this.b.f()) * ARMS_BURN_OUT.left(this.b.f() + 0.12);
            double[] at = BlastShapes.at(this.b.chance(i + 115) * Math.PI * 2, this.b.edge() * out * this.b.between(0.72, 0.9, i + 120));
            this.puddle(at, r, EffectLook.BLAST_FIRE_DEEP);
            this.puddle(at, r * 0.62, EffectLook.BLAST_FIRE);
        }
        this.b.pen().fill(this.splash(out, 1, back), BlastPen.through(0.6 + 0.4 * back, FireballArt.COOLING), 1);
        this.b.pen().fill(this.splash(out, 0.86, back), BlastPen.through(0.38 + 0.45 * back, FireballArt.COOLING), 1);
    }

    private void puddle(double[] at, double r, EffectLook tone) {
        this.b.pen().fill(new Ellipse2D.Double(at[0] - r * 1.2, at[1] - r, r * 2.4, r * 2), tone, 1);
    }

    /**
     * The splash, {@code out} of its way run, each tone within the last by {@code share}: arms of every width, thin at the
     * neck and round at the end, {@code back} drawn into the pool over the core.
     */
    private Path2D.Double splash(double out, double share, double back) {
        double[][] points = new double[ARMS * 6][];
        double forth = 1 - back;
        double body = this.b.core() * (0.9 - 0.3 * back);
        for (int i = 0; i < ARMS; i++) {
            double angle = this.angle(i);
            double valley = body * out * (0.94 + 0.06 * share);
            double tip = (body + (this.arm(i) - body) * forth) * out - (1 - share) * 0.45 * forth;
            double wide = this.b.between(0.1, 0.34, i + 50) * (0.4 + 0.6 * share);
            double neck = valley + (tip - valley) * 0.45;
            double head = tip - wide * forth;
            double near = this.angle(i + 1) - angle;
            points[i * 6] = BlastShapes.beside(angle, neck, -wide * 0.6 * forth - near * 0.2 * back * body);
            points[i * 6 + 1] = BlastShapes.beside(angle, head, -wide * forth - near * 0.1 * back * body);
            points[i * 6 + 2] = BlastShapes.at(angle, tip);
            points[i * 6 + 3] = BlastShapes.beside(angle, head, wide * forth + near * 0.1 * back * body);
            points[i * 6 + 4] = BlastShapes.beside(angle, neck, wide * 0.6 * forth + near * 0.2 * back * body);
            points[i * 6 + 5] = BlastShapes.at(angle + near / 2, valley);
        }
        return FlatShapes.smooth(points);
    }

    private double angle(int i) {
        int round = Math.floorDiv(i, ARMS);
        return (i + 0.95 * (this.b.chance(i - round * ARMS) - 0.5)) * Math.PI * 2 / ARMS + this.b.chance(30) * 6;
    }

    /** How far arm {@code i} runs: one to the very edge, the rest mostly short. */
    private double arm(int i) {
        double far = i == (int) (this.b.chance(31) * ARMS) ? 1 : 0.95 * Math.pow(this.b.chance(i + 20), SHORT);
        return this.b.core() + (this.b.edge() - this.b.core()) * far;
    }

    /** The fire over the core, whole at first; it burns through to the charred ground, which shows how far the core reached. */
    private void pool(double reach) {
        double broken = POOL_BREAKS.gone(this.b.f());
        double reddened = POOL_REDDENS.gone(this.b.f());
        for (int tone = 0; tone < 2; tone++) {
            Path2D.Double islands = new Path2D.Double(Path2D.WIND_NON_ZERO);
            for (int i = 0; i < ISLANDS; i++) {
                double left = 1 - Easing.inOut((this.b.f() - ISLANDS_SHRINK - this.b.between(0, 0.14, i + 125)) / SHRINK_FOR);
                double whole = reach * (WHOLE - (WHOLE - this.b.between(0.05, 0.33, i + 130)) * broken);
                double[] at = BlastShapes.at(i * GOLDEN_ANGLE + this.b.chance(i + 135) * 2.2 * broken + this.b.chance(8) * 6,
                        (reach * 0.95 - whole) * Math.sqrt(this.b.between(0.6, 1, i + 145) * i / (ISLANDS - 1.0)));
                double r = whole * (1 - tone * (0.1 + 0.35 * broken)) * left;
                islands.append(this.blob(at[0] - tone * r * 0.06, at[1] - tone * r * 0.1, r, i * BLOB_POINTS), false);
            }
            double cooled = tone == 0 ? 0.35 + 0.12 * reddened + 0.25 * broken : 0.18 + 0.2 * reddened + 0.12 * broken;
            this.b.pen().fill(islands, BlastPen.through(cooled, FireballArt.COOLING), 1);
        }
    }

    /** An uneven round of oil about {@code x} and {@code y}, its rim slowly working. */
    private Path2D.Double blob(double x, double y, double r, int own) {
        double[][] points = new double[BLOB_POINTS][];
        for (int i = 0; i < BLOB_POINTS; i++) {
            double far = r * (this.b.between(0.8, 1.04, own + i + 400) + 0.06 * Math.sin(this.b.f() * 14 + own + i * 2));
            double[] at = BlastShapes.at(i * Math.PI * 2 / BLOB_POINTS, far);
            points[i] = new double[] {x + at[0], y + at[1]};
        }
        return FlatShapes.smooth(points);
    }

    /** Gobs of burning oil thrown in arcs out of the pool to the arms' ends, none over the pool: two drops on a disc are eyes. */
    private void gobs() {
        for (int i = 0; i < ARMS; i++) {
            double k = Easing.clamp01(this.b.f() / this.b.between(0.2, 0.28, i + 70));
            double far = this.arm(i) * 0.93;
            if (k < 1) {
                double[] head = BlastShapes.thrown(this.angle(i), far, 0.7, k);
                double clear = Math.hypot(head[0], head[1]) - this.b.core();
                double thin = Easing.inOut((1 - k) * 5) * Easing.inOut(clear * 5);
                double[] tail = BlastShapes.thrown(this.angle(i), far, 0.7, Math.max(0, k - 0.22 * thin));
                this.b.pen().fill(BlastShapes.drop(head[0], head[1], tail[0], tail[1], 0.13 * thin), EffectLook.BLAST_FIRE, 1);
                this.b.pen().fill(BlastShapes.drop(head[0], head[1], (head[0] + tail[0]) / 2, (head[1] + tail[1]) / 2, 0.07 * thin),
                        EffectLook.BLAST_FIRE_HOT, 1);
            }
        }
    }

    /**
     * A flame standing beyond the core, leaping up as the splash passes and leaning out with it, licking until it has died
     * back down. The first is the tallest.
     */
    private void flame(int i) {
        if (i >= TALL_FLAMES && this.b.chance(i + 85) < NO_FLAME) {
            return;
        }
        double turned = (i + this.b.between(-0.3, 0.3, i + 90)) * Math.PI * 2 / FLAMES;
        double angle = this.b.between(-0.75, -0.25, 91) * Math.PI + this.b.side() * turned * (i < TALL_FLAMES ? 0.6 : 1);
        double share = this.b.between(0.5, 0.82, i + 92);
        double reached = SPLASHES.to() * (1 - Math.sqrt(1 - share));
        double grown = Easing.out((this.b.f() - reached) / 0.13);
        double late = this.b.between(0, 0.12, i + 95);
        double dies = Easing.inOut(0.24 + late, 0.54 + late, this.b.f());
        double whole = (1.5 - 0.22 * i) * this.b.between(0.75, 1.1, i + 100);
        double lick = this.b.f() * 34 + i * 1.9;
        double tall = whole * grown * (1 - dies) * (1 + 0.14 * Math.sin(lick * 0.8));
        double[] at = BlastShapes.at(angle, this.b.edge() * share);
        double wide = 0.3 * Math.sqrt(whole) * grown * (1 - dies * dies);
        double lean = tall * (Math.cos(angle) * (0.2 + 0.25 * grown) + 0.14 * Math.sin(lick * 0.55));
        FlatPieces.flame(this.b.pen(), at[0], at[1], wide, tall, lean, lick, this.b.between(0.35, 0.75, i + 98));
    }
}
