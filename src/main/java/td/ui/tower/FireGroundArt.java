package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * What a shell of powder does to the ground: its fire runs out over the core and burns out from behind, and its shock goes on
 * to the edge. A Normal's is a hit and gone. A Heavy breaks the ground of its core into plates, fire in the cracks.
 */
final class FireGroundArt {

    private static final int LOBES = 11;

    // The hit, the same for both.
    private static final Beat FRONT_RUNS = new Beat(0, 0.28);
    private static final Beat WALL_RUNS = new Beat(0, 0.2);

    private static final Beats NORMAL = new Beats(new Beat(0.02, 0.5), new Beat(0.28, 0.5), new Beat(0.2, 0.5), new Beat(0.4, 0.85));
    private static final Beats HEAVY = new Beats(new Beat(0.06, 0.55), new Beat(0.42, 0.58), new Beat(0.3, 0.8), new Beat(0.68, 1));

    private static final Beat CRACKS_OPEN = new Beat(0.05, 0.45);
    private static final Beat CRACKS_COOL = new Beat(0.1, 0.9);
    /** How wide the cracks are, as a share of the core, and how much lighter than the last one plate may be. */
    private static final double CRACK = 0.1;
    private static final double LIGHTER = 0.16;
    /** How long a plate takes to burn bare from the rim in, and how far the fire shrinks back onto the plates meanwhile. */
    private static final double BARES_FOR = 0.1;
    private static final Beat SHRINKS_BACK = new Beat(0.31, 0.42);
    private static final double SHRUNK = 0.1;

    private final ShellBlast b;
    private final Beats beats;

    private FireGroundArt(ShellBlast b, Beats beats) {
        this.b = b;
        this.beats = beats;
    }

    static void normal(ShellBlast blast) {
        blast.lying(NORMAL.ground.left(blast.f()), b -> {
            FireGroundArt art = new FireGroundArt(b, NORMAL);
            b.struck(art.front(), EffectLook.BLAST_REACH, 0.3, EffectLook.BLAST_SCORCH, 0.6);
            art.shock(0.035, 0.1);
            art.wall(1);
        });
    }

    static void heavy(ShellBlast blast) {
        blast.lying(HEAVY.ground.left(blast.f()), b -> {
            FireGroundArt art = new FireGroundArt(b, HEAVY);
            b.struck(art.front(), EffectLook.BLAST_REACH, 0.55, EffectLook.BLAST_SCORCH, 1);
            art.dust();
            art.shock(0.05, 0.22);
            art.broken();
        });
    }

    private double front() {
        return this.b.edge() * (0.2 + 0.8 * FRONT_RUNS.thrown(this.b.f()));
    }

    /** The shock as a ring at its front, {@code young} cells wider as it sets out than it ends. */
    private void shock(double wide, double young) {
        double f = this.b.f();
        this.b.pen().ring(this.front(), wide + young * FRONT_RUNS.left(f), BlastPen.through(f * 1.1, FireballArt.COOLING),
                0.9 * this.beats.shock.left(f));
    }

    /** A Heavy's thick front: what it has torn off the ground, in lobes behind its shock, left lying inside the edge. */
    private void dust() {
        double f = this.b.f();
        double front = this.front();
        double thick = this.b.edge() * 0.2 * (1 - 0.45 * f);
        this.b.pen().fill(BlastShapes.ring(new Path2D.Double(BlastPen.circle(0, 0, front)),
                BlastShapes.heap(Math.max(0.05, front - thick), 0.09, 1, LOBES + 6, f * 5, Math.floorMod(this.b.seed(), 5))),
                BeingPainter.mix(BlastPen.color(EffectLook.BLAST_FIRE_DEEP), BlastPen.color(EffectLook.BLAST_SCORCH), f * 2.4), 0.85);
    }

