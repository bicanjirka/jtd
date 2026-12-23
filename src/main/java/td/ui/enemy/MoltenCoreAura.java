package td.ui.enemy;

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
 * The Molten Core's light: a pool of molten metal round it, drops of it lying about. As it falls, its
 * metal is flung over the whole board in drops that crust over to slag where they land.
 */
final class MoltenCoreAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MOLTEN_CORE);
    private static final Color METAL = LOOK.light();
    private static final Color WHITE_HOT = LOOK.lastLight();
    private static final Color SLAG = LOOK.material().dark();
    /** The pool right under it, deeper than its face and its flames, so that the body is the lightest thing there. */
    private static final Color DEEP = new Color(0x963C16);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r, METAL, 0.65);
        Path2D.Double pool = AuraShapes.path();
        Path2D.Double heart = AuraShapes.path();
        Path2D.Double under = AuraShapes.path();
        AuraShapes.addPool(pool, 0, 0, r * 0.5, 11);
        AuraShapes.addPool(under, -r * 0.02, -r * 0.08, r * 0.3, 14);
        for (int i = 0; i < 9; i++) {
            double[] at = AuraShapes.round(0, 0, (i + 0.6 * Noise.of(i + 3)) * EnemyEffects.TAU / 9, r * (0.62 + 0.3 * Noise.of(i + 4)));
            double size = r * (0.05 + 0.05 * Noise.of(i + 5));
            AuraShapes.addPool(pool, at[0], at[1], size, i);
            AuraShapes.addPool(heart, at[0] - size * 0.15, at[1] - size * 0.2, size * 0.5, i + 2);
        }
        AuraShapes.fill(g2, METAL, 0.65, pool);
        AuraShapes.fill(g2, WHITE_HOT, 0.75, heart);
        AuraShapes.fill(g2, DEEP, 0.95, under);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> pour(g2, wave, cell, 3, wave.reach(), t);
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * (1.2 + t), WHITE_HOT, 0.85 * t * t);
                Path2D.Double drops = AuraShapes.path();
                for (int i = 0; i < 20; i++) {
                    double run = EnemyEffects.frac(t * 1.5 + Noise.of(i + 3));
                    double far = wave.reach() * (1 - run * run) + cell * 0.6;
                    AuraShapes.addKite(drops, wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 20, far, far + cell * (0.3 + 0.6 * run), cell * 0.2 * Math.min(1, t * 4), 0.2);
                }
                AuraShapes.fill(g2, METAL, 0.95, drops);
            }
            case BURSTS, FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, WHITE_HOT, 0.95 * Math.max(0, 1 - t * 1.8));
                pour(g2, wave, cell, 10, wave.reach(), t);
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, WHITE_HOT, 0.9 * (1 - t) * (1 - t));
                SolidPieces crust = new SolidPieces();
                for (int i = 0; i < 9; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 9, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
                    double size = cell * (0.24 + 0.16 * Noise.of(i + 5)) * (1 - 0.6 * t * t);
                    crust.add(size * 0.4, AuraShapes.stone(at[0], at[1], size, i + 3 * t, i));
                }
                crust.paint(g2, SLAG, METAL, AuraShapes.ends(t));
            }
        }
    }

    /** Drops of its metal flung out, white hot in the air and crusting over to slag where they lie. */
    private static void pour(Graphics2D g2, BossWaveDraw wave, int cell, int n, double reach, double t) {
        Path2D.Double slag = AuraShapes.path();
        Path2D.Double metal = AuraShapes.path();
        Path2D.Double heart = AuraShapes.path();
        int drops = n * 3;
        for (int i = 0; i < drops; i++) {
            double angle = i * 2.399963 + 0.4 * Noise.of(i + 7);
            double far = cell * 0.5 + reach * (0.15 + 0.85 * Math.sqrt((i + 0.5) / drops));
            double lands = 0.15 + 0.35 * far / reach;
            double size = cell * (0.34 + 0.4 * Noise.of(i + 9)) * (1 - Easing.inOut(0.8, 1, t));
            if (t < lands) {
                double flown = Easing.out(t / lands);
                AuraShapes.addKite(metal, wave.x(), wave.y(), angle, far * flown - size * 3, far * flown + size, size * 1.2, 0.85);
                continue;
            }
            double lain = (t - lands) / (1 - lands);
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            AuraShapes.addPool(slag, at[0], at[1], size, i);
            AuraShapes.addPool(metal, at[0], at[1], size * 0.75 * (1 - Easing.inOut(0.1, 0.8, lain)), i + 1);
            AuraShapes.addPool(heart, at[0] - size * 0.1, at[1] - size * 0.15, size * 0.4 * (1 - Easing.inOut(0, 0.5, lain)), i + 2);
        }
        AuraShapes.fill(g2, SLAG, 0.95, slag);
        AuraShapes.fill(g2, METAL, 0.95, metal);
        AuraShapes.fill(g2, WHITE_HOT, 0.95, heart);
    }

}
