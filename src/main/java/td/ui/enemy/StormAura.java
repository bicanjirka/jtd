package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BoltShapes;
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
 * The storm twins' light: the Thunder's a cloud lying on the ground with the lightning inside it, the Lightning's the
 * forks it burns into the ground. Their waves are one thunderclap: forks first, then the clap rolling out as cloud, the
 * Thunder's mostly cloud and the Lightning's mostly forks. In its last phase each has taken what was the other's.
 */
final class StormAura implements BossAura {

    private static final Color BOLT = new Color(0xF6F8FF);
    private static final Color CLOUD = new Color(0x55648F);
    private static final Color CLOUD_LIT = new Color(0x9DADD9);
    private static final Color CLOUD_DARK = new Color(0x2B3450);
    private static final Color CHARGE = new Color(0xB9A2FF);

    private final BossLook look;
    private final boolean thunder;

    StormAura(EnemyLook look) {
        this.look = BossLooks.of(look);
        this.thunder = look == EnemyLook.THUNDER;
    }

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.85, this.look.light(last), 0.4);
        if (this.thunder || last) {
            double wide = this.thunder ? r : r * 0.8;
            AuraShapes.fill(g2, CLOUD, 0.5, cloud(0, 0, wide, 0));
            AuraShapes.fill(g2, CLOUD_LIT, 0.4, cloud(-r * 0.05, -r * 0.08, wide * 0.64, 9));
        }
        if (!this.thunder || last) {
            Path2D.Double forks = AuraShapes.path();
            int n = this.thunder ? 6 : 8;
            for (int i = 0; i < n; i++) {
                double angle = (i + 0.4 * Noise.of(i)) * EnemyEffects.TAU / n;
                fork(forks, 0, 0, i, angle, r * 0.12, r * (0.66 + 0.34 * Noise.of(i + 10)), r * 0.055, 1);
            }
            AuraShapes.fill(g2, last ? BOLT : CHARGE, 1, forks);
        }
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        // A flicker now and then: one fork of its charge, there a moment and gone, never a flash.
        double beat = light.seconds() * 0.9;
        int which = (int) Math.floor(beat);
        double age = beat - which;
        if (age < 0.12 && (this.thunder || light.last())) {
            Path2D.Double fork = AuraShapes.path();
            double angle = Noise.of(which * 3 + 1) * EnemyEffects.TAU;
            double r = light.radius();
            fork(fork, light.x(), light.y(), which, angle, r * 0.15, r * 0.85, r * 0.04, Math.min(1, age * 25));
            AuraShapes.fill(g2, BOLT, shows * (1 - age / 0.12), fork);
        }
    }

    /** A cloud lying round ({@code x, y}): puffs round a full middle. */
    private static Path2D.Double cloud(double x, double y, double r, int seed) {
        Path2D.Double path = AuraShapes.path();
        AuraShapes.addDisc(path, x, y, r * 0.62);
        for (int i = 0; i < 9; i++) {
            double angle = (i + 0.4 * Noise.of(i + seed)) * EnemyEffects.TAU / 9;
            double[] at = AuraShapes.round(x, y, angle, r * 0.62);
            AuraShapes.addDisc(path, at[0], at[1], r * (0.24 + 0.14 * Noise.of(i + seed + 30)));
        }
        return path;
    }

    /** A fork of lightning along {@code angle}, {@code half} wide at its root, with two branches; {@code grown} of it is there. */
    private static void fork(Path2D into, double x, double y, int seed, double angle, double from, double to, double half, double grown) {
        double length = (to - from) * grown;
        double[][] joints = jagged(AuraShapes.round(x, y, angle, from), angle, length, seed, 7);
        into.append(BoltShapes.band(joints, t -> half * Math.min(1, 0.15 + t * 5) * (1 - 0.85 * t)), false);
        for (int b = 0; b < 2; b++) {
            double turned = angle + (b == 0 ? 0.65 : -0.6) * (seed % 2 == 0 ? 1 : -1);
            double[][] branch = jagged(joints[2 + b * 2], turned, length * (0.34 - 0.1 * b), seed + 40 + b, 4);
            into.append(BoltShapes.band(branch, t -> half * 0.55 * (1 - t)), false);
        }
    }

    private static double[][] jagged(double[] root, double angle, double length, int seed, int count) {
        double[][] joints = new double[count][];
        for (int k = 0; k < count; k++) {
            double along = length * (k + (k == 0 || k == count - 1 ? 0 : 0.5 * Noise.of(seed * 7 + k + 3) - 0.25)) / (count - 1);
            double aside = k == 0 ? 0 : (k % 2 == 0 ? 1 : -1) * (0.35 + 0.65 * Noise.of(seed * 11 + k)) * length * 0.07;
            joints[k] = new double[] {root[0] + Math.cos(angle) * along - Math.sin(angle) * aside,
                root[1] + Math.sin(angle) * along + Math.cos(angle) * aside};
        }
        return joints;
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                if (this.thunder) {
                    clap(g2, wave, 10, 0.5 * cell, t, 0.7);
                } else {
                    forks(g2, wave, 5, 0.1 * cell, t * 1.4, 0);
                }
            }
            case GATHERS -> gather(g2, wave, cell);
            case BURSTS -> {
                banks(g2, wave, this.thunder ? 7 : 5, cell, t);
                forks(g2, wave, this.thunder ? 7 : 11, 0.2 * cell, t * 2, 0);
            }
            case SHIELD_BREAKS -> {
                banks(g2, wave, 5, cell / 2, t);
                forks(g2, wave, 8, 0.15 * cell, t * 1.8, 20);
            }
            case FALLS -> {
                banks(g2, wave, this.thunder ? 8 : 6, cell, t);
                forks(g2, wave, this.thunder ? 5 : 7, 0.13 * cell, t * 2, 0);
            }
        }
    }

    /** Forks that strike out along the ground at once and go dark from their roots. */
    private static void forks(Graphics2D g2, BossWaveDraw wave, int n, double half, double t, int seed) {
        if (t < 0 || t >= 1) {
            return;
        }
        Path2D.Double path = AuraShapes.path();
        double grown = Easing.out(Math.min(1, t * 4));
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.6 * Noise.of(i + seed)) * EnemyEffects.TAU / n + seed;
            double to = wave.reach() * (0.6 + 0.4 * Noise.of(i + seed + 5));
            fork(path, wave.x(), wave.y(), i + seed, angle, to * 0.7 * Easing.inOut(0.3, 1, t), to, half * (1 - 0.6 * t), grown);
        }
        Glows.paint(g2, wave.x(), wave.y(), wave.reach() * 0.3, BOLT, 0.7 * (1 - t) * (1 - t));
        AuraShapes.fill(g2, BeingPainter.mix(CLOUD_LIT, BOLT, 1 - t), 1 - t * t, path);
    }

    /** The clap over the board: banks of cloud rolling out apart, each a few puffs, thinning as they go. */
    private static void banks(Graphics2D g2, BossWaveDraw wave, int n, int cell, double t) {
        Path2D.Double body = AuraShapes.path();
        Path2D.Double lit = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i + 80)) * EnemyEffects.TAU / n;
            double far = cell + wave.reach() * (0.55 + 0.35 * Noise.of(i + 81)) * Easing.out(t);
            double size = cell * (0.8 + 0.4 * Noise.of(i + 82)) * (1 - 0.4 * t) * Easing.out(Math.min(1, t * 3));
            for (int k = -1; k <= 1; k++) {
                double[] at = AuraShapes.round(wave.x(), wave.y(), angle + k * size * 0.9 / far, far - Math.abs(k) * size * 0.3);
                double own = size * (k == 0 ? 1 : 0.72);
                AuraShapes.addDisc(body, at[0], at[1], own);
                AuraShapes.addDisc(lit, at[0] - own * 0.12, at[1] - own * 0.24, own * 0.72);
            }
        }
        double shows = Math.min(1, t * 6) * Math.min(1, 2.5 * (1 - Easing.inOut(0.25, 1, t)));
        AuraShapes.fill(g2, CLOUD, 0.75 * shows, body);
        AuraShapes.fill(g2, CLOUD_LIT, 0.75 * shows, lit);
    }

    /** The clap: one bank of cloud rolled out in a ring, thinning the further it has come. */
    private static void clap(Graphics2D g2, BossWaveDraw wave, int n, double puff, double t, double strength) {
        double front = wave.reach() * (0.06 + 0.94 * Easing.out(t));
        // As many puffs as touch their neighbours, so the bank never falls into beads nor swells over the board.
        double size0 = Math.min(front * 0.5, puff);
        int count = Math.max(n, (int) Math.ceil(EnemyEffects.TAU * front / (size0 * 1.3)));
        double step = EnemyEffects.TAU / count;
        Path2D.Double body = AuraShapes.path();
        Path2D.Double lit = AuraShapes.path();
        for (int i = 0; i < count; i++) {
            double angle = (i + 0.5 * Noise.of(i + 90)) * step;
            double size = size0 * (0.75 + 0.4 * Noise.of(i + 95));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, front - size * (0.8 + 0.5 * Noise.of(i + 99)));
            AuraShapes.addDisc(body, at[0], at[1], size);
            AuraShapes.addDisc(lit, at[0] - size * 0.12, at[1] - size * 0.24, size * 0.74);
        }
        double shows = strength * Math.min(1, 2.2 * (1 - t)) * (1 - 0.45 * t);
        AuraShapes.fill(g2, CLOUD, 0.62 * shows, body);
        AuraShapes.fill(g2, CLOUD_LIT, 0.62 * shows, lit);
    }

    /** The sky drawn in: clouds rolling together over it, arcs leaping between them as they close. */
    private static void gather(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        int n = 13;
        double[][] at = new double[n][];
        Path2D.Double dark = AuraShapes.path();
        Path2D.Double lit = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double in = Easing.inOut(Math.min(1, t * 1.25 - 0.25 * Noise.of(i + 12)));
            double far = wave.reach() * (1.1 + 0.3 * Noise.of(i + 17)) * (1 - in) + cell * (0.95 + 0.4 * Noise.of(i + 18)) * in;
            at[i] = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i + 14)) * EnemyEffects.TAU / n + 0.9 * in, far);
            double size = cell * (0.3 + 0.45 * t) * (0.7 + 0.5 * Noise.of(i + 16)) * Math.min(1, t * 5);
            AuraShapes.addDisc(dark, at[i][0], at[i][1], size);
            AuraShapes.addDisc(lit, at[i][0] - size * 0.15, at[i][1] - size * 0.25, size * 0.62);
        }
        AuraShapes.fill(g2, CLOUD_DARK, 0.85, dark);
        AuraShapes.fill(g2, CLOUD, 0.9, lit);
        Path2D.Double arcs = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double leaps = Math.sin(t * 34 + i * 2.4);
            if (t > 0.6 && leaps > 0.45) {
                double[] to = at[(i + 1) % n];
                double dx = to[0] - at[i][0];
                double dy = to[1] - at[i][1];
                double half = 0.07 * cell * (0.4 + t) * (leaps - 0.45) / 0.55;
                arcs.append(BoltShapes.band(jagged(at[i], Math.atan2(dy, dx), Math.hypot(dx, dy), i, 5), _ -> half), false);
            }
        }
        AuraShapes.fill(g2, BOLT, 0.95, arcs);
    }
}
