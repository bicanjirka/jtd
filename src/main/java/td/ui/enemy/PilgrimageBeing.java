package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The Walker's boss, the Pilgrimage: the host's plain pilgrim grown huge and old, its hood a cave and its pack a
 * shrine, a yoke of lanterns across its back and a bell on its staff. Alone it hurries along bundled up; its last mile
 * it walks without its burden, its hood thrown wide and full of eyes.
 */
final class PilgrimageBeing {

    private static final Color HOOD = new Color(84, 214, 222);
    private static final Color HOOD_SHADE = new Color(48, 150, 172);
    private static final Color CLOAK = new Color(34, 108, 136);
    private static final Color CLOAK_DARK = new Color(22, 66, 92);
    private static final Color DARK = new Color(7, 10, 22);
    private static final Color EYES = new Color(255, 244, 212);
    private static final Color LAMP = new Color(255, 214, 120);
    private static final Color WOOD = new Color(126, 88, 62);
    private static final Color WOOD_DARK = new Color(74, 50, 42);
    private static final Color ROOF = new Color(196, 92, 74);
    private static final Color CLOTH = new Color(150, 140, 128);
    private static final Color BELL = new Color(232, 184, 84);
    private static final Color SPENT = new Color(58, 44, 52);
    private static final int SIDES = 8;
    /** How big it stands by its stage, beside the plain size of its body. */
    private static final double[] GROWN = {0.92, 1.06, 1.22, 1.3};
    private static final int LEAST_ROOFS = 2;
    private static final int MOST_ROOFS = 4;
    /** How many of its eyes a step of wear shuts. */
    private static final int EYES_A_STEP = 2;
    /** Where more eyes open in its hood on its last mile, radians aside and up from where it faces, the first to shut last. */
    private static final double[][] OPEN_EYES = {{0, 0.5}, {-0.62, 0.3}, {0.62, 0.3}, {-0.3, 0.72}, {0.32, 0.74}, {0, 0.06},
        {-0.5, -0.04}, {0.52, -0.02}, {0, 0.92}, {-0.78, 0.02}, {0.8, 0.0}};
    private static final double OPEN_X = 0.5;
    private static final double OPEN_Z = 2.15;
    private static final double OPEN_R = 1.12;

