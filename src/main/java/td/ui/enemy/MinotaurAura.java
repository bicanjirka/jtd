package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Minotaur's light: the ground it has trampled round it, more each phase and torn by its horns in its last. It
 * stamps in as it enters and turns, its horns tear the ground out over the board, and as it falls a labyrinth stands
 * over the whole board and crumbles from the middle out.
 */
final class MinotaurAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MINOTAUR);
    private static final Color BONE = LOOK.material().lit();
    private static final Color WALL = BeingPainter.mix(LOOK.material().dark(), LOOK.light(), 0.25);
    private static final Color WALL_SIDE = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.6);
    private static final Color DUST = BeingPainter.mix(LOOK.material().lit(), LOOK.material().dark(), 0.45);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.6);
        // Ground it has trampled, more of it each phase; in its last, torn by its horns as well.
        if (last) {
            Path2D.Double gouges = AuraShapes.path();
            Path2D.Double lips = AuraShapes.path();
            for (int i = 0; i < 6; i++) {
                double angle = (i + 0.5 * Noise.of(i + 30)) * EnemyEffects.TAU / 6;
                gouge(gouges, lips, 0, 0, angle, r * 0.35, r * (0.4 + 0.15 * Noise.of(i + 31)), r * 0.05, i);
            }
            AuraShapes.fill(g2, DUST, 0.9, lips);
            AuraShapes.fill(g2, BeingPainter.mix(WALL_SIDE, LOOK.lastLight(), 0.35), 0.95, gouges);
        }
        Path2D.Double prints = AuraShapes.path();
        int n = 5 + (int) Math.round(9 * stage);
        for (int i = 0; i < n; i++) {
            double[] at = AuraShapes.round(0, 0, i * 2.399963 + 0.7, r * (0.38 + 0.5 * Noise.of(i + 20)));
            hoof(prints, at[0], at[1], Noise.of(i + 21) * EnemyEffects.TAU, r * 0.09);
        }
        AuraShapes.fill(g2, BeingPainter.mix(DUST, LOOK.light(last), 0.3), 0.95, prints);
    }

    /** A cloven hoofprint at ({@code x, y}), {@code size} long, its toes pointing {@code towards}. */
    private static void hoof(Path2D into, double x, double y, double towards, double size) {
        for (int toe = -1; toe <= 1; toe += 2) {
            double[] half = AuraShapes.round(x, y, towards + Math.PI / 2, toe * size * 0.3);
            AuraShapes.addLeaf(into, half[0], half[1], towards + Math.PI, size * 1.1, size * 0.3, -toe * 0.08);
        }
    }

    /** A furrow its horns tore from {@code from} out to {@code to}, {@code wide} across, with the earth thrown up beside it. */
    private static void gouge(Path2D into, Path2D lips, double x, double y, double angle, double from, double to, double wide, int seed) {
        double bend = (Noise.of(seed + 33) - 0.5) * 0.6;
        double[] start = AuraShapes.round(x, y, angle, from);
        AuraShapes.addLeaf(lips, start[0], start[1], angle, to - from, wide * 1.7, bend);
        AuraShapes.addLeaf(into, start[0], start[1], angle, to - from, wide, bend);
    }

    /** One ring of a labyrinth's walls, {@code out} from its middle, with its gateways and the spurs between rings. */
    private static void labyrinthRing(SolidPieces into, double x, double y, int ring, double out, double thick, double whole) {
        int gates = 3 + ring;
        double shift = ring * 1.7;
        for (int g = 0; g < gates; g++) {
            double from = shift + g * EnemyEffects.TAU / gates + 0.32;
            double to = shift + (g + 1) * EnemyEffects.TAU / gates - 0.32 / (1 + ring * 0.4);
            double end = from + (to - from) * whole;
            if (end > from + 0.02) {
                into.add(thick * 0.8, AuraShapes.arc(x, y, out - thick, out, from, end));
                double spur = (from + to) / 2;
                if (spur < end) {
                    into.add(thick * 0.8, AuraShapes.block(x + Math.cos(spur) * (out - thick * 3), y + Math.sin(spur) * (out - thick * 3), thick * 2.2, thick * 0.5, spur));
                }
            }
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                dust(g2, wave, cell, 6, wave.reach() * 0.5, t, 0.5);
                hooves(g2, wave, cell, 1, 0, t);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                hooves(g2, wave, cell, 6, wave.reach() * (1 - Easing.inOut(t)), t);
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.lastLight(), 0.9 * Math.max(0, 1 - t * 2));
                dust(g2, wave, cell, 16, wave.reach(), t, 1);
                // It paws the ground and charges: furrows torn out over the board.
                Path2D.Double gouges = AuraShapes.path();
                Path2D.Double lips = AuraShapes.path();
                double torn = Easing.out(Math.min(1, t * 2.5));
                for (int i = 0; i < 9; i++) {
                    double angle = (i + 0.6 * Noise.of(i + 40)) * EnemyEffects.TAU / 9;
                    double to = cell * 0.8 + wave.reach() * (0.12 + 0.12 * Noise.of(i + 41)) * torn;
                    if (to > cell) {
                        gouge(gouges, lips, wave.x(), wave.y(), angle, cell * 0.8, to, cell * 0.3, i);
                    }
                }
                AuraShapes.fill(g2, WALL, 0.95 * AuraShapes.ends(t), lips);
                AuraShapes.fill(g2, BeingPainter.mix(WALL_SIDE, LOOK.lastLight(), 0.35), AuraShapes.ends(t), gouges);
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, BONE, 0.9 * (1 - t) * (1 - t));
                Path2D.Double horn = AuraShapes.path();
                for (int i = 0; i < 9; i++) {
                    double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 9;
                    double far = cell * 0.6 + AuraShapes.thrown(wave.reach() - cell * 0.6, i, t);
                    AuraShapes.addSickle(horn, wave.x() + Math.cos(angle) * far, wave.y() + Math.sin(angle) * far, cell * 0.3, i * 2 + 6 * t, 1.1, cell * 0.16 * (1 - 0.6 * t));
                }
                AuraShapes.fill(g2, BONE, AuraShapes.ends(t), horn);
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                dust(g2, wave, cell, 22, wave.reach(), t, 1.2);
                SolidPieces standing = new SolidPieces();
                SolidPieces crumbled = new SolidPieces();
                for (int ring = 0; ring < 6; ring++) {
                    double out = wave.reach() * (0.17 + 0.16 * ring);
                    double age = t - 0.08 * ring;
                    double up = Easing.out(Math.clamp(age * 8, 0, 1));
                    double falls = Easing.inOut(0.3, 0.55, age);
                    if (up > 0 && falls < 1) {
                        labyrinthRing(standing, wave.x(), wave.y(), ring, out, cell * 0.2 * up * (1 - falls), 1 - falls * 0.5);
                    }
                    if (falls > 0 && falls < 1) {
                        int n = 10 + ring * 6;
                        for (int i = 0; i < n; i++) {
                            double angle = (i + Noise.of(i + ring * 40)) * EnemyEffects.TAU / n;
                            double size = cell * 0.22 * (1 - falls);
                            crumbled.add(size * 0.6, AuraShapes.stone(wave.x() + Math.cos(angle) * (out + falls * cell * 0.6), wave.y() + Math.sin(angle) * (out + falls * cell * 0.6),
                                    size, i, i + ring * 5));
                        }
                    }
                }
                crumbled.paint(g2, WALL, WALL_SIDE, 0.95);
                standing.paint(g2, BeingPainter.mix(WALL, LOOK.lastLight(), 0.35), WALL_SIDE, 0.95);
            }
        }
    }

    /** Pairs of cloven hoofprints stamped one after another along {@code n} ways in from {@code far}, or at its feet. */
    private static void hooves(Graphics2D g2, BossWaveDraw wave, int cell, int n, double far, double t) {
        Path2D.Double prints = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = i * EnemyEffects.TAU / n + 0.4;
            double towards = angle + Math.PI;
            for (int step = 0; step < 3; step++) {
                double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far + cell * ((n == 1 ? 0.5 : 0.8) + step * 0.9));
                double side = step % 2 == 0 ? 1 : -1;
                // Each print stamps down after the one further out, as the hooves come in.
                double stamped = Math.clamp((t - (2 - step) * (n == 1 ? 0.12 : 0)) * 6, 0, 1);
                double size = cell * (n == 1 ? 0.42 : 0.26) * stamped * (1 - 0.2 * step) * (n == 1 ? AuraShapes.ends(t) : 1);
                double x = at[0] - Math.sin(towards) * side * size * 0.8;
                double y = at[1] + Math.cos(towards) * side * size * 0.8;
                hoof(prints, x, y, towards, size);
            }
        }
        AuraShapes.fill(g2, BeingPainter.mix(LOOK.light(wave.last()), BONE, 0.3), 0.95, prints);
    }

    /** Dust thrown up along the ground, {@code amount} as thick. */
    private static void dust(Graphics2D g2, BossWaveDraw wave, int cell, int n, double reach, double t, double amount) {
        Path2D.Double clouds = AuraShapes.path();
        Path2D.Double tops = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i + 50)) * EnemyEffects.TAU / n;
            double far = cell * 0.5 + reach * Easing.out(t) * (0.5 + 0.5 * Noise.of(i + 51));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            double size = cell * amount * (0.22 + 0.2 * t) * (0.6 + 0.4 * Noise.of(i + 52)) * (1 - Easing.inOut(0.6, 1, t));
            AuraShapes.addPool(clouds, at[0], at[1], size, i);
            AuraShapes.addPool(tops, at[0] - size * 0.15, at[1] - size * 0.25, size * 0.62, i + 5);
        }
        AuraShapes.fill(g2, DUST, 0.9, clouds);
        AuraShapes.fill(g2, BONE, 0.8, tops);
    }
}
