package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Bone;
import td.ui.paint.BossLooks;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * A king off a chessboard, its robe standing on a round foot, a crown for a helm and
 * a long chequered cloak behind it, and through the first phase of its fight a great shield. Hits tear squares out of the cloak; in its last phase its crown and robe burn.
 */
final class GrandmasterBeing {

    static final Color IVORY = new Color(244, 234, 242);
    static final Color SHADE = new Color(196, 176, 200);
    static final Color PLUM = new Color(74, 28, 82);
    static final Color PLUM_DARK = new Color(46, 16, 54);
    static final Color MAGENTA = BossLooks.of(EnemyLook.GRANDMASTER).light();
    static final Color MAGENTA_LIT = new Color(255, 190, 255);
    private static final Color VISOR = new Color(28, 8, 34);
    private static final int LAST_PHASE = 2;
    private static final int SIDES = 8;
    private static final int POINTS = 5;
    private static final int COLUMNS = 4;
    private static final int ROWS = 5;

    private GrandmasterBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.GRANDMASTER, GrandmasterBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        GrandmasterPoses carried = GrandmasterPoses.numbered(pose.body());
        BossPoses worn = carried.worn();
        boolean last = worn.phase() >= LAST_PHASE;
        double sway = 0.05 * pose.step();
        BeingSketch b = new BeingSketch();
        cloak(b, worn, sway);
        b.crag(0, 0, 0, 0.82, 0.22, 0.82, SIDES, SHADE).crag(0, 0, 0.22, 0.82, 0.4, 0.62, SIDES, IVORY);
        b.crag(0, 0, 0.4, 0.62, 2.1, 0.4, SIDES, last ? MAGENTA : PLUM);
        b.crag(0.02, sway, 2.1, 0.4, 2.3, 0.76, SIDES, SHADE).crag(0.02, sway, 2.3, 0.76, 2.5, 0.5, SIDES, IVORY);
        b.crag(0.05, sway, 2.5, 0.36, 3.5, 0.5, SIDES, IVORY);
        double[] out = {1, 0, 0.15};
        b.mark(VISOR, 0.34, out, 0.42, sway - 0.34, 3.05, 0.5, sway, 3, 0.42, sway + 0.34, 3.05)
                .mark(MAGENTA_LIT, 0.15, out, 0.48, sway - 0.24, 3.04, 0.5, sway - 0.08, 3.02)
                .mark(MAGENTA_LIT, 0.15, out, 0.48, sway + 0.24, 3.04, 0.5, sway + 0.08, 3.02);
        b.crag(0.05, sway, 3.5, 0.54, 3.75, 0.58, SIDES, last ? MAGENTA_LIT : MAGENTA);
        for (int i = 0; i < POINTS; i++) {
            double angle = (i + 0.5) * 2 * Math.PI / POINTS;
            double x = Math.cos(angle);
            double y = Math.sin(angle);
            b.limb(0.05 + x * 0.5, sway + y * 0.5, 3.65, 0.17, 0.05 + x * 0.66, sway + y * 0.66, 4.6, 0.05, last ? IVORY : MAGENTA_LIT);
        }
        b.lamp(0.05, sway, 3.95, 0.24, IVORY).shadow(0.9);
        if (carried.carriesShield()) {
            GrandmasterShield.held(b, carried, sway);
        }
        return b.bones(bones(sway)).sinking(pose.death());
    }

    /** A dead king still crowned, long bones spreading its cloak. */
    private static List<Bone> bones(double sway) {
        BoneSketch bones = new BoneSketch().skull(0.08, sway, 3.2, 0.38).cage(0.5, 0.36, 0, sway, 1.75, 0, 0, 0.5)
                .bone(0.12, 0, -0.28, 0.3, 0, 0.28, 0.3).bone(0.1, 0, -0.55 + sway, 2.1, 0, 0.55 + sway, 2.1)
                .ring(0.05, sway, 3.72, 0.46, 0.08);
        for (int i = 0; i < POINTS; i++) {
            double angle = (i + 0.5) * 2 * Math.PI / POINTS;
            double x = Math.cos(angle);
            double y = Math.sin(angle);
            bones.shaft(0.13, 0.05, 0.05 + x * 0.48, sway + y * 0.48, 3.7, 0.05 + x * 0.64, sway + y * 0.64, 4.5);
        }
        for (int side = -1; side <= 1; side += 2) {
            bones.bone(0.09, 0, side * 0.55 + sway, 2.1, 0.1, side * 0.62, 1.3, 0.3, side * 0.56, 0.6)
                    .hand(0.3, side * 0.56, 0.6, 0.2, 0).bone(0.11, 0, side * 0.24, 0.3, 0.1, side * 0.4, -0.5)
                    .shaft(0.1, 0.04, -0.2, side * 0.2, 1.8, -0.9, side * 0.62 + sway, 1.0, -1.9, side * 0.95 + sway * 3, 0.55);
        }
        return bones.shaft(0.1, 0.04, -0.2, 0, 1.8, -1, sway, 0.9, -2.1, sway * 3, 0.4).done();
    }

    /** Its cloak in squares, spreading behind it; {@code worn} has torn the first out of it. */
    private static void cloak(BeingSketch b, BossPoses worn, double sway) {
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                if (r > 0 && Noise.of(c * 11 + r * 5) * 0.6 + 0.4 * r / ROWS > 0.95 - 0.16 * worn.wear()) {
                    continue;
                }
                boolean pale = (c + r) % 2 == 0;
                b.facet(pale ? IVORY : worn.phase() >= LAST_PHASE ? MAGENTA : PLUM_DARK, false, 2, 0, 0.5,
                        List.of(corner(c, r, sway), corner(c + 1, r, sway), corner(c + 1, r + 1, sway), corner(c, r + 1, sway)));
            }
        }
    }

    private static double[] corner(int column, int row, double sway) {
        double down = (double) row / ROWS;
        double across = (double) column / COLUMNS * 2 - 1;
        double wide = 0.55 + 0.75 * down;
        return new double[] {-0.35 - 2.05 * down + 0.3 * across * across * down, across * wide + sway * 4 * down, 1.75 - 1.65 * Math.sqrt(down)};
    }
}
