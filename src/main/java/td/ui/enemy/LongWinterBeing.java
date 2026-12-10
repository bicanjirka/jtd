package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/** The Yeti's boss, the Long Winter: a hunched, broad-shouldered mass of pale fur on slow feet. */
final class LongWinterBeing {

    private LongWinterBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LONG_WINTER, LongWinterBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        double step = pose.step();
        Color fur = new Color(198, 224, 244);
        BeingSketch b = new BeingSketch()
                .ball(0.2 + 0.2 * step, 0.42, 0.16, 0.24, fur)
                .ball(0.2 - 0.2 * step, -0.42, 0.16, 0.24, fur)
                .limb(-0.2, -0.5, 1.2, 0.5, -0.2, 0.5, 1.2, 0.5, fur)
                .ball(-0.1, 0, 0.8, 0.78, fur);
        for (int side = -1; side <= 1; side += 2) {
            b.limb(-0.1, side * 0.86, 1.1, 0.26, 0.3 - 0.2 * step * side, side * 0.9, 0.4, 0.26, fur);
        }
        Face face = Face.hooded(new Color(40, 62, 100), 0.6, Face.Eyes.glowing(0.1, 0.38, 0.4, new Color(190, 236, 255)));
        return b.head(0.46, 0, 1.36, 0.5, fur, face).shadow(1.05).sinking(pose.death());
    }
}
