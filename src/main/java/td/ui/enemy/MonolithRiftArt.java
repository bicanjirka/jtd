package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.RiftFall;
import td.ui.paint.RiftLights;
import td.ui.paint.ShatteredFloor;
import td.ui.paint.SpellLooks;
import td.ui.paint.Tones;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithDraw.Piece;
import td.ui.render.MonolithRiftDraw;
import td.ui.render.MonolithRiftDraw.Stone;
import td.ui.render.SpellLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints the mouth that takes the Monolith's last stones: the floor breaks as under a breach, which is the spell its fall
 * gives the player, and with each stone it swallows its light turns further into that of the ground it opens.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MonolithRiftArt {

    private static final Color BREACH = SpellLooks.color(SpellLook.BREACH);
    private static final int SEED = 23;
    /** The new crust stops short of the rent that stays. */
    private static final double GROWS_TO = 0.6;
    /** The mouth's own edge goes as the crust round it drops. */
    private static final double MOUTH_GOES_FROM = 0.12;
    private static final double MOUTH_GOES_TO = 0.36;
    private static final float PIT_LIT = 0.4f;
    /** What the hole drags round: how many streaks, how far out, as a share of the crust, how flat it lies, and how fast it turns. */
    private static final int STREAKS = 7;
    private static final int STREAK_JOINTS = 12;
    private static final double STREAKS_OUT = 0.6;
    private static final double FLAT = 0.86;
    private static final double SPINS = 2.3;
    /** A swallowed stone throws up light: for how long, in seconds, how many splinters of it, and how far, in cells. */
    private static final double SPLASHES = 0.9;
    private static final int SPLINTERS = 13;
    private static final double SPLASH_CELLS = 3.4;

    private MonolithRiftArt() {
    }

    static void paint(Graphics2D g2, MonolithRiftDraw rift, int scale) {
        double seconds = rift.seconds();
        Color light = RiftLights.turned(BREACH, RiftFall.lightTurned(seconds));
        ShatteredFloor floor = new ShatteredFloor(light);
        double dropped = RiftFall.dropped(seconds);
        ShatteredFloor.Break broken = ShatteredFloor.Break.at(rift.x(), rift.y(), rift.radius(), SEED)
                .withSteps((float) RiftFall.cracked(seconds), (float) dropped, (float) (GROWS_TO * RiftFall.grown(seconds))).withLit(PIT_LIT);
        Composite solid = g2.getComposite();
        double sunk = Easing.inOut(RiftFall.sunk(seconds));
        if (sunk > 0) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - sunk)));
        }
        if (broken.crack() > 0) {
            floor.paintBelow(g2, broken);
        }
        streaks(g2, rift, light, Easing.inOut(MOUTH_GOES_FROM, 0.5, dropped) * (1 - RiftFall.grown(seconds)));
        double mouth = 1 - Easing.inOut(MOUTH_GOES_FROM, MOUTH_GOES_TO, dropped);
        if (mouth > 0) {
            MonolithArt.paint(g2, new MonolithDraw(Piece.MAW, rift.x(), rift.y(), (float) (rift.mouth() * (1 + 0.5 * (1 - mouth))), 1f,
                    rift.seconds(), true, (float) mouth), scale);
        }
        for (Stone stone : rift.stones()) {
            MonolithArt.paintLoose(g2, stone, Tones.toward(floor.deep(), BREACH, 0.12f), scale);
        }
        if (broken.crack() > 0) {
            floor.paintAbove(g2, broken);
        }
        for (int stone = 0; stone < RiftFall.STONES; stone++) {
            splash(g2, rift, stone, light);
        }
        g2.setComposite(solid);
    }

    /** Light drawn round and down the hole in narrowing streaks, so that it reads as deep and as pulling. */
    private static void streaks(Graphics2D g2, MonolithRiftDraw rift, Color light, double shown) {
        if (shown <= 0) {
            return;
        }
        double low = rift.y() + ShatteredFloor.SUNK * rift.radius();
        Path2D.Double streaks = AuraShapes.path();
        for (int i = 0; i < STREAKS; i++) {
            double[][] edge = new double[2 * STREAK_JOINTS][];
            double start = i * EnemyEffects.TAU / STREAKS + rift.seconds() * SPINS + 0.5 * Noise.of(i + 5);
            for (int k = 0; k < STREAK_JOINTS; k++) {
                double in = (double) k / (STREAK_JOINTS - 1);
                double out = rift.radius() * STREAKS_OUT * (1 - 0.88 * in) * (0.82 + 0.18 * Noise.of(i + 15));
                double angle = start + 2.4 * in;
                double half = rift.radius() * 0.034 * Math.sin(Math.PI * Math.pow(in, 0.7));
                edge[k] = new double[] {rift.x() + Math.cos(angle) * (out + half), low + Math.sin(angle) * (out + half) * FLAT};
                edge[edge.length - 1 - k] = new double[] {rift.x() + Math.cos(angle) * (out - half), low + Math.sin(angle) * (out - half) * FLAT};
            }
            AuraShapes.add(streaks, edge);
        }
        g2.setColor(ColorAlpha.faded(Tones.toward(light, Color.WHITE, 0.2f), 0.75 * shown));
        g2.fill(streaks);
        double heart = rift.radius() * 0.12;
        g2.setColor(ColorAlpha.faded(Color.BLACK, 0.85 * shown));
        g2.fill(new Ellipse2D.Double(rift.x() - heart, low - heart * FLAT, 2 * heart, 2 * heart * FLAT));
    }

    /** What stone {@code stone} throws up as it goes down: a flash, and splinters of light that fly out low and go out. */
    private static void splash(Graphics2D g2, MonolithRiftDraw rift, int stone, Color light) {
        double t = RiftFall.sinceSwallowed(stone, rift.seconds()) / SPLASHES;
        if (t < 0 || t >= 1) {
            return;
        }
        double cell = rift.cell();
        double left = 1 - t;
        Glows.paint(g2, rift.x(), rift.y(), cell * (1.8 + 0.7 * stone) * (0.6 + 0.4 * Easing.out(t)), Tones.toward(light, Color.WHITE, 0.45f), 0.9 * left * left);
        Path2D.Double splinters = AuraShapes.path();
        for (int i = 0; i < SPLINTERS; i++) {
            double angle = (i + 0.7 * Noise.of(stone, i + 40)) * EnemyEffects.TAU / SPLINTERS + stone;
            double far = cell * (0.4 + SPLASH_CELLS * (0.5 + 0.5 * Noise.of(stone, i + 60)) * Easing.out(t));
            double hop = cell * 1.1 * Math.sin(Math.PI * Math.min(1, t * 1.15)) * (0.5 + 0.5 * Noise.of(stone, i + 80));
            double length = cell * 0.55 * left;
            AuraShapes.addKite(splinters, rift.x() + Math.cos(angle) * far, rift.y() + Math.sin(angle) * far * 0.8 - hop, angle, -length / 2, length / 2,
                    cell * 0.13 * left, 0.65);
        }
        g2.setColor(ColorAlpha.faded(Tones.toward(light, Color.WHITE, 0.35f), Math.min(1, 2 * left)));
        g2.fill(splinters);
    }
}
