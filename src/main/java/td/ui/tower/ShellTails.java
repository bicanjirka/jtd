package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.LoadedShell;

import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/**
 * What each of a Mortar's shells leaves along its arc, in cells round the shell: one flat mass, fresh at the shell
 * and gone at its end.
 */
final class ShellTails {

    /** A tail this long on screen, in cells, has room for all the ice that grows from it. */
    private static final double ROOMY_CELLS = 1.6;

    /** A shell of a smaller radius, in cells, is only dipped in tar. */
    private static final double THIN_ROPE = 0.12;
    /** A tail just begun is this much of its width, and whole once it is this many of its radii long. */
    private static final double STUMP = 0.25;
    private static final double FULL_SPAN = 3;

    private final BlastPen pen;
    private final TrailShape way;
    private final double r;

    private ShellTails(BlastPen pen, TrailShape way, double r) {
        this.pen = pen;
        this.way = way;
        this.r = r;
    }

    /** The tail of a shell of {@code kind}, {@code r} round. */
    static void paint(BlastPen pen, LoadedShell kind, TrailShape way, double r) {
        if (!way.shows()) {
            return;
        }
        ShellTails tail = new ShellTails(pen, way, r * Math.min(1, STUMP + way.span() / (r * FULL_SPAN)));
        switch (kind) {
            case NORMAL -> tail.normal();
            case HEAVY -> tail.heavy();
            case NUKE -> tail.nuke();
            case NAPALM -> tail.napalm();
            case TAR -> tail.tar();
            case CRYO -> tail.cryo();
            case FLARE -> tail.flare();
        }
    }

    private static DoubleUnaryOperator taper(double wide, double power) {
        return t -> wide * Math.pow(1 - t, power);
    }

    private void normal() {
        this.pen.fill(this.way.band(1, taper(this.r * 0.72, 0.8)), EffectLook.SHELL_EMBER_COLD, 1);
        this.pen.fill(this.way.band(0.55, taper(this.r * 0.42, 0.8)), EffectLook.SHELL_EMBER, 1);
    }

    /**
     * One edge of a rolling plume {@code half} wide along {@code share} of the tail: round swells, each side in its
     * turn.
     */
    private DoubleUnaryOperator rolls(double half, double share, double swells, int side) {
        return t -> {
            double roll = Math.abs(Math.sin(Math.PI * (this.way.laidAt(t * share) * swells + side * 0.5)));
            return half * Math.pow(1 - t, 0.75) * (0.62 + 0.45 * roll * Math.min(1, t * 5 + 0.3));
        };
    }

    private void plume(double half, double share, double swells, EffectLook tone) {
        this.pen.fill(this.way.band(share, this.rolls(half, share, swells, 0), this.rolls(half, share, swells, 1)), tone, 1);
    }

    private void heavy() {
        this.plume(this.r * 1.1, 1, 5, EffectLook.BLAST_COOLED);
        this.plume(this.r * 0.9, 0.8, 5, EffectLook.BLAST_FIRE_DEEP);
        this.plume(this.r * 0.62, 0.55, 5, EffectLook.BLAST_FIRE);
        this.pen.fill(this.way.band(0.34, taper(this.r * 0.34, 0.8)), EffectLook.BLAST_FIRE_HOT, 1);
    }

    private void nuke() {
        this.plume(this.r * 1.2, 1, 5, EffectLook.NUKE_PLUME_DARK);
        this.plume(this.r * 0.92, 0.93, 5, EffectLook.NUKE_PLUME);
        this.pen.fill(this.way.band(0.52, taper(this.r * 0.26, 0.9)), EffectLook.NUKE_GLOW, 1);
    }

    /**
     * A fire along {@code share} of the tail, {@code half} wide at the shell, its tongues licking back off it to
     * either side and up.
     */
    private void fire(double half, double share, EffectLook tone) {
        Path2D.Double fire = this.way.band(share, taper(half * 0.75, 0.7));
        this.way.each(0.11, (k, age, t) -> {
            double s = t / share;
            if (s < 1) {
                double size = half * (0.5 + 0.35 * this.way.chance(k)) * Math.pow(1 - s, 0.6) * Easing.inOut(-0.1, 0.12, s);
                int side = k % 2 == 0 ? 1 : -1;
                TrailShape.Place at = this.way.at(age, side * half * 0.3 * (1 - s));
                double length = size * (3.4 + 1.6 * this.way.chance(k + 70));
                double tipX = at.x() + (at.backX() * 0.9 - side * at.backY() * 0.4) * length;
                double tipY = at.y() + (at.backY() * 0.9 + side * at.backX() * 0.4) * length - size * 0.4;
                fire.append(BlastShapes.drop(at.x(), at.y(), tipX, tipY, size), false);
            }
        });
        this.pen.fill(fire, tone, 1);
    }

    private void napalm() {
        this.fire(this.r * 1.1, 0.96, EffectLook.BLAST_FIRE_DEEP);
        this.fire(this.r * 0.78, 0.72, EffectLook.BLAST_FIRE);
        this.fire(this.r * 0.46, 0.46, EffectLook.BLAST_FIRE_HOT);
    }

