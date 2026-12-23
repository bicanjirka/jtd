package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook.Material;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.BossDebrisDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/** Paints what breaks off a boss flying out, tumbling, and lying where it lands until it crumbles away. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossDebrisArt {

    private static final int PIECES = 16;
    private static final double SIZE = 0.05;
    private static final double HOP = 0.42;
    private static final double TURNS = 5;
    /** How far towards its dark side the lit side of a piece goes as it cools: not all the way, or a piece would lose its cut. */
    private static final double COOLS_TO = 0.7;

    private BossDebrisArt() {
    }

    static void paint(Graphics2D g2, BossDebrisDraw debris) {
        Material material = BossLooks.of(debris.look()).material();
        double flown = Easing.out(debris.out());
        AffineTransform board = g2.getTransform();
        for (int i = 0; i < PIECES; i++) {
            double angle = (i + 0.7 * Noise.of(i)) * EnemyEffects.TAU / PIECES;
            double far = debris.reach() * (0.35 + 0.65 * Noise.of(i + 31)) * flown;
            double hop = debris.reach() * HOP * (0.4 + 0.6 * Noise.of(i + 57)) * 4 * flown * (1 - flown);
            double r = debris.reach() * SIZE * (0.6 + 0.9 * Noise.of(i + 83)) * Easing.clamp01(0.3 + 2 * debris.left());
            double turn = Noise.of(i + 11) * EnemyEffects.TAU + flown * TURNS * (Noise.of(i + 5) - 0.5);
            g2.translate(debris.x() + Math.cos(angle) * far, debris.y() + Math.sin(angle) * far * 0.75 - hop);
            g2.rotate(turn);
            double l = r * material.length();
            double w = r / Math.sqrt(material.length());
            g2.setColor(EnemyEffects.faded(material.dark(), debris.left()));
            g2.fill(FlatShapes.polygon(new double[] {-l, -w * 0.3}, new double[] {-l * 0.4, -w}, new double[] {l * 0.5, -w * 0.8},
                    new double[] {l, w * 0.1}, new double[] {l * 0.3, w}, new double[] {-l * 0.7, w * 0.7}));
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(material.lit(), material.dark(), COOLS_TO * debris.cooled()), debris.left()));
            g2.fill(FlatShapes.polygon(new double[] {-l, -w * 0.3}, new double[] {-l * 0.4, -w}, new double[] {l * 0.5, -w * 0.8},
                    new double[] {l * 0.2, w * 0.05}));
            g2.setTransform(board);
        }
    }
}
