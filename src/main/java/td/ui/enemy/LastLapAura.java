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
 * The Last Lap's light: the lanes of a running track curving round it, with chevrons racing along them, faster each
 * phase. Chevrons rush in as it turns and streak out at the start of a lap; as it falls, streamers and paper are
 * thrown over the board.
 */
final class LastLapAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.LAST_LAP);
    private static final Color GOLD = LOOK.material().lit();
    private static final Color TRACK = BeingPainter.mix(LOOK.light(), LOOK.dark(), 0.55);
    private static final Color RUBBER = new Color(0x1E1E22);
    private static final Color HUB = new Color(0xB8BCC4);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.5);
        Path2D.Double lanes = AuraShapes.path();
        int n = last ? 3 : 2 + (int) Math.round(stage);
        for (int lane = 0; lane < n; lane++) {
            double out = r * (0.5 + 0.15 * lane);
            for (int i = 0; i < 14; i++) {
                double from = i * EnemyEffects.TAU / 14;
                AuraShapes.add(lanes, AuraShapes.arc(0, 0, out - r * 0.03, out, from, from + EnemyEffects.TAU / 14 * 0.62));
            }
        }
        AuraShapes.fill(g2, last ? LOOK.lastLight() : TRACK, 0.8, lanes);
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        double speed = 0.5 + 0.9 * light.stage();
        Path2D.Double chevrons = AuraShapes.path();
        for (int i = 0; i < 6; i++) {
            double lane = r * (0.575 + 0.15 * (i % 2));
            chevron(chevrons, light.x(), light.y(), lane, light.seconds() * speed + i * EnemyEffects.TAU / 6, r * 0.1);
        }
        AuraShapes.fill(g2, light.last() ? Color.WHITE : GOLD, shows, chevrons);
    }

    /** A chevron running round ({@code x, y}) {@code lane} out, pointing the way it runs. */
    private static void chevron(Path2D into, double x, double y, double lane, double at, double size) {
        double step = size / lane;
        AuraShapes.add(into, AuraShapes.round(x, y, at + step, lane), AuraShapes.round(x, y, at - step * 0.2, lane + size * 0.75),
                AuraShapes.round(x, y, at - step * 0.7, lane + size * 0.75), AuraShapes.round(x, y, at + step * 0.3, lane),
                AuraShapes.round(x, y, at - step * 0.7, lane - size * 0.75), AuraShapes.round(x, y, at - step * 0.2, lane - size * 0.75));
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                Path2D.Double skids = AuraShapes.path();
                for (int i = 0; i < 3; i++) {
                    AuraShapes.addSickle(skids, wave.x(), wave.y(), wave.reach() * (0.4 + 0.2 * i) * (0.6 + 0.4 * Easing.out(t)), -1.2 + i * 2.2 + 1.5 * t, 0.7, cell * 0.25 * (1 - t));
                }
                AuraShapes.fill(g2, GOLD, AuraShapes.ends(t), skids);
            }
            case GATHERS -> {
                Path2D.Double chevrons = AuraShapes.path();
                for (int i = 0; i < 18; i++) {
                    double run = EnemyEffects.frac(t * 1.6 + Noise.of(i));
                    double far = wave.reach() * (1.1 - run) + cell * 0.8;
                    double angle = i * EnemyEffects.TAU / 18;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
                    pointing(chevrons, at[0], at[1], angle + Math.PI, cell * 0.3 * Math.min(1, t * 4));
                }
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                AuraShapes.fill(g2, GOLD, 0.95, chevrons);
            }
            case BURSTS -> streaks(g2, wave, cell, 22, t);
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                // Its wheels come off: four tyres bounding away, their hubs turning as they roll.
                Path2D.Double tyres = AuraShapes.path();
                Path2D.Double hubs = AuraShapes.path();
                for (int i = 0; i < 4; i++) {
                    double angle = (i + 0.5) * EnemyEffects.TAU / 4 + 0.3 * Noise.of(i);
                    double far = cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t);
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
                    double size = cell * 0.34;
                    double hop = Math.abs(Math.sin(t * 9 + i)) * cell * 0.3 * (1 - t);
                    AuraShapes.addDisc(tyres, at[0], at[1] - hop, size);
                    double[] hub = AuraShapes.round(at[0], at[1] - hop, far / size, size * 0.15);
                    AuraShapes.addDisc(hubs, hub[0], hub[1], size * 0.42);
                }
                AuraShapes.fill(g2, RUBBER, AuraShapes.ends(t), tyres);
                AuraShapes.fill(g2, HUB, AuraShapes.ends(t), hubs);
            }
            case FALLS -> {
                streaks(g2, wave, cell, 14, t * 1.4);
                confetti(g2, wave, cell, t);
            }
        }
    }

    /** A chevron pointing along {@code angle}. */
    private static void pointing(Path2D into, double x, double y, double angle, double size) {
        double[] tip = AuraShapes.round(x, y, angle, size);
        double[] back = AuraShapes.round(x, y, angle, -size * 0.4);
        double[] left = AuraShapes.round(x, y, angle + 2.3, size);
        double[] right = AuraShapes.round(x, y, angle - 2.3, size);
        double[] leftIn = AuraShapes.round(back[0], back[1], angle + 2.3, size);
        double[] rightIn = AuraShapes.round(back[0], back[1], angle - 2.3, size);
        AuraShapes.add(into, tip, left, leftIn, back, rightIn, right);
    }

    /** Streaks off the line, long and thin, left behind as they shoot out. */
    private static void streaks(Graphics2D g2, BossWaveDraw wave, int cell, int n, double t) {
        if (t >= 1) {
            return;
        }
        Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.light(wave.last()), 0.9 * Math.max(0, 1 - t * 2));
        Path2D.Double streaks = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.6 * Noise.of(i + 30)) * EnemyEffects.TAU / n;
            double head = wave.reach() * (0.55 + 0.45 * Noise.of(i + 31)) * Easing.out(t);
            AuraShapes.addKite(streaks, wave.x(), wave.y(), angle, cell * 0.6 + head * 0.7 * t, cell * 0.6 + head, cell * 0.24 * (1 - t), 0.9);
        }
        AuraShapes.fill(g2, BeingPainter.mix(LOOK.light(), Color.WHITE, 0.5), 1 - t * t, streaks);
    }

    /** Streamers and paper thrown up over the board, coming down where they land. */
    private static void confetti(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double[] tones = {AuraShapes.path(), AuraShapes.path(), AuraShapes.path()};
        int n = 40;
        for (int i = 0; i < n; i++) {
            double own = Math.clamp(t * 1.25 - 0.2 * Noise.of(i + 3), 0, 1);
            double far = AuraShapes.spreadFar(i, n, wave.reach()) * Easing.out(Math.min(1, own * 2.4));
            double[] at = AuraShapes.round(wave.x(), wave.y(), i * 2.399963, far);
            double drop = cell * 1.6 * Easing.inOut(0.4, 1, own);
            double size = cell * (0.32 + 0.22 * Noise.of(i + 5)) * (1 - Easing.inOut(0.85, 1, t));
            double turn = i + own * (5 + 6 * Noise.of(i + 7));
            double flat = Math.abs(Math.cos(own * 9 + i));
            Path2D.Double into = tones[i % 3];
            if (i % 4 == 0) {
                double[][] strip = new double[4][];
                for (int k = 0; k < 4; k++) {
                    strip[k] = new double[] {at[0] + (k - 1.5) * size * 0.9, at[1] + drop + Math.sin(own * 8 + k * 1.4 + i) * size * 0.6};
                }
                AuraShapes.add(into, strip[0], strip[1], strip[2], strip[3], new double[] {strip[3][0], strip[3][1] + size * 0.4},
                        new double[] {strip[2][0], strip[2][1] + size * 0.4}, new double[] {strip[1][0], strip[1][1] + size * 0.4},
                        new double[] {strip[0][0], strip[0][1] + size * 0.4});
            } else {
                AuraShapes.add(into, AuraShapes.block(at[0], at[1] + drop, size, size * (0.2 + 0.5 * flat), turn));
            }
        }
        AuraShapes.fill(g2, GOLD, 1, tones[0]);
        AuraShapes.fill(g2, LOOK.light(), 1, tones[1]);
        AuraShapes.fill(g2, Color.WHITE, 0.95, tones[2]);
    }
}
