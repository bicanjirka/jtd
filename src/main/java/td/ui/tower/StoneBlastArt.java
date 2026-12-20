package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.EffectLook;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** The bare Burst's hit: its stone breaks, dust is pressed out over the core, and the stone's pieces are thrown off and sink. */
final class StoneBlastArt {

    private static final int PIECES = 4;
    private static final int PUFFS = 7;
    private static final int LOBES = 6;
    private static final int CORNERS = 4;

    private static final StruckGround GROUND = new StruckGround(EffectLook.CONCUSSION_GROUND, EffectLook.CONCUSSION_PIT,
            EffectLook.CONCUSSION_DUST);

    private static final Beat RUNS = new Beat(-0.08, 0.36);
    private static final Beat DUST_THINS = new Beat(0.16, 0.66);
    private static final Beat GROUND_GOES = new Beat(0.5, 1);
    private static final Beat PIECES_SINK = new Beat(0.6, 1);

    private StoneBlastArt() {
    }

    static void ground(ShellBlast b) {
        double front = b.edge() * RUNS.thrown(b.f());
        GROUND.paint(b, front, GROUND_GOES.left(b.f()));
        for (int i = 0; i < PUFFS; i++) {
            puff(b, i);
        }
    }

    /** One of the puffs of dust knocked out along the ground, thinning away by the core's rim. */
    private static void puff(ShellBlast b, int i) {
        double angle = (i + 0.7 * b.chance(i + 60)) * Math.PI * 2 / PUFFS + b.chance(69) * 6;
        double[] at = BlastShapes.at(angle, b.core() * b.between(0.6, 0.9, i + 70) * RUNS.thrown(b.f()));
        double grown = RUNS.thrown(b.f());
        double r = b.core() * b.between(0.2, 0.42, i + 80) * grown * DUST_THINS.left(b.f() - 0.1 * b.chance(i + 90));
        if (r > 0.01) {
            lump(b, i, at[0], at[1], r, EffectLook.CONCUSSION_BACK);
            lump(b, i, at[0] - r * 0.14, at[1] - r * 0.2, r * 0.6, EffectLook.CONCUSSION_DUST);
        }
    }

    private static void lump(ShellBlast b, int i, double x, double y, double r, EffectLook tone) {
        Path2D.Double dust = BlastShapes.heap(r, r * 0.3, 0.85, LOBES, b.f() * 5, b.seed() + i);
        dust.transform(AffineTransform.getTranslateInstance(x, y));
        b.pen().fill(dust, tone, 1);
    }

    static void standing(ShellBlast b) {
        for (int i = 0; i < PIECES; i++) {
            double angle = (i + 0.8 * b.chance(i)) * Math.PI * 2 / PIECES + b.chance(9) * 6;
            double k = Easing.clamp01(b.f() / b.between(0.55, 0.8, i + 10));
            double[] at = BlastShapes.thrown(angle, b.core() * b.between(0.55, 1.05, i + 20), b.between(0.25, 0.5, i + 30), k, 0.8);
            double r = b.between(0.09, 0.16, i + 40) * PIECES_SINK.left(b.f());
            double turn = b.chance(i + 50) * 6 + 5 * Easing.out(k) * (i % 2 == 0 ? 1 : -1);
            piece(b.pen(), at[0], at[1], r, turn, b.seed() + i);
        }
    }

    /** A broken piece of stone: its shaded whole, and its lit face toward the upper left. */
    private static void piece(BlastPen pen, double x, double y, double r, double turn, int kind) {
        if (r > 0.01) {
            pen.fill(shard(x, y, r, turn, kind), EffectLook.CONCUSSION_PIT, 1);
            pen.fill(shard(x - r * 0.14, y - r * 0.18, r * 0.74, turn, kind), EffectLook.CONCUSSION_DUST, 1);
        }
    }

    private static Shape shard(double x, double y, double r, double turn, int kind) {
        double[][] corners = new double[CORNERS][];
        for (int c = 0; c < CORNERS; c++) {
            double[] at = BlastShapes.at(turn + c * Math.PI * 2 / CORNERS, r * (0.45 + 0.85 * Noise.of(kind, c)));
            corners[c] = new double[] {x + at[0], y + at[1]};
        }
        return FlatShapes.polygon(corners);
    }
}
