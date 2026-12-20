package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.EffectLook;

import java.awt.geom.Path2D;

/**
 * A flare burning where it fell: a case tipped over in the ground, a burst of light at its end. With nobody on its
 * ground it lies still and small; stirred, its light flickers and spits sparks. Everything comes round with the phase.
 */
final class FlareArt {

    /** In shares of its size: where its case starts and where it burns, the case's half width, its light's reach out and in. */
    private static final double[] FOOT = {-0.3, 0.2};
    private static final double[] END = {0.2, -0.2};
    private static final double CASE = 0.09;
    private static final double LIGHT = 0.5;
    private static final double HEART = 0.32;
    /** How large its light is with nobody by. */
    private static final double AT_REST = 0.8;
    /** Its light's rays, long and short by turns: how many, how long a short one and a notch between two are. */
    private static final int RAYS = 8;
    private static final double SHORT_RAY = 0.72;
    private static final double NOTCH = 0.42;
    private static final double LEAST_RAY = 0.48;
    /** How often the light jumps in a phase, how far a ray jumps, round what middle, and how far the whole turns, in rays. */
    private static final int JUMPS = 25;
    private static final double RAY_JUMPS = 0.62;
    private static final double JUMPS_ROUND = 0.45;
    private static final double TURNS = 0.45;
    private static final int LIGHT_SEED = 11;
    private static final int HEART_SEED = 23;
    /** Sparks alive at once, how often each is born anew in a phase, and over which share of its time it is seen. */
    private static final int SPARKS = 3;
    private static final int BIRTHS = 7;
    private static final double SEEN = 0.85;
    /** A spark flies this far either side of the way the case points, in radians, and this far out, in shares of the flare's size. */
    private static final double SPREAD = 1.25;
    private static final double SHORTEST_FLIGHT = 0.95;
    private static final double FLIGHTS_DIFFER = 0.55;
    private static final double FLIGHT_STARTS = 0.35;
    private static final double SPARK_LONG = 0.62;
    private static final double SPARK_WIDE = 0.12;
    private static final double SPARK_FALLS = 0.22;
    private static final int WAY_SEED = 71;
    private static final int FLIGHT_SEED = 72;

    private FlareArt() {
    }

    /** A flare {@code size} cells large, {@code phase} from 0 to 1 through its burning, {@code stir} from 0 at rest to 1. */
    static void paint(BlastPen pen, double size, double phase, double stir) {
        casing(pen, size);
        double x = END[0] * size;
        double y = END[1] * size;
        if (stir > 0) {
            for (int i = 0; i < SPARKS; i++) {
                spark(pen, size, phase * BIRTHS + i / (double) SPARKS, i, stir);
            }
        }
        double large = size * (AT_REST + (1 - AT_REST) * stir);
        pen.fill(light(x, y, LIGHT * large, phase, stir, LIGHT_SEED), EffectLook.FLARE_GOLD, 1);
        pen.fill(light(x, y, HEART * large, phase, stir, HEART_SEED), EffectLook.FLARE, 1);
    }

    private static void casing(BlastPen pen, double size) {
        double wide = CASE * size;
        double[] foot = {FOOT[0] * size, FOOT[1] * size};
        double[] end = {END[0] * size, END[1] * size};
        double[] litFoot = {foot[0] - wide, foot[1] - wide};
        double[] litEnd = {end[0] - wide, end[1] - wide};
        pen.fill(FlatShapes.polygon(litFoot, litEnd, new double[] {end[0] + wide, end[1] + wide},
                new double[] {foot[0] + wide, foot[1] + wide}), EffectLook.FLARE_GOLD_DEEP, 1);
        pen.fill(FlatShapes.polygon(litFoot, litEnd, end, foot), EffectLook.FLARE_CASE, 1);
    }

    /** The {@code i}-th spark, {@code lives} lives into the phase: it flies out of the burning end, falls a little and thins away. */
    private static void spark(BlastPen pen, double size, double lives, int i, double stir) {
        int born = (int) lives;
        double life = lives - born;
        // The last life in a phase runs on into the next one's first.
        int seed = born % BIRTHS * SPARKS + i;
        double way = Math.atan2(END[1], END[0]) + SPREAD * (2 * Noise.of(WAY_SEED, seed) - 1);
        double flight = size * stir * (SHORTEST_FLIGHT + FLIGHTS_DIFFER * Noise.of(FLIGHT_SEED, seed));
        double head = flight * (FLIGHT_STARTS + (1 - FLIGHT_STARTS) * Math.sqrt(life));
        double tail = Math.max(flight * FLIGHT_STARTS, head - size * SPARK_LONG * (1 - life));
        if (life < SEEN && head > tail) {
            double falls = size * SPARK_FALLS * life * life;
            double x = END[0] * size;
            double y = END[1] * size;
            pen.fill(FlatShapes.sliver(x + Math.cos(way) * tail, y + Math.sin(way) * tail + falls / 2,
                    x + Math.cos(way) * head, y + Math.sin(way) * head + falls, size * SPARK_WIDE * (1 - life * life)),
                    EffectLook.FLARE_GOLD, 1);
        }
    }

    /** A burst of rays round {@code x, y}, its long ones {@code out} long; stirred, each jumps in length on its own. */
    private static Path2D.Double light(double x, double y, double out, double phase, double stir, int seed) {
        double at = phase * JUMPS;
        int jump = (int) at;
        double turned = stir * TURNS * (jumping(seed, at, jump) - 0.5);
        double[][] corners = new double[RAYS * 2][];
        for (int i = 0; i < RAYS; i++) {
            double ray = (i % 2 == 0 ? 1 : SHORT_RAY) + stir * RAY_JUMPS * (jumping(seed + 1 + i, at, jump) - JUMPS_ROUND);
            corners[2 * i] = cornerAt(x, y, out * Math.max(LEAST_RAY, ray), i + 0.5 + turned);
            corners[2 * i + 1] = cornerAt(x, y, out * NOTCH, i + 1 + turned);
        }
        return FlatShapes.polygon(corners);
    }

    /** A figure from 0 to 1 that is a new one at every jump and runs straight from one to the next. */
    private static double jumping(int seed, double at, int jump) {
        double from = Noise.of(seed, jump % JUMPS);
        double to = Noise.of(seed, (jump + 1) % JUMPS);
        return from + (to - from) * (at - jump);
    }

    private static double[] cornerAt(double x, double y, double out, double ray) {
        double angle = Math.TAU * ray / RAYS;
        return new double[] {x + Math.cos(angle) * out, y + Math.sin(angle) * out};
    }
}