    private PilgrimageBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.PILGRIMAGE, PilgrimageBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        PilgrimagePoses worn = PilgrimagePoses.numbered(pose.phase());
        BeingSketch b = new BeingSketch();
        double step = pose.step();
        boolean last = worn.stage() == PilgrimagePoses.LAST_MILE;
        b.ball(0.35 + 0.35 * step, 0.4, 0.16, 0.24, DARK).ball(0.35 - 0.35 * step, -0.4, 0.16, 0.24, DARK);
        robe(b, 0.05 * step, worn.bare());
        if (!last) {
            pack(b, 0.06 * step, worn);
            hood(b, 0.06 * step, worn.bare());
        } else {
            wideHood(b, 0.08 * step, worn);
        }
        staff(b, 0.1 * step, last);
        b.grow(0, GROWN[worn.stage()], 0).bones(bones(step, worn).grown(GROWN[worn.stage()]).done());
        return b.shadow(1.25).sinking(pose.death());
    }

    private static BoneSketch bones(double step, PilgrimagePoses worn) {
        double sway = 0.06 * step;
        BoneSketch bones = new BoneSketch();
        if (worn.stage() == PilgrimagePoses.LAST_MILE) {
            openBones(bones, 0.08 * step, worn);
            return bones;
        }
        // Its ribs hang clear of the skull that leans out over them, or they would show through its eyes.
        bones.cage(0.58, 0.45, 0.1, sway, 0, 0, 0, -1.1).skull(0.52, sway, 1.96, 0.5).bone(0.11, 0.1, -0.6, 1.0, 0.45, -1.0, 1.1, 0.78, -1.12, 1.7).hand(0.78, -1.12, 1.7, 0.22, -0.4)
                .bone(0.11, 0.1, 0.6, 0.6, 0.35, 0.8, 0.3, 0.7, 0.55, 0.2).hand(0.7, 0.55, 0.2, 0.22, 0);
        if (worn.stage() == PilgrimagePoses.ALONE) {
            return bones.skull(-0.6, 0.28, 2.35, 0.24).skull(-0.75, -0.25, 2.1, 0.24);
        }
        // Its shrine keeps relics, and so do its lanterns.
        int roofs = worn.stage() == PilgrimagePoses.EXALTED ? MOST_ROOFS : LEAST_ROOFS;
        for (int i = 0; i < roofs; i++) {
            bones.skull(-0.62, 0, 1.75 + 0.66 * i, 0.26 - 0.02 * i);
        }
        bones.shaft(0.08, 0.08, -0.1, -2.1, 1.85 + 2 * sway, -0.1, 2.1, 1.85 - 2 * sway);
        for (int i = 0; i < PilgrimagePoses.WEARS; i++) {
            double y = (i - 1.5) * 1.35;
            bones.skull(-0.1, y, 1.2 - sway * Math.signum(y), 0.17);
        }
        return bones;
    }

    /** The bones of its last mile: a skull all sockets, long arms held out, and rags that were wings. */
    private static void openBones(BoneSketch bones, double sway, PilgrimagePoses worn) {
        bones.skull(OPEN_X + 0.1, sway, OPEN_Z + 0.15, 0.82);
        for (int i = 0; i < OPEN_EYES.length - EYES_A_STEP * worn.worn(); i++) {
            double aside = OPEN_EYES[i][0];
            double up = OPEN_EYES[i][1];
            bones.socket(OPEN_X + 0.35 * Math.cos(aside) * Math.cos(up), sway + 0.85 * Math.sin(aside), OPEN_Z + 1.3 * Math.sin(up), 0.085);
        }
        for (int side = -1; side <= 1; side += 2) {
            bones.cage(0.36, 0.05, -0.5, 0.55 * side, 1.3, -2.1, 1.05 * side + 3 * sway, 1.0 - sway * side)
                    .bone(0.14, 0.3, 0.95 * side, 1.1, 0.85, 1.1 * side, 1.1, 1.35, (0.95 + sway) * side, 1.3)
                    .hand(1.35, (0.95 + sway) * side, 1.3, 0.3, 0);
        }
        bones.cage(0.42, 0.04, -0.6, 0, 1.6, -2.5, -3 * sway, 1.5).shaft(0.2, 0.06, 0, sway, 2.95, -1.1, sway * 2, 3.3, -2, sway * 4, 2.95);
    }

    private static void robe(BeingSketch b, double sway, boolean bare) {
        double hem = bare ? 0.72 : 1.1;
        b.crag(0, 0, 0.04, hem, 0.75, hem * 0.8, SIDES, CLOAK_DARK);
        b.crag(0.05, sway, 0.7, hem * 0.86, 1.65, 0.62, SIDES, bare ? CLOAK_DARK : CLOAK);
    }

    /** The Walker's hood, too big for even this, its tip hanging back. */
    private static void hood(BeingSketch b, double sway, boolean bare) {
        b.crag(0.34, sway, 1.35, 0.74, 1.9, 0.82, SIDES, HOOD_SHADE);
        b.head(0.48, sway, 1.92, 0.78, HOOD, Face.hooded(DARK, 0.66, Face.Eyes.glowing(bare ? 0.12 : 0.16, 0.44, 0.3, EYES)));
        b.limb(0.28, sway, 2.56, 0.36, -0.3, sway * 2, 2.92, 0.2, HOOD).limb(-0.3, sway * 2, 2.92, 0.2, -0.75, sway * 4, 2.6, 0.05, HOOD_SHADE);
    }

    /** What it carries: a shrine of three roofs, or the cloth it keeps over it, and the yoke its lanterns hang from. */
    private static void pack(BeingSketch b, double sway, PilgrimagePoses worn) {
        double x = -0.62;
        if (worn.stage() == PilgrimagePoses.ALONE) {
            b.crag(x, 0, 0.7, 0.62, 2.2, 0.8, 7, CLOTH).crag(x, 0, 2.2, 0.8, 2.75, 0.3, 7, CLOTH);
            b.limb(x - 0.5, 0.6, 1.6, 0.05, x + 0.7, -0.5, 2.3, 0.05, WOOD_DARK);
            return;
        }
        b.block(x, 0, 0.8, 1.6, 0.56, WOOD, WOOD_DARK);
        int roofs = worn.stage() == PilgrimagePoses.EXALTED ? MOST_ROOFS : LEAST_ROOFS;
        for (int i = 0; i < roofs; i++) {
            double z = 1.6 + 0.66 * i;
            double wide = 1.02 - 0.2 * i;
            b.crag(x, 0, z, wide, z + 0.24, wide * 0.6, 4, ROOF);
            b.lamp(x + 0.3 - 0.08 * i, 0, z - 0.22, 0.17, LAMP);
            b.lamp(x + 0.2, 0.42 - 0.1 * i, z - 0.2, 0.12, LAMP).lamp(x + 0.2, -0.42 + 0.1 * i, z - 0.2, 0.12, LAMP);
            b.block(x, 0, z + 0.2, z + 0.5, wide * 0.42, WOOD, WOOD_DARK);
        }
        double top = 1.75 + 0.66 * roofs;
        b.lamp(x, 0, top, 0.18, EYES).halo(x, 0, top, 0.4 * roofs, LAMP, 0.6);
        b.limb(-0.1, -2.1, 1.85 + 2 * sway, 0.08, -0.1, 2.1, 1.85 - 2 * sway, 0.08, WOOD);
        for (int i = 0; i < PilgrimagePoses.WEARS; i++) {
            double y = (i - 1.5) * 1.35;
            double z = 1.85 - sway * Math.signum(y);
            b.limb(-0.1, y, z, 0.03, -0.1, y, z - 0.5, 0.03, WOOD_DARK);
            b.lamp(-0.1, y, z - 0.75, 0.25, (i * 2 + i / 2) % PilgrimagePoses.WEARS < worn.worn() ? SPENT : LAMP);
            b.crag(-0.1, y, z - 0.55, 0.28, z - 0.4, 0.08, 6, ROOF);
        }
    }

    /** Its hood thrown wide, a cave of eyes, its rags streaming behind it and its arms held out to what it sees. */
    private static void wideHood(BeingSketch b, double sway, PilgrimagePoses worn) {
        for (int side = -1; side <= 1; side += 2) {
            b.limb(-0.5, 0.55 * side, 1.3, 0.42, -2.3, 1.1 * side + 3 * sway, 1.0 - sway * side, 0.06, side < 0 ? CLOAK : HOOD_SHADE);
            b.limb(0.3, 0.8 * side, 1.25, 0.26, 1.35, (0.95 + sway) * side, 1.3, 0.2, HOOD_SHADE)
                    .ball(1.5, (0.95 + sway) * side, 1.3, 0.14, DARK);
        }
        b.limb(-0.6, 0, 1.6, 0.5, -2.7, -3 * sway, 1.5, 0.05, CLOAK);
        b.crag(0.2, sway, 1.3, 0.95, 1.9, 1.05, SIDES, HOOD_SHADE);
        b.head(OPEN_X, sway, OPEN_Z, OPEN_R, HOOD, Face.hooded(DARK, 0.82, Face.Eyes.glowing(0.13, 0.3, 0.22, EYES)));
        b.limb(0, sway, 2.95, 0.5, -1.1, sway * 2, 3.3, 0.28, HOOD).limb(-1.1, sway * 2, 3.3, 0.28, -2.2, sway * 4, 2.9, 0.04, HOOD_SHADE);
        for (int i = 0; i < OPEN_EYES.length - EYES_A_STEP * worn.worn(); i++) {
            double aside = OPEN_EYES[i][0];
            double up = OPEN_EYES[i][1];
            b.lamp(OPEN_X + OPEN_R * 1.02 * Math.cos(aside) * Math.cos(up), sway + OPEN_R * 1.02 * Math.sin(aside) * Math.cos(up),
                    OPEN_Z + OPEN_R * Math.sin(up), 0.13, EYES);
        }
    }

    /** Its staff, the bell it tolls hung from its crook. */
    private static void staff(BeingSketch b, double swing, boolean raised) {
        double x = raised ? 1.5 : 0.8;
        double y = -1.15;
        double up = raised ? 0.5 : 0;
        b.limb(x, y, up, 0.07, x - 0.1, y, 3.2 + up, 0.07, WOOD).limb(x - 0.1, y, 3.2 + up, 0.07, x + 0.4, y, 3.45 + up, 0.06, WOOD)
                .limb(x + 0.4, y, 3.45 + up, 0.06, x + 0.6, y, 3.2 + up, 0.05, WOOD);
        b.crag(x + 0.6 + swing, y + swing, 2.62 + up, 0.3, 3.1 + up, 0.12, 8, BELL).ball(x + 0.6 + swing * 1.6, y + swing * 1.6, 2.58 + up, 0.1, WOOD_DARK);
        if (raised) {
            b.halo(x + 0.6, y, 2.9 + up, 0.8, LAMP, 0.7).lamp(x + 0.6 + swing, y + swing, 2.6 + up, 0.15, EYES);
        }
    }
}
