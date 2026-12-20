package td.ui.tower;

import td.ui.paint.BoltShapes;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The Stormcaller's hit: a charge let go into the ground. Lightning leaps from its middle out to the edge, branching as it
 * goes; then every bolt runs out of the ground after its own tip, and is gone at the rim.
 */
final class StormBlastArt {

    private static final int BOLTS = 5;
    private static final int JOINTS = 7;
    /** No joint is drawn nearer than this, in pieces between joints, to an end that runs past it. */
    private static final double LEAST_PIECE = 0.15;
    private static final int BALL_POINTS = 7;
    /** How broad a bolt is at its root in cells, and its white heart against it. */
    private static final double BROAD = 0.09;
    private static final double HEART = 0.45;
    /** A joint swings this much of the bolt's length aside, and writhes by this share of that. */
    private static final double SWING = 0.15;
    private static final double WRITHES = 0.2;
    private static final double WRITHES_FAST = 16;

    private static final StruckGround GROUND = new StruckGround(EffectLook.STORM_FIELD, EffectLook.STORM_CORE, EffectLook.STORM_BLAST);

    private static final Beat LEAPS = new Beat(-0.08, 0.2);
    private static final Beat FLASHES = new Beat(0, 0.3);
    private static final Beat BALL_BURNS_OUT = new Beat(0.02, 0.42);
    private static final Beat RUNS_OUT = new Beat(0.22, 0.9);
    private static final Beat GROUND_GOES = new Beat(0.5, 1);

    private final ShellBlast b;

    private StormBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast b) {
        new StormBlastArt(b).lying();
    }

    static void standing(ShellBlast b) {
        b.pen().glow(0, 0, b.edge() * 1.1, EffectLook.STORM_BLAST, 0.6 * FLASHES.left(b.f()));
        new StormBlastArt(b).ball();
    }

    private void lying() {
        GROUND.paint(this.b, this.b.edge() * LEAPS.thrown(this.b.f()), GROUND_GOES.left(this.b.f()));
        Path2D.Double body = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double heart = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < BOLTS; i++) {
            this.bolt(i, body, heart);
        }
        this.b.pen().fill(body, EffectLook.STORM_BLAST, 1);
        this.b.pen().fill(heart, EffectLook.STORM_LIT, 1);
    }

    /** One bolt from the middle out, with a branch or two off its joints, and the white heart of each. */
    private void bolt(int i, Path2D.Double body, Path2D.Double heart) {
        double tip = LEAPS.thrown(this.b.f());
        double root = RUNS_OUT.gone(this.b.f() - 0.14 * this.b.chance(i + 20));
        if (root >= 1) {
            return;
        }
        double angle = (i + 0.8 * (this.b.chance(i) - 0.5)) * Math.PI * 2 / BOLTS + this.b.chance(60) * 6;
        double far = this.b.edge() * (i % 2 == 0 ? 0.97 : this.b.between(0.62, 0.9, i + 10));
        double broad = BROAD * this.b.between(0.7, 1.25, i + 30) * (1 - root);
        Strand main = new Strand(i * 20, angle, new double[] {0, 0}, far);
        this.strike(main, root * tip, tip, broad, body, heart);
        for (int k = 0; k < 2; k++) {
            double at = 2.0 * (k + 1) / JOINTS;
            if (root < at && this.b.chance(i * 2 + k + 40) < 0.6) {
                double[] from = this.joint(main, at * tip);
                int side = k == 0 == this.b.chance(i + 50) > 0.5 ? 1 : -1;
                Strand branch = new Strand(i * 20 + 7 * (k + 1), angle + side * this.b.between(0.45, 0.8, i * 2 + k + 70), from,
                        far * (1 - at) * this.b.between(0.45, 0.75, i * 2 + k + 55));
                this.strike(branch, Math.min(1, 1.5 * root / at) * tip, tip, broad * 0.65, body, heart);
            }
        }
    }

    /** A bolt's line: where it begins, which way it runs and how far, in cells. {@code key} tells its joints from others'. */
    private record Strand(int key, double angle, double[] root, double far) {
    }

    private void strike(Strand strand, double from, double to, double broad, Path2D.Double body, Path2D.Double heart) {
        if (to - from < 0.01) {
            return;
        }
        List<double[]> along = new ArrayList<>();
        along.add(this.joint(strand, from));
        for (int j = 1; j < JOINTS; j++) {
            if (j > from * JOINTS + LEAST_PIECE && j < to * JOINTS - LEAST_PIECE) {
                along.add(this.joint(strand, (double) j / JOINTS));
            }
        }
        along.add(this.joint(strand, to));
        double[][] joints = along.toArray(new double[0][]);
        body.append(BoltShapes.band(joints, t -> broad * (1 - 0.9 * t) * foot(from, t)), false);
        heart.append(BoltShapes.band(joints, t -> broad * HEART * Math.max(0, 1 - 1.25 * t) * foot(from, t)), false);
    }

    /** How much of its width a bolt has {@code t} along what is left of it: once it has left its root it closes to a point there. */
    private static double foot(double from, double t) {
        return Math.min(1, 1 - Math.min(1, from * 8) + t * 4);
    }

    /** A place {@code t} of the way along {@code strand}, off its line as the joints on either side of it swing. */
    private double[] joint(Strand strand, double t) {
        double at = t * JOINTS;
        int before = (int) Math.min(Math.floor(at), JOINTS - 1);
        double aside = this.swing(strand.key(), before) * (before + 1 - at) + this.swing(strand.key(), before + 1) * (at - before);
        double[] place = BlastShapes.beside(strand.angle(), strand.far() * t, strand.far() * aside);
        return new double[] {strand.root()[0] + place[0], strand.root()[1] + place[1]};
    }

    private double swing(int key, int joint) {
        if (joint == 0 || joint == JOINTS) {
            return 0;
        }
        double still = (joint % 2 == 0 ? 1 : -1) * (0.35 + 0.65 * this.b.chance(key + joint + 100));
        double writhing = Math.sin(this.b.f() * WRITHES_FAST + this.b.chance(key + joint + 200) * 6);
        return SWING * (still * (1 - WRITHES) + writhing * WRITHES);
    }

    /** The ball itself, burst open and burning down to nothing. */
    private void ball() {
        double r = 0.27 * BALL_BURNS_OUT.left(this.b.f());
        if (r > 0.01) {
            this.b.pen().fill(spiked(r * 1.25, this.b.f() * WRITHES_FAST, this.b.seed()), EffectLook.STORM_BLAST, 1);
            this.b.pen().disc(r * 0.72, EffectLook.STORM_LIT, 1);
        }
    }

    /** A ball of lightning's outline about {@code r} large, its short points growing and sinking in turn as {@code beat} goes on. */
    static Path2D.Double spiked(double r, double beat, int seed) {
        double[][] corners = new double[BALL_POINTS * 2][];
        for (int i = 0; i < corners.length; i++) {
            double angle = Math.PI * i / BALL_POINTS + beat * 0.25 + seed;
            double out = i % 2 == 0 ? 1 + 0.4 * Math.sin(beat * 1.7 + i * 2.1 + seed) : 0.68;
            corners[i] = BlastShapes.at(angle, r * out);
        }
        return FlatShapes.polygon(corners);
    }
}
