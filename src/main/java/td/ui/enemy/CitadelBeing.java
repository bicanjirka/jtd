package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/** The Juggernaut's boss, the Citadel: a walking keep of steel with a lit visor. */
final class CitadelBeing {

    private CitadelBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.CITADEL, CitadelBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        double step = pose.step();
        Color steel = new Color(132, 144, 166);
        BeingSketch b = new BeingSketch()
                .ball(0.16 + 0.16 * step, 0.42, 0.18, 0.26, steel)
                .ball(0.16 - 0.16 * step, -0.42, 0.18, 0.26, steel)
                .limb(0, 0, 0.6, 0.72, 0, 0, 1.1, 0.8, steel);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(-0.04, side * 0.74, 1.3, 0.4, steel);
        }
        Face visor = Face.hooded(new Color(26, 30, 42), 0.52, Face.Eyes.glowing(0.13, 0.42, 0.14, new Color(255, 196, 96)));
        return b.head(0.1, 0, 1.7, 0.5, steel, visor).shadow(1.0).sinking(pose.death());
    }
}
