package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.render.BossDebrisDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.Map;

/** Paints what breaks off a boss flying out, tumbling, and lying where it lands until it crumbles away. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossDebrisArt {

    /** What a boss is made of: its tones, and how long a piece of it is beside its width. */
    private record Material(Color dark, Color lit, double length) {
    }

    private static final Material MASONRY = new Material(new Color(0x5A6278), new Color(0xB6C0D4), 1);
    private static final Map<EnemyLook, Material> MATERIALS = Map.of(
            EnemyLook.REGROWTH, new Material(new Color(0x9C431F), new Color(0xF08A4A), 1.7),
            EnemyLook.MONOLITH, new Material(new Color(0x45406A), new Color(0x9B95C4), 1.5),
            EnemyLook.LONG_WINTER, new Material(new Color(0x5E9CCB), new Color(0xE2F5FF), 2.6),
            EnemyLook.IMMACULATE, new Material(new Color(0xAEB9D2), new Color(0xFBFCFF), 1.8),
            EnemyLook.CITADEL, MASONRY,
            EnemyLook.LAST_LAP, new Material(new Color(0x9A8630), new Color(0xE8D84E), 2.4),
            EnemyLook.HAUNTING, new Material(new Color(0x55716B), new Color(0xB4CCBF), 2.2),
            EnemyLook.VIGIL, new Material(new Color(0x8C8474), new Color(0xF2EBDA), 1.6),
            EnemyLook.UNTOUCHABLE, new Material(new Color(0x93304F), new Color(0xFF7EA8), 2.2));
    private static final int PIECES = 16;
    private static final double SIZE = 0.05;
    private static final double HOP = 0.42;
    private static final double TURNS = 5;

    private BossDebrisArt() {
    }

    static void paint(Graphics2D g2, BossDebrisDraw debris) {
        Material material = MATERIALS.getOrDefault(debris.look(), MASONRY);
        double flown = Easing.out(debris.out());
        AffineTransform board = g2.getTransform();
        for (int i = 0; i < PIECES; i++) {
            double angle = (i + 0.7 * BossShapes.noise(i)) * EnemyEffects.TAU / PIECES;
            double far = debris.reach() * (0.35 + 0.65 * BossShapes.noise(i + 31)) * flown;
            double hop = debris.reach() * HOP * (0.4 + 0.6 * BossShapes.noise(i + 57)) * 4 * flown * (1 - flown);
            double r = debris.reach() * SIZE * (0.6 + 0.9 * BossShapes.noise(i + 83)) * Easing.clamp01(0.3 + 2 * debris.left());
            double turn = BossShapes.noise(i + 11) * EnemyEffects.TAU + flown * TURNS * (BossShapes.noise(i + 5) - 0.5);
            g2.translate(debris.x() + Math.cos(angle) * far, debris.y() + Math.sin(angle) * far * 0.75 - hop);
            g2.rotate(turn);
            double l = r * material.length();
            double w = r / Math.sqrt(material.length());
            g2.setColor(EnemyEffects.faded(material.dark(), debris.left()));
            g2.fill(BossShapes.polygon(new double[] {-l, -w * 0.3}, new double[] {-l * 0.4, -w}, new double[] {l * 0.5, -w * 0.8},
                    new double[] {l, w * 0.1}, new double[] {l * 0.3, w}, new double[] {-l * 0.7, w * 0.7}));
            g2.setColor(EnemyEffects.faded(material.lit(), debris.left()));
            g2.fill(BossShapes.polygon(new double[] {-l, -w * 0.3}, new double[] {-l * 0.4, -w}, new double[] {l * 0.5, -w * 0.8},
                    new double[] {l * 0.2, w * 0.05}));
            g2.setTransform(board);
        }
    }
}
