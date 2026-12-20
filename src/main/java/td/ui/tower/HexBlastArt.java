package td.ui.tower;

import td.ui.paint.BoltShapes;
import td.ui.paint.Easing;
import td.ui.render.EffectLook;

import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * The Hexer's hit: a ball of souls come undone. Smoke uncoils over the ground from the middle out to the edge, each plume
 * rolled up at its tip, while one thin wisp winds up out of the core; then each is drawn out after its own
 * tip.
 */
final class HexBlastArt {

    private static final StruckGround GROUND = new StruckGround(EffectLook.HEX_FIELD, EffectLook.HEX_CORE, EffectLook.HEX_SMOKE);

    private static final int LEAST_PLUMES = 3;
    private static final int STEPS = 26;
    private static final int WISP_STEPS = 12;
    /** How far a plume bends on its way out and how far it rolls up at its tip, in radians, and how broad it is, in cells. */
    private static final double BENDS = 1.5;
    private static final double ROLLS_UP = 5.2;
    private static final double BROAD = 0.17;
    /** The share of a plume's way that is never smoked, so what stands in the middle stays in sight and no plumes meet. */
    private static final double CLEAR = 0.3;
    private static final double TURNS = 0.5;
    private static final double WISP_BROAD = 0.045;

    private static final Beat UNCOILS = new Beat(-0.08, 0.4);
    private static final Beat GLOWS = new Beat(0, 0.36);
    private static final Beat DRAWN_OUT = new Beat(0.32, 0.8);
    private static final Beat WISP_CLIMBS = new Beat(0.06, 0.7);
    private static final Beat WISP_LEAVES = new Beat(0.36, 0.96);
    private static final Beat GROUND_GOES = new Beat(0.56, 1);

    private final ShellBlast b;

    private HexBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast b) {
        new HexBlastArt(b).lying();
    }

    static void standing(ShellBlast b) {
        b.pen().glow(0, -0.1, b.edge(), EffectLook.HEXER_DETONATION, 0.5 * GLOWS.left(b.f()));
        new HexBlastArt(b).wisp();
    }

    private void lying() {
        GROUND.paint(this.b, this.b.edge() * UNCOILS.thrown(this.b.f()), GROUND_GOES.left(this.b.f()));
        Path2D.Double smoke = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double light = new Path2D.Double(Path2D.WIND_NON_ZERO);
        int plumes = LEAST_PLUMES + Math.floorMod(this.b.seed(), 3);
        for (int i = 0; i < plumes; i++) {
            this.plume(i, plumes, smoke, light);
        }
        this.b.pen().fill(smoke, EffectLook.HEX_SMOKE, 1);
        this.b.pen().fill(light, EffectLook.HEX_LIT, 1);
    }

    /** One plume and the light along it, from where it has come loose to its rolled-up tip. */
    private void plume(int i, int plumes, Path2D.Double smoke, Path2D.Double light) {
        double root = CLEAR + (1 - CLEAR) * DRAWN_OUT.gone(this.b.f() - 0.12 * this.b.chance(i));
        if (root >= 1) {
            return;
        }
        int side = this.b.side();
        double far = this.b.edge() * (i == 0 ? 0.9 : this.b.between(0.6, 0.88, i + 30));
        double start = (i + 0.45 * (this.b.chance(i + 40) - 0.5)) * Math.PI * 2 / plumes + this.b.chance(50) * 6;
        double rolls = ROLLS_UP * this.b.between(0.75, 1.15, i + 20) * (0.55 + 0.45 * UNCOILS.gone(this.b.f()));
        double[][] way = this.rolled(start + side * TURNS * Easing.out(this.b.f()), side, rolls, far * UNCOILS.thrown(this.b.f()), root);
        double broad = BROAD * (i == 0 ? 1.15 : this.b.between(0.6, 0.95, i + 10)) * (1 - root * root)
                * Math.max(0, UNCOILS.thrown(this.b.f()));
        smoke.append(BoltShapes.band(way, t -> broad * swell(t)), false);
        AffineTransform lit = AffineTransform.getTranslateInstance(-broad * 0.22, -broad * 0.3);
        light.append(BoltShapes.band(way, t -> broad * 0.34 * swell(t)).getPathIterator(lit), false);
    }

    /** How broad a plume is {@code t} along it: full soon after its root, thin where it rolls up. */
    private static double swell(double t) {
        return Math.pow(Math.min(1, t * 3), 0.8) * (0.16 + 0.84 * Math.pow(1 - t, 0.75)) * Math.min(1, (1 - t) * 12);
    }

    /** A way out from the middle that bends more and more until it rolls up, its furthest point {@code far} out, from {@code root} on. */
    private double[][] rolled(double start, int side, double rolls, double far, double root) {
        double[][] way = new double[STEPS + 1][];
        double x = 0;
        double y = 0;
        double furthest = 1e-6;
        for (int s = 0; s <= STEPS; s++) {
            way[s] = new double[] {x, y};
            furthest = Math.max(furthest, Math.hypot(x, y));
            double t = (s + 0.5) / STEPS;
            double heading = start + side * (BENDS * t + rolls * Math.pow(t, 4));
            // It slows into its roll, so the roll is tight and still round.
            double pace = 1 - 0.72 * t * t;
            x += Math.cos(heading) * pace;
            y += Math.sin(heading) * pace;
        }
        double[][] shown = new double[STEPS + 1][];
        for (int s = 0; s <= STEPS; s++) {
            double at = STEPS * (root + (1 - root) * s / STEPS);
            int before = Math.min((int) at, STEPS - 1);
            double on = at - before;
            shown[s] = new double[] {(way[before][0] * (1 - on) + way[before + 1][0] * on) * far / furthest,
                    (way[before][1] * (1 - on) + way[before + 1][1] * on) * far / furthest};
        }
        return shown;
    }

    /**
     * The one soul let go, a thin wisp winding up beside what stands in the middle: its tip climbs, then its foot follows.
     * Never two, which over a plume make a face.
     */
    private void wisp() {
        double tip = WISP_CLIMBS.thrown(this.b.f());
        double foot = WISP_LEAVES.gone(this.b.f());
        if (tip - foot < 0.02) {
            return;
        }
        double aside = this.b.side() * this.b.core() * this.b.between(0.2, 0.5, 90);
        double high = this.b.between(0.95, 1.2, 100);
        double[][] way = new double[WISP_STEPS + 1][];
        for (int s = 0; s <= WISP_STEPS; s++) {
            double t = foot + (tip - foot) * s / WISP_STEPS;
            way[s] = new double[] {aside + 0.13 * t * Math.sin(t * 7 - this.b.f() * 5), 0.15 - high * t};
        }
        double broad = WISP_BROAD * (1 - 0.5 * foot);
        this.b.pen().fill(BoltShapes.band(way, t -> broad * Math.sin(Math.PI * Math.pow(0.04 + 0.96 * t, 0.6))),
                EffectLook.HEX_LIT, 1);
    }
}
