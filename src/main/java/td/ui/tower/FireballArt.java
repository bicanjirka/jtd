package td.ui.tower;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * What a shell of powder throws up: a white-hot ball, the rolling puffs that come out of it, and embers. The fireball heaves
 * up, slumps under its own weight and comes apart into a few large dark pieces, which roll away from the middle and thin out.
 */
final class FireballArt {

    /** A shell's fire from white heat to its last dull red. */
    static final List<EffectLook> COOLING = List.of(EffectLook.BLAST_FIRE_CORE, EffectLook.BLAST_FIRE_HOT, EffectLook.BLAST_FIRE,
            EffectLook.BLAST_FIRE_DEEP, EffectLook.BLAST_COOLED, EffectLook.BLAST_SPENT);

    private static final Beat BALL_SWELLS = new Beat(0, 0.12);
    private static final Beat PUFFS_COME_OUT = new Beat(-0.02, 0.28);
    private static final Beat BALL_GOES = new Beat(0.06, 0.2);
    private static final Beat GLOWS = new Beat(0, 0.45);
    private static final Beat HEAVES_UP = new Beat(0, 0.3);
    private static final Beat SLUMPS = new Beat(0.28, 0.7);
    private static final Beat PARTS = new Beat(0.3, 1);
    private static final double THINS = 0.56;
    private static final double THINS_FOR = 0.3;

    /** How far back along its way an ember's tail ends, as a share of its flight. */
    private static final double TAIL = 0.2;
    /** How far the fireball with its parting pieces reaches from the ground point, in its own half widths. */
    private static final double REACH = 3.2;
    /** How a fireball grows with its blast's core, and how small and large it may get against that of a core of one cell. */
    private static final double OF_CORE = 0.75;
    private static final double SMALLEST = 0.8;
    private static final double LARGEST = 1.5;
    /** How far to a side a ball goes up, as a share of itself. */
    private static final double LEANS = 0.25;
    /** The ball's tones, each within the last, as shares of it: the white heat is only its heart. */
    private static final double HOT = 0.84;
    private static final double WHITE = 0.5;

    /** The puffs, farthest first; those that go off the same way make one piece. */
    private static final List<Puff> PUFFS = List.of(
            new Puff(new Vec2(0.12, 1.15), 0.5, new Vec2(0.1, 0.45), 0.08),
            new Puff(new Vec2(-0.5, 0.86), 0.48, new Vec2(-0.5, 0.35), 0.05),
            new Puff(new Vec2(0.6, 0.78), 0.46, new Vec2(0.55, 0.3), 0.06),
            new Puff(new Vec2(-0.82, 0.34), 0.42, new Vec2(-0.75, -0.02), 0.02),
            new Puff(new Vec2(0.86, 0.3), 0.4, new Vec2(0.8, -0.05), 0.01),
            new Puff(new Vec2(0.04, 0.6), 0.62, new Vec2(0.08, 0.42), 0.02),
            new Puff(new Vec2(-0.42, 0.12), 0.5, new Vec2(-0.7, -0.08), 0.02),
            new Puff(new Vec2(0.46, 0.06), 0.48, new Vec2(0.75, -0.1), 0.01));
    /** From this puff on they are the fireball's middle, which it always has. */
    private static final int MIDDLE = 5;
    /** How far a puff lies off its place at most, and how much its size wanders, as shares of the ball and of itself. */
    private static final double ASIDE = 0.14;
    private static final double WANDERS = 0.5;

    static final Size NORMAL = new Size(0.44, 0.25, 0.4, new Embers(7, 0.4));
    static final Size HEAVY = new Size(0.9, 0.45, 0.85, new Embers(14, 0.9));
    static final Size SHRAPNEL = new Size(0.5, 0.35, 0.35, new Embers(0, 0));

    private final ShellBlast b;
    private final Size size;
    private final double ball;

    private FireballArt(ShellBlast b, Size size) {
        this.b = b;
        this.size = size;
        this.ball = size.ball * Math.clamp(1 + OF_CORE * (b.core() - 1), SMALLEST, LARGEST);
    }

    static void standing(ShellBlast b, Size size) {
        new FireballArt(b, size).standing();
    }

