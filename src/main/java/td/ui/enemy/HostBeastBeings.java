package td.ui.enemy;

import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The host's beasts, who walk beside its soldiers: creatures with eyes of their own, each dying as its material does.
 * Its members: {@link EnemyLook#GOLEM}, {@link EnemyLook#GHOST}, {@link EnemyLook#MITE}, {@link EnemyLook#SALAMANDER},
 * {@link EnemyLook#YETI}, {@link EnemyLook#MAGMA}. Until a look's being is here, it keeps its outline.
 */
final class HostBeastBeings {

    private HostBeastBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.GOLEM, HostBeastBeings::golem);
    }

    /** A boulder with a face: small bright eyes under a heavy brow, big fists, moss on its back, and it falls to stones. */
    private static Being golem(BeingPose pose) {
        double step = pose.step();
        double rock = 0.04 * step;
        Color stone = new Color(150, 140, 125);
        Color dark = new Color(108, 99, 88);
        Color pale = new Color(186, 178, 162);
        Color crevice = new Color(52, 46, 42);
        Color eyes = new Color(255, 196, 96);
        Color moss = pose.atLeast(RankLook.BOSS) ? new Color(150, 186, 104) : new Color(128, 160, 92);
        BeingSketch b = new BeingSketch();
        double gone = pose.death();
        if (gone > 0) {
            double[][] stones = {{0.1, 0.45, 0.2, 0.3}, {0.1, -0.45, 0.2, 0.3}, {0.3, 0.95, 0.5, 0.34}, {0.3, -0.95, 0.5, 0.34},
                {-0.3, 0.25, 0.9, 0.5}, {-0.2, -0.35, 0.8, 0.46}, {0.35, 0.05, 0.85, 0.48}, {0.25, 0, 1.45, 0.4}};
            for (double[] s : stones) {
                double far = Math.max(0.2, Math.hypot(s[0], s[1]));
                double away = 1 + 0.75 * gone / far;
                b.stone(s[0] * away, s[1] * away, Math.max(s[3] * 0.6, s[2] * (1 - gone)), s[3] * (1 - 0.25 * gone),
                        s[3] > 0.45 ? stone : dark);
            }
            return b.shadow(0.9 + 0.5 * gone).done();
        }
        b.stone(0.1 + 0.2 * step, 0.45, 0.22, 0.3, dark)
                .stone(0.1 - 0.2 * step, -0.45, 0.22, 0.3, dark)
                .stone(0, rock, 0.95, 0.82, stone)
                .ball(-0.3, 0.15 + rock, 1.62, 0.26, moss);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.5, -0.3 + rock, 1.38, 0.18, moss);
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            b.stone(-0.62, 0.1 + rock, 1.1, 0.26, pale);
        }
        return b.stone(0.3 - 0.3 * step, 0.98, 0.52, 0.34, dark)
                .stone(0.3 + 0.3 * step, -0.98, 0.52, 0.34, dark)
                .stoneHead(0.26, rock, 1.42, 0.46, pale, Face.hooded(crevice, 0.5, Face.Eyes.glowing(0.11, 0.42, 0.2, eyes)))
                .shadow(0.95)
                .done();
    }
}