    private void tar() {
        Path2D.Double drips = new Path2D.Double(Path2D.WIND_NON_ZERO);
        this.way.each(0.31, (k, age, t) -> {
            TrailShape.Place at = this.way.at(age, 0);
            double hangs = this.r * (0.9 + 1.5 * this.way.chance(k)) * Easing.inOut(0.05, 0.4, t) * Easing.inOut(1, 0.7, t);
            double half = Math.min(this.rope(t), this.r * (0.34 + 0.22 * this.way.chance(k + 40)));
            drips.append(this.drip(at.x(), at.y(), hangs, half), false);
        });
        // On a shell only dipped in tar the rope is thin, and what hangs from it would look like legs.
        if (this.r > THIN_ROPE) {
            this.pen.fill(drips, EffectLook.TAR_THICK, 1);
        }
        this.pen.fill(this.way.band(1, this::rope), EffectLook.TAR_THICK, 1);
        this.pen.fill(this.strand(0.88, 0.45, 0.62), EffectLook.TAR_LIT, 1);
        this.pen.fill(this.strand(0.62, 0.85, 0.17), EffectLook.TAR_RING, 1);
    }

    /**
     * A strand of light on the rope over {@code share} of it, {@code off} toward the light and {@code half} wide, of
     * its width.
     */
    private Path2D.Double strand(double share, double off, double half) {
        return this.way.strand(share, t -> this.rope(t * share) * half * (1 - t),
                t -> this.rope(t * share) * this.lit(t * share) * off);
    }

    /** A drip hanging {@code down} from {@code x, y}, {@code w} to each side and heavy at its end. */
    private Path2D.Double drip(double x, double y, double down, double w) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x - w * 1.3, y);
        p.quadTo(x - w * 0.8, y + down * 0.1, x - w * 0.8, y + down * 0.6);
        p.curveTo(x - w * 1.5, y + down * 1.1, x + w * 1.5, y + down * 1.1, x + w * 0.8, y + down * 0.6);
        p.quadTo(x + w * 0.8, y + down * 0.1, x + w * 1.3, y);
        p.closePath();
        return p;
    }

    /** How thick the rope of tar is at {@code t} of it, to a side: it runs together into lumps as it thins. */
    private double rope(double t) {
        return this.r * 0.66 * Math.pow(1 - t, 0.75) * (0.8 + 0.35 * Math.sin(this.way.laidAt(t) * 21) * Math.min(1, t * 3));
    }

    /**
     * Where across the way, as a share of its half width, the light from the upper left lies at {@code t} of the
     * tail.
     */
    private double lit(double t) {
        TrailShape.Place at = this.way.at(this.way.ageOf(t), 0);
        return 0.6 * FlatLight.toward(-at.backY(), at.backX());
    }

    private void cryo() {
        double room = this.way.room(ROOMY_CELLS);
        this.way.each(0.16, (k, age, t) -> {
            double grown = room * Easing.inOut(0, 0.22, t) * Math.pow(1 - t, 0.7);
            this.shard(this.way.at(age, 0), k % 2 == 0 ? 1 : -1, (0.26 + 0.2 * this.way.chance(k)) * grown, this.r * 0.6 * grown);
        });
        this.pen.fill(this.way.band(0.9, taper(this.r * 0.72, 1)), EffectLook.CRYO_ICE, 1);
        this.pen.fill(this.way.band(0.6, taper(this.r * 0.36, 1)), EffectLook.CRYO_BRIGHT, 1);
    }

    /**
     * A splinter of ice grown out of the way at {@code foot} to one side and back, split down its ridge into a lit
     * and a shaded half.
     */
    private void shard(TrailShape.Place foot, int side, double length, double wide) {
        double bx = foot.backX() * 0.89 - side * foot.backY() * 0.46;
        double by = foot.backY() * 0.89 + side * foot.backX() * 0.46;
        double[] tip = {foot.x() + bx * length, foot.y() + by * length};
        double mx = foot.x() + bx * length * 0.3;
        double my = foot.y() + by * length * 0.3;
        boolean lit = FlatLight.toward(by, -bx) < 0;
        this.pen.fill(FlatShapes.polygon(foot.xy(), new double[] {mx - by * wide, my + bx * wide}, tip),
                lit ? EffectLook.CRYO_BRIGHT : EffectLook.CRYO_EDGE, 1);
        this.pen.fill(FlatShapes.polygon(foot.xy(), new double[] {mx + by * wide, my - bx * wide}, tip),
                lit ? EffectLook.CRYO_EDGE : EffectLook.CRYO_BRIGHT, 1);
    }

    /** The light a star shell burns with, round its middle. */
    static void starlight(BlastPen pen, double laid) {
        double breath = 1 + 0.08 * Math.sin(laid * 4);
        pen.glow(0, 0, 0.5 * breath, EffectLook.FLARE_GOLD_DEEP, 0.4);
        pen.glow(0, 0, 0.24 * breath, EffectLook.FLARE_GOLD, 0.6);
    }

    private void flare() {
        this.pen.fill(this.way.band(1, taper(this.r * 0.66, 1)), EffectLook.FLARE_GOLD_DEEP, 1);
        this.pen.fill(this.way.band(0.85, taper(this.r * 0.42, 1)), EffectLook.FLARE_GOLD, 1);
        this.pen.fill(this.way.band(0.45, taper(this.r * 0.24, 1)), EffectLook.BLAST_FIRE_CORE, 1);
    }
}
