package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Talos's light: while its shell holds, the shell's plates in gold light round it; once they are gone, the ichor that
 * runs out of it. Its waves are those plates flying apart, and as it falls the last of its ichor, splashed over the floor.
 */
final class TalosAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.TALOS);
    private static final Color GOLD = LOOK.light();
    private static final Color GLINT = new Color(0xFFE28A);
    private static final Color BRONZE = BeingPainter.mix(LOOK.material().dark(), GOLD, 0.45);
    private static final Color ICHOR = LOOK.lastLight();
    private static final Color HOT = new Color(0xFFC070);
    private static final Color DEEP = new Color(0xA8301E);
    private static final int PLATES = 9;
    private static final int DROPS = 8;

    @Override
    public void light(Graphics2D g2, BossLightDraw light, int cell) {
        if (light.last()) {
            ichorPool(g2, light);
        } else {
            shell(g2, light);
        }
    }

    private static void shell(Graphics2D g2, BossLightDraw light) {
        double r = light.radius();
        double s = light.strength();
        Glows.paint(g2, light.x(), light.y(), r * 0.75, GOLD, s * 0.6);
        Plates outer = new Plates(light.x(), light.y());
        double turn = light.seconds() * 0.12;
        for (int i = 0; i < PLATES; i++) {
            outer.add(turn + i * EnemyEffects.TAU / PLATES, EnemyEffects.TAU / PLATES * 0.46, r * (0.97 + 0.02 * Math.sin(light.seconds() * 1.3 + i * 2)), r * 0.2);
        }
        outer.paint(g2, GOLD, s * 0.5, GLINT, s * 0.95);
    }

    private static void ichorPool(Graphics2D g2, BossLightDraw light) {
        double r = light.radius();
        double s = light.strength();
        double beat = Math.pow(0.5 + 0.5 * Math.sin(light.seconds() * EnemyEffects.TAU / 1.7), 3);
        Glows.paint(g2, light.x(), light.y(), r * 0.9, ICHOR, s * 0.55);
        Path2D.Double body = AuraShapes.path();
        Path2D.Double core = AuraShapes.path();
        Path2D.Double rim = AuraShapes.path();
        puddle(rim, light.x(), light.y(), r * (0.44 + 0.03 * beat), 0);
        puddle(body, light.x(), light.y(), r * (0.37 + 0.04 * beat), 0);
        glint(core, light.x(), light.y(), r * 0.3);
        for (int i = 0; i < DROPS; i++) {
            double[] at = AuraShapes.round(light.x(), light.y(), (i + 0.6 * Noise.of(i + 60)) * EnemyEffects.TAU / DROPS, r * (0.68 + 0.26 * Noise.of(i + 63)));
            double size = r * (0.06 + 0.08 * Noise.of(i + 66));
            puddle(rim, at[0], at[1], size * (1.1 + 0.1 * beat), i + 70);
            puddle(body, at[0], at[1], size * (0.8 + 0.15 * beat), i + 70);
            glint(core, at[0], at[1], size * 0.7);
        }
        AuraShapes.fill(g2, DEEP, s * 0.85, rim);
        AuraShapes.fill(g2, ICHOR, s * 0.8, body);
        AuraShapes.fill(g2, HOT, s, core);
    }

    /** The light on a puddle {@code r} wide: a crescent along its far left side. */
    private static void glint(Path2D into, double x, double y, double r) {
        double[] from = AuraShapes.round(x, y, Math.PI * 0.98, r);
        double[] to = AuraShapes.round(x, y, Math.PI * 1.55, r);
        double[] over = AuraShapes.round(x, y, Math.PI * 1.27, r * 1.42);
        double[] back = AuraShapes.round(x, y, Math.PI * 1.27, r * 0.98);
        into.moveTo(from[0], from[1]);
        into.quadTo(over[0], over[1], to[0], to[1]);
        into.quadTo(back[0], back[1], from[0], from[1]);
        into.closePath();
    }

    /** A puddle about {@code r} wide, its edge round. */
    private static void puddle(Path2D into, double x, double y, double r, int seed) {
        int n = 9;
        double[][] on = new double[n][];
        for (int i = 0; i < n; i++) {
            on[i] = AuraShapes.round(x, y, i * EnemyEffects.TAU / n, r * (0.78 + 0.44 * Noise.of(i * 3 + seed)));
        }
        into.moveTo((on[n - 1][0] + on[0][0]) / 2, (on[n - 1][1] + on[0][1]) / 2);
        for (int i = 0; i < n; i++) {
            double[] next = on[(i + 1) % n];
            into.quadTo(on[i][0], on[i][1], (on[i][0] + next[0]) / 2, (on[i][1] + next[1]) / 2);
        }
        into.closePath();
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> shield(g2, wave, 7, 0.34 * cell, t);
            case GATHERS -> gather(g2, wave, cell);
            case BURSTS -> {
                flash(g2, wave, 2.4 * cell, t * 4);
                needles(g2, wave, 22, 0.22 * cell, t);
                shield(g2, wave, 11, 1.1 * cell, t);
            }
            case SHIELD_BREAKS -> {
                flash(g2, wave, 1.6 * cell, t * 2.5);
                needles(g2, wave, 13, 0.16 * cell, t);
                shield(g2, wave, 7, 0.45 * cell, t);
            }
            case FALLS -> {
                flash(g2, wave, 3 * cell, t * 3);
                splash(g2, wave, cell, t);
                shield(g2, wave, 13, 1.1 * cell, t);
            }
        }
    }

    private static void flash(Graphics2D g2, BossWaveDraw wave, double r, double t) {
        if (t < 1) {
            Color tone = wave.last() ? HOT : GLINT;
            Glows.paint(g2, wave.x(), wave.y(), r * 1.3, tone, (1 - t) * 0.7);
            AuraShapes.fill(g2, tone, 0.9 * (1 - t), AuraShapes.star(wave.x(), wave.y(), r * (0.5 + 0.5 * Easing.out(t)), 0.35 * (1 - t), 9, 0.3));
        }
    }

    /** Plates of a round shield, gathered by tone: their faces, and the edge the light catches. */
    private static final class Plates {

        private final double x;
        private final double y;
        private final Path2D.Double faces = AuraShapes.path();
        private final Path2D.Double edges = AuraShapes.path();

        Plates(double x, double y) {
            this.x = x;
            this.y = y;
        }

        /** One round {@code middle}, {@code half} an angle to each side, from {@code out} inward by {@code wide}. */
        void add(double middle, double half, double out, double wide) {
            double[][] outer = new double[4][];
            double[][] under = new double[4][];
            double[][] inner = new double[4][];
            for (int k = 0; k < 4; k++) {
                double at = -1 + k * 2 / 3.0;
                double corner = k % 3 == 0 ? wide * 0.06 : 0;
                outer[k] = AuraShapes.round(this.x, this.y, middle + half * at, out - corner);
                under[3 - k] = AuraShapes.round(this.x, this.y, middle + half * at * 0.94, out - wide * 0.26 - corner * 0.6);
                inner[3 - k] = AuraShapes.round(this.x, this.y, middle + half * at * 0.9, out - wide + corner);
            }
            AuraShapes.add(this.faces, outer[0], outer[1], outer[2], outer[3], inner[0], inner[1], inner[2], inner[3]);
            AuraShapes.add(this.edges, outer[0], outer[1], outer[2], outer[3], under[0], under[1], under[2], under[3]);
        }

        void paint(Graphics2D g2, Color face, double faceAlpha, Color edge, double edgeAlpha) {
            AuraShapes.fill(g2, face, faceAlpha, this.faces);
            AuraShapes.fill(g2, edge, edgeAlpha, this.edges);
        }
    }

    /** A shield in {@code n} plates flying apart: whole as it leaves the body, its gaps wider the further out it is. */
    private static void shield(Graphics2D g2, BossWaveDraw wave, int n, double thick, double t) {
        double out = Easing.out(t);
        double step = EnemyEffects.TAU / n;
        Plates plates = new Plates(wave.x(), wave.y());
        for (int i = 0; i < n; i++) {
            double size = Noise.of(i + 7);
            double far = wave.reach() * (0.06 + 0.94 * out) * (1 - 0.2 * (1 - size) * t);
            double wide = Math.min(far * 0.6, thick * (0.6 + 0.4 * size) * (1 - 0.6 * t));
            plates.add((i + 0.5) * step + (Noise.of(i + 3) - 0.5) * 0.5 * t, step * (0.48 - 0.27 * out) * (0.75 + 0.25 * size), far, wide);
        }
        double shows = Math.min(1, (1 - t) * 2.2);
        plates.paint(g2, BRONZE, 0.75 * shows, GLINT, shows);
    }

    private static void needles(Graphics2D g2, BossWaveDraw wave, int n, double wide, double t) {
        Path2D.Double shape = AuraShapes.path();
        double out = Easing.out(Math.min(1, t * 1.25));
        for (int i = 0; i < n; i++) {
            double to = wave.reach() * (0.45 + 0.5 * Noise.of(i + 29)) * out;
            AuraShapes.addKite(shape, wave.x(), wave.y(), (i + 0.8 * Noise.of(i + 23)) * EnemyEffects.TAU / n, to * (0.45 + 0.5 * t), to,
                    wide * (1 - t), 0.8);
        }
        AuraShapes.fill(g2, GOLD, 1 - t * t, shape);
    }

    /** Its ichor thrown over the floor in drops: each flies, lands as a puddle, and dries away. */
    private static void splash(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double rim = AuraShapes.path();
        Path2D.Double body = AuraShapes.path();
        Path2D.Double core = AuraShapes.path();
        int n = 44;
        for (int i = 0; i < n; i++) {
            double far = wave.reach() * (0.06 + 0.8 * Math.pow((i + 0.5) / n, 0.75));
            double angle = i * 2.399963 + 0.5 * Noise.of(i + 31);
            double lands = 0.12 + 0.36 * far / wave.reach();
            double size = cell * (0.24 + 0.46 * Noise.of(i + 33) * Noise.of(i + 35) + 0.1);
            if (t < lands) {
                double flown = Easing.out(t / lands);
                AuraShapes.addKite(body, wave.x(), wave.y(), angle, far * flown * 0.8, far * flown, size * 0.7, 0.8);
                AuraShapes.addKite(core, wave.x(), wave.y(), angle, far * flown * 0.87, far * flown * 0.99, size * 0.35, 0.8);
                continue;
            }
            double lain = (t - lands) / (1 - lands);
            double wide = size * (0.6 + 0.5 * Easing.out(lain * 5)) * (1 - Easing.inOut(0.45, 1, lain));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            puddle(rim, at[0], at[1], wide, i);
            puddle(body, at[0], at[1], wide * (0.84 - 0.5 * Easing.inOut(0.3, 1, lain)), i);
            glint(core, at[0], at[1], wide * 0.62 * (1 - Easing.inOut(0.3, 0.8, lain)));
        }
        AuraShapes.fill(g2, DEEP, 0.95, rim);
        AuraShapes.fill(g2, ICHOR, 0.95, body);
        AuraShapes.fill(g2, HOT, 0.95, core);
    }

    /** Its plates of light closing in into a whole shield, and glints drawn after them. */
    private static void gather(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        double in = Easing.inOut(t);
        Path2D.Double glints = AuraShapes.path();
        for (int i = 0; i < 18; i++) {
            double run = EnemyEffects.frac(t * 2.2 + Noise.of(i + 70));
            double far = wave.reach() * (1 - run * run);
            AuraShapes.addKite(glints, wave.x(), wave.y(), (i + Noise.of(i + 75)) * EnemyEffects.TAU / 18, far, far + cell * 0.9 * run,
                    cell * 0.16 * run, 0.2);
        }
        AuraShapes.fill(g2, GLINT, 0.9 * Math.min(1, t * 2), glints);
        Plates plates = new Plates(wave.x(), wave.y());
        for (int i = 0; i < PLATES; i++) {
            plates.add((i + 0.5) * EnemyEffects.TAU / PLATES + 1.2 * in, EnemyEffects.TAU / PLATES * (0.22 + 0.27 * in),
                    wave.reach() * (1 - in) + 1.25 * cell * in, cell * (0.3 + 0.25 * in));
        }
        plates.paint(g2, BRONZE, Math.min(1, t * 2) * 0.8, GLINT, Math.min(1, t * 2));
    }
}