    /**
     * The core's burnt ground broken, the fire under it showing longest in the cracks. The fire over it goes plate by plate,
     * each in its own moment, so what is left of its rim is never one glowing arc.
     */
    private void broken() {
        double f = this.b.f();
        double out = Math.min(this.b.core(), this.front());
        double cooled = CRACKS_COOL.even(f);
        double gap = CRACK * this.b.core() * CRACKS_OPEN.thrown(f);
        this.b.pen().fill(BlastPen.circle(0, 0, out), BlastPen.through(0.4 + 0.5 * cooled, FireballArt.COOLING), 1);
        List<Path2D.Double> plates = BrokenGround.plates(this.b, out, gap);
        for (int i = 0; i < plates.size(); i++) {
            this.plate(plates.get(i), i);
        }
        this.b.pen().ring(out, 0.06 * out, BlastPen.color(EffectLook.BLAST_REACH), 1);
        this.wall(1 - SHRUNK * SHRINKS_BACK.gone(f));
        for (int i = 0; i < plates.size(); i++) {
            double bare = Easing.out((f - this.b.between(0.305, 0.32, i + 540)) / BARES_FOR);
            if (bare > 0) {
                this.plate(bared(plates.get(i), out, bare), i);
            }
        }
    }

    private void plate(Path2D.Double plate, int i) {
        this.b.pen().fill(plate, BeingPainter.mix(BlastPen.color(EffectLook.BLAST_SCORCH), BlastPen.color(EffectLook.BLAST_REACH),
                LIGHTER * (i % 3)), 1);
    }

    /** {@code share} of {@code plate}, growing from the rim {@code out} from the middle, or from its own middle where it has no rim. */
    private static Path2D.Double bared(Path2D.Double plate, double out, double share) {
        Rectangle2D round = plate.getBounds2D();
        double[] rim = BlastShapes.at(Math.atan2(round.getCenterY(), round.getCenterX()), out * 0.97);
        boolean reached = plate.contains(rim[0], rim[1]);
        double x = reached ? rim[0] : round.getCenterX();
        double y = reached ? rim[1] : round.getCenterY();
        AffineTransform growing = AffineTransform.getTranslateInstance(x, y);
        growing.scale(share, share);
        growing.translate(-x, -y);
        return new Path2D.Double(plate, growing);
    }

    /** The fire over {@code share} of the core: hot at its front, which the red behind it eats up until only burnt ground is left. */
    private void wall(double share) {
        double f = this.b.f();
        double reach = this.b.core() * (0.25 + 0.75 * WALL_RUNS.thrown(f)) * 0.92 * share;
        double burnt = 0.97 * this.beats.burnsOut.even(f);
        double deep = Math.max(burnt, 0.45 + 0.55 * this.beats.burnsOut.even(f + 0.04));
        double fire = Math.max(deep, 0.75 + 0.25 * this.beats.burnsOut.even(f));
        this.band(reach, 1, fire, 0, BlastPen.through(0.1 + f * 0.7, FireballArt.COOLING));
        this.band(reach, fire, deep, 2, BlastPen.color(EffectLook.BLAST_FIRE));
        this.band(reach, deep, burnt, 4, BlastPen.color(EffectLook.BLAST_FIRE_DEEP));
    }

    private void band(double reach, double outer, double inner, int kind, Color tone) {
        double f = this.b.f();
        double there = this.beats.wall.left(f) * Easing.inOut((outer - inner) / 0.04);
        if (there > 0) {
            double lobe = 0.085 * this.b.core();
            int own = kind + Math.floorMod(this.b.seed(), 7);
            this.b.pen().fill(BlastShapes.ring(BlastShapes.heap(reach * outer, lobe, 1, LOBES, f * 8, own),
                    BlastShapes.heap(reach * inner * 0.97, lobe * inner, 1, LOBES, f * 8, own + 2)), tone, there);
        }
    }

    /** When a shell's fire burns out from behind, and when what is left of it, its shock and its ground go. */
    private record Beats(Beat burnsOut, Beat wall, Beat shock, Beat ground) {
    }
}
