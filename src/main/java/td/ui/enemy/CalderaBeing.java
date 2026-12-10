package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/** The Magma's boss, the Caldera: a squat mound of rock on four legs, with a core that glows. */
final class CalderaBeing {

    private CalderaBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.CALDERA, CalderaBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        double step = pose.step();
        Color rock = new Color(92, 46, 42);
        Color glow = new Color(255, 140, 56);
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.5 + 0.14 * step * side, side * 0.66, 0.2, 0.28, rock)
                    .ball(-0.5 - 0.14 * step * side, side * 0.66, 0.2, 0.28, rock);
        }
        return b.stone(-0.1, 0, 0.72, 0.9, rock)
                .lamp(-0.1, 0, 1.5, 0.26, glow)
                .head(0.78, 0, 0.72, 0.4, rock, Face.bare(Face.Eyes.glowing(0.12, 0.4, 0.3, glow)))
                .shadow(1.05).sinking(pose.death());
    }
}
