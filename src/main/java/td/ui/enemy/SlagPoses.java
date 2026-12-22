package td.ui.enemy;

import td.ui.paint.Noise;
import td.ui.render.ColossusSlagDraw;

import java.util.List;
import java.util.stream.IntStream;

/**
 * How each shape of a puddle of the Molten Core's slag lies: its pools, which its painter fills and the frame build keeps
 * off the lanes' signs.
 */
final class SlagPoses {

    /** How far beyond its radius the edge of a pool wavers. */
    static final double WAVERS = 1.12;

    private static final List<List<Pool>> POOLS = IntStream.range(0, ColossusSlagDraw.SHAPES).mapToObj(SlagPoses::poolsOf).toList();
    private static final double[] REACHES = reaches();
    /** How far from its middle a puddle of any shape reaches at most, in cells. */
    static final double FURTHEST = furthest();

    private SlagPoses() {
    }

    /** One round pool of a puddle, from the puddle's middle and in cells; its edge wavers round {@code radius}. */
    record Pool(double x, double y, double radius) {
    }

    /** The pools of a puddle of {@code shape}, the largest first: a lopsided puddle and a drop thrown off it. */
    static List<Pool> pools(int shape) {
        return POOLS.get(shape);
    }

    /** How far from its middle a puddle of {@code shape} reaches at most, in cells. */
    static double reach(int shape) {
        return REACHES[shape];
    }

    private static double[] reaches() {
        double[] reaches = new double[POOLS.size()];
        for (int shape = 0; shape < reaches.length; shape++) {
            for (Pool pool : pools(shape)) {
                reaches[shape] = Math.max(reaches[shape], Math.hypot(pool.x(), pool.y()) + pool.radius() * WAVERS);
            }
        }
        return reaches;
    }

    private static double furthest() {
        double furthest = 0;
        for (double reach : REACHES) {
            furthest = Math.max(furthest, reach);
        }
        return furthest;
    }

    private static List<Pool> poolsOf(int shape) {
        double r = shape % 2 == 1 ? 0.11 : 0.18 + 0.05 * Noise.of(shape, 1);
        double angle = Math.PI * Noise.of(shape, 2);
        return List.of(new Pool(0, 0, r), pool(r, angle, 1.15, 0.72), pool(r, angle + Math.PI * (0.8 + 0.4 * Noise.of(shape, 3)), 1.05, 0.5),
                pool(r, angle + 1.2 + Noise.of(shape, 4), 1.8, 0.3));
    }

    private static Pool pool(double r, double angle, double far, double size) {
        return new Pool(Math.cos(angle) * (far * r), Math.sin(angle) * (far * r), size * r);
    }
}