    private void standing() {
        double f = this.b.f();
        BlastPen pen = this.b.pen();
        double high = this.middle();
        pen.glow(0, -high, this.ball * 3.2, EffectLook.BLAST_FIRE_HOT, 0.6 * GLOWS.left(f));
        this.embers();
        if (f <= THINS) {
            this.puffs(pen.g());
        } else {
            double reach = this.ball * REACH;
            ThinningLayer.paint(pen.g(), new Rectangle2D.Double(-reach, -reach, reach * 2, reach * 1.5), this::puffs);
        }
        double r = this.ball * (0.7 + 0.4 * BALL_SWELLS.thrown(f)) * BALL_GOES.left(f);
        this.burst(r, 9, EffectLook.BLAST_FIRE);
        this.burst(r * HOT, 8, EffectLook.BLAST_FIRE_HOT);
        this.burst(r * WHITE, 6, EffectLook.BLAST_FIRE_CORE);
    }

    /** One tone of the ball, {@code r} large, its edge bulging where the puffs are about to break out of it. */
    private void burst(double r, int lobes, EffectLook tone) {
        this.b.pen().burst(this.ball * this.b.between(-LEANS, LEANS, 330), this.middle() + (this.ball - r) * 0.12, r, lobes,
                this.b.f() * 20, Math.floorMod(this.b.seed(), 11) + lobes, tone);
    }

    /** How high the middle of the fireball is over the ground. */
    private double middle() {
        return this.ball * 0.45 + this.size.climb * HEAVES_UP.thrown(this.b.f()) * (1 - 0.6 * SLUMPS.gone(this.b.f()));
    }

    private void puffs(Graphics2D g) {
        double f = this.b.f();
        double out = PUFFS_COME_OUT.thrown(f);
        double parted = PARTS.gone(f);
        double squashed = 1 - 0.25 * SLUMPS.gone(f);
        double side = this.ball * this.b.side();
        for (int i = 0; i < PUFFS.size(); i++) {
            Puff puff = PUFFS.get(i);
            double left = 1 - Easing.inOut((f - THINS - puff.late) / THINS_FOR);
            if (left <= 0 || i < MIDDLE && this.b.chance(i + 300) > this.size.outer) {
                continue;
            }
            double wobble = this.b.chance(i) - 0.5;
            double r = this.ball * puff.size * (0.6 + 0.5 * out) * (1 - 0.18 * parted) * (1 + WANDERS * wobble);
            double across = puff.out.x() + this.b.between(-ASIDE, ASIDE, i + 310);
            double up = puff.out.y() + this.b.between(-ASIDE, ASIDE, i + 320);
            double x = side * (across * out * (1 + 0.15 * f) + puff.drift.x() * parted);
            double y = -this.middle() - this.ball * ((up - 0.45) * out * 0.85 * squashed + puff.drift.y() * parted);
            double cooled = Easing.clamp01(f * 1.45 - 0.05 - 0.22 * up + 0.1 * wobble);
            FlatPuff.paint(g, x, y, r, BlastPen.through(cooled + 0.42, COOLING), BlastPen.through(cooled + 0.2, COOLING),
                    BlastPen.through(cooled, COOLING), left);
        }
    }

    /** Burning pieces thrown out between the core and the edge, each burning up as it flies. */
    private void embers() {
        int n = this.size.embers.count;
        for (int i = 0; i < n; i++) {
            double k = Easing.clamp01((this.b.f() - 0.02) / this.b.between(0.4, 0.7, i + 40));
            if (k <= 0 || k >= 1) {
                continue;
            }
            double angle = (i + this.b.chance(i + 60)) * Math.PI * 2 / n;
            double far = this.b.between(this.b.core(), this.b.edge(), i + 80);
            double high = this.size.embers.high * this.b.between(0.5, 1.5, i + 100);
            double[] head = BlastShapes.thrown(angle, far, high, k);
            double[] tail = BlastShapes.thrown(angle, far, high, Math.max(0, k - TAIL * (1 - k * 0.5)));
            this.b.pen().fill(FlatShapes.sliver(tail[0], tail[1], head[0], head[1], 0.12 * (1 - k * k)), BlastPen.through(k * 0.7, COOLING), 1);
        }
    }

    /**
     * A shell's fireball in cells: its half width over a core of one cell, how high it heaves, how likely it has each of the
     * puffs round its middle, and the embers it throws.
     */
    record Size(double ball, double climb, double outer, Embers embers) {
    }

    /** How many embers fly, and how high about. */
    record Embers(int count, double high) {
    }

    /**
     * One puff of the fireball, in its half widths, up counted from the ground: where it rolls out to, how large it is, where
     * it drifts as the fireball parts, and how late it thins out.
     */
    private record Puff(Vec2 out, double size, Vec2 drift, double late) {
    }
}
