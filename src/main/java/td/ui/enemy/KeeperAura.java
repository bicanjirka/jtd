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
 * The Keeper of Hours' light: a dial on the ground under it, its hours lit a quarter more each phase, its hands going
 * round, faster in its last. The hours close in and its hands wind back as it turns; the dial opens over the board as
 * it bursts, and as it falls one hand sweeps once round the whole board and puts its hours out.
 */
final class KeeperAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.KEEPER);
    private static final Color SAND = LOOK.light();
    private static final Color GRAIN = BeingPainter.mix(LOOK.lastLight(), Color.WHITE, 0.35);
    private static final Color FACE = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.4);
    private static final int HOURS = 12;

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.5);
        Path2D.Double lit = AuraShapes.path();
        Path2D.Double unlit = AuraShapes.path();
        int shown = last ? HOURS : 3 + (int) Math.round(6 * stage);
        for (int h = 0; h < HOURS; h++) {
            double angle = h * EnemyEffects.TAU / HOURS - Math.PI / 2;
            double length = r * (h % 3 == 0 ? 0.28 : 0.17);
            AuraShapes.addKite(h < shown ? lit : unlit, 0, 0, angle, r * 0.92 - length, r * 0.92, r * (h % 3 == 0 ? 0.11 : 0.07), 0.5);
        }
        AuraShapes.fill(g2, SAND, 0.65, unlit);
        AuraShapes.fill(g2, GRAIN, 0.95, lit);
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        double speed = light.last() ? -0.9 : 0.12 + 0.2 * light.stage();
        Path2D.Double hands = AuraShapes.path();
        AuraShapes.addKite(hands, light.x(), light.y(), light.seconds() * speed, -r * 0.08, r * 0.6, r * 0.06, 0.2);
        AuraShapes.addKite(hands, light.x(), light.y(), light.seconds() * speed / 12 + 1, -r * 0.06, r * 0.4, r * 0.09, 0.25);
        AuraShapes.fill(g2, SAND, shows, hands);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                // Its hands strike the hour it came at.
                Path2D.Double hands = AuraShapes.path();
                double minute = -Math.PI / 2 + Math.PI / 2 * Easing.out(Math.min(1, t * 2.5));
                AuraShapes.addKite(hands, wave.x(), wave.y(), minute, -cell * 0.2, cell * 1.5, cell * 0.16, 0.25);
                AuraShapes.addKite(hands, wave.x(), wave.y(), Math.PI * 0.15, -cell * 0.15, cell * 0.95, cell * 0.2, 0.3);
                AuraShapes.fill(g2, GRAIN, 0.95 * AuraShapes.ends(t), hands);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                double in = Easing.inOut(t);
                // Its hands wind back faster and faster.
                dial(g2, wave, wave.reach() * (1 - in) + cell * 1.4 * in, cell * 0.7, Math.min(1, t * 3), -t * t * 30);
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, GRAIN, 0.9 * Math.max(0, 1 - t * 2));
                double out = Easing.out(t);
                dial(g2, wave, cell * 1.4 + (wave.reach() - cell * 1.4) * out, cell * (0.7 + 1.3 * out), AuraShapes.ends(t), out * EnemyEffects.TAU);
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, GRAIN, 0.9 * (1 - t) * (1 - t));
                cogs(g2, wave, cell, t);
            }
            case FALLS -> sweep(g2, wave, cell, t);
        }
    }

    /** Its hours {@code out} from it, {@code length} long, and a hand turned to {@code hand}. */
    private static void dial(Graphics2D g2, BossWaveDraw wave, double out, double length, double alpha, double hand) {
        Path2D.Double hours = AuraShapes.path();
        for (int h = 0; h < HOURS; h++) {
            double angle = h * EnemyEffects.TAU / HOURS - Math.PI / 2;
            double own = length * (h % 3 == 0 ? 1 : 0.6);
            AuraShapes.addKite(hours, wave.x(), wave.y(), angle, out - own, out, own * 0.38, 0.5);
        }
        Path2D.Double hands = AuraShapes.path();
        AuraShapes.addKite(hands, wave.x(), wave.y(), hand - Math.PI / 2, -length * 0.3, out * 0.85, length * 0.3, 0.2);
        AuraShapes.fill(g2, SAND, alpha, hands);
        AuraShapes.fill(g2, GRAIN, alpha, hours);
    }

    /** The teeth of a broken wheel flying off it. */
    private static void cogs(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        SolidPieces teeth = new SolidPieces();
        for (int i = 0; i < 9; i++) {
            double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 9;
            double far = cell * 0.6 + AuraShapes.thrown(wave.reach() - cell * 0.6, i, t);
            double size = cell * 0.3 * (1 - 0.6 * t * t);
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            double turn = angle + 4 * t * (Noise.of(i + 3) - 0.5);
            double[][] tooth = AuraShapes.arc(at[0] - Math.cos(turn) * size * 1.6, at[1] - Math.sin(turn) * size * 1.6, size * 0.9, size * 1.6, turn - 0.5, turn + 0.5);
            teeth.add(size * 0.4, tooth);
            teeth.add(size * 0.4, AuraShapes.block(at[0] + Math.cos(turn) * size * 0.1, at[1] + Math.sin(turn) * size * 0.1, size * 0.25, size * 0.3, turn));
        }
        teeth.paint(g2, GRAIN, FACE, AuraShapes.ends(t));
    }

    /** One hand sweeping round the whole board, each hour over it lit as the hand comes and going out after. */
    private static void sweep(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, GRAIN, 0.9 * (1 - t) * (1 - t));
        double hand = Easing.inOut(Math.min(1, t * 1.25)) * EnemyEffects.TAU - Math.PI / 2;
        Path2D.Double lit = AuraShapes.path();
        for (int h = 0; h < HOURS * 2; h++) {
            double angle = h * EnemyEffects.TAU / (HOURS * 2) - Math.PI / 2;
            double behind = ((hand - angle) % EnemyEffects.TAU + EnemyEffects.TAU) % EnemyEffects.TAU;
            double passed = hand + Math.PI / 2 >= angle + Math.PI / 2 ? behind : -1;
            double on = passed < 0 ? 0 : Math.max(0, 1 - passed / 2.4) * (1 - Easing.inOut(0.85, 1, t));
            for (int ring = 1; ring <= 4 && on > 0.02; ring++) {
                double out = wave.reach() * ring / 4.4;
                double length = cell * (h % 2 == 0 ? 0.9 : 0.5) * on;
                AuraShapes.addKite(lit, wave.x(), wave.y(), angle, out - length, out, length * 0.32, 0.5);
            }
        }
        Path2D.Double arm = AuraShapes.path();
        AuraShapes.addKite(arm, wave.x(), wave.y(), hand, -cell * 0.8, wave.reach() * 0.95, cell * 0.36, 0.12);
        AuraShapes.fill(g2, GRAIN, 0.95, lit);
        AuraShapes.fill(g2, SAND, 0.9 * (1 - Easing.inOut(0.75, 0.95, t)), arm);
    }
}
