package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A plain pilgrim grown huge and old, its hood a cave and its pack a
 * shrine, a yoke of lanterns across its back and a bell on its staff. Alone it hurries along bundled up; its last mile
 * it walks without its burden, its hood thrown wide and full of eyes.
 */
final class PilgrimageBeing {

    static final Color HOOD = new Color(84, 214, 222);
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
    static final Color BELL = new Color(232, 184, 84);
    private static final Color SPENT = new Color(58, 44, 52);
    private static final int SIDES = 8;
    /** How big it stands by its stage, beside the plain size of its body. */
    private static final double[] GROWN = {0.92, 1.06, 1.22, 1.3};
    private static final int LEAST_ROOFS = 2;
    private static final int MOST_ROOFS = 4;
    /** A pair of eyes in its open hood: where each stands, radians aside and up from where it faces, and how long and how high it is. */
    private record OpenEyes(double aside, double up, double lengthwise, double high) {
    }

    /** What looks out of its hood on its last mile, the first to shut last. */
    private static final List<OpenEyes> OPEN_EYES = List.of(new OpenEyes(0.38, 0.42, 0.3, 0.17), new OpenEyes(0.3, 0.92, 0.26, 0.15),
            new OpenEyes(0.84, 0.44, 0.13, 0.09), new OpenEyes(0.5, 1.18, 0.28, 0.09));
    /** How far an eye's outer corner is drawn up, as a share of its length. */
    private static final double SLANT = 0.55;
    private static final double OPEN_X = 0.5;
    private static final double OPEN_Z = 2.15;
    private static final double OPEN_R = 1.12;
    /** How far out in its hood its eyes stand: short of the rim, which hides them from behind. */
    private static final double IN_HOOD = 0.97;
    /** How far up an eye looks, radians: as far as it may before it shows on the back of the hood. */
    private static final double LOOKS_UP = 0.28;
    /** The way the eye on each side of its hood looks, radians from ahead: so far round that it shows only from that side. */
    private static final double SIDELONG = 2.4;
    /**
     * Where that eye stands from the middle of the hood, ahead and aside, and its corners, the inner first: along its side
     * and up. The last closes it on the first, which changes no shape but counts its low end twice: deep enough for the back
     * of the hood to cover it as the dark it looks out of turns away.
     */
    private static final double[] SIDE_EYE = {0.4, 0.2};
    private static final double[][] SIDE_ALMOND = {{0.4, -0.2}, {0.12, 0.38}, {-0.2, 0.62}, {-0.42, 0.65}, {-0.1, -0.12}, {0.4, -0.2}};
    /** How far ahead what shines past the rim of the hood stands, seen from behind, and how far it leans back over its height: what hides it from beside the hood. */
    private static final double RIM = 0.95;
    private static final double RIM_LEANS = 0.165;
    /** How far aside and up each of its corners stands. */
    private static final double[][] PAST_RIM = {{0.14, 0.5}, {0.3, 1.04}, {0.5, 1.04}, {0.76, 0.25}, {0.6, -0.33}, {0.3, 0}};

    private PilgrimageBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.PILGRIMAGE, PilgrimageBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        PilgrimagePoses worn = PilgrimagePoses.numbered(pose.body());
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        double step = pose.step();
        boolean last = worn.stage() == PilgrimagePoses.LAST_MILE;
        b.ball(0.35 + 0.35 * step, 0.4, 0.16, 0.24, DARK).ball(0.35 - 0.35 * step, -0.4, 0.16, 0.24, DARK);
        robe(b, 0.05 * step, worn.bare());
        if (!last) {
            pack(b, bones, 0.06 * step, worn);
            hood(b, 0.06 * step, worn.bare());
            bent(bones, 0.06 * step);
        } else {
            wideHood(b, bones, 0.08 * step, worn);
        }
        staff(b, 0.1 * step, last);
        if (last) {
            sidelong(b, 0.08 * step, -1);
            sidelong(b, 0.08 * step, 1);
        }
        b.grow(0, GROWN[worn.stage()], 0).bones(bones.grown(GROWN[worn.stage()]).done());
        return b.shadow(1.25).sinking(pose.death());
    }

    /** The bones of it bent under its burden, {@code sway} aside: its ribs hang clear of the skull that leans out over them, or they would show through its eyes. */
    private static void bent(BoneSketch bones, double sway) {
        bones.cage(0.58, 0.45, 0.1, sway, 0, 0, 0, -1.1).skull(0.52, sway, 1.96, 0.5)
                .bone(0.11, 0.1, -0.6, 1.0, 0.45, -1.0, 1.1, 0.78, -1.12, 1.7).hand(0.78, -1.12, 1.7, 0.22, -0.4)
                .bone(0.11, 0.1, 0.6, 0.6, 0.35, 0.8, 0.3, 0.7, 0.55, 0.2).hand(0.7, 0.55, 0.2, 0.22, 0);
    }

    private static void robe(BeingSketch b, double sway, boolean bare) {
        double hem = bare ? 0.72 : 1.1;
        b.crag(0, 0, 0.04, hem, 0.75, hem * 0.8, SIDES, CLOAK_DARK);
        b.crag(0.05, sway, 0.7, hem * 0.86, 1.65, 0.62, SIDES, bare ? CLOAK_DARK : CLOAK);
    }

    /** The hood, too big for even this, its tip hanging back. */
    private static void hood(BeingSketch b, double sway, boolean bare) {
        b.crag(0.34, sway, 1.35, 0.74, 1.9, 0.82, SIDES, HOOD_SHADE);
        b.head(0.48, sway, 1.92, 0.78, HOOD, Face.hooded(DARK, 0.66, Face.Eyes.glowing(bare ? 0.12 : 0.16, 0.44, 0.3, EYES)));
        b.limb(0.28, sway, 2.56, 0.36, -0.3, sway * 2, 2.92, 0.2, HOOD).limb(-0.3, sway * 2, 2.92, 0.2, -0.75, sway * 4, 2.6, 0.05, HOOD_SHADE);
    }

    /** What it carries: a shrine of three roofs, or the cloth it keeps over it, and the yoke its lanterns hang from, a skull kept in each. */
    private static void pack(BeingSketch b, BoneSketch bones, double sway, PilgrimagePoses worn) {
        double x = -0.62;
        if (worn.stage() == PilgrimagePoses.ALONE) {
            b.crag(x, 0, 0.7, 0.62, 2.2, 0.8, 7, CLOTH).crag(x, 0, 2.2, 0.8, 2.75, 0.3, 7, CLOTH);
            b.limb(x - 0.5, 0.6, 1.6, 0.05, x + 0.7, -0.5, 2.3, 0.05, WOOD_DARK);
            bones.skull(x + 0.02, 0.28, 2.35, 0.24).skull(x - 0.13, -0.25, 2.1, 0.24);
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
            bones.skull(x, 0, z + 0.15, 0.26 - 0.02 * i);
        }
        double top = 1.75 + 0.66 * roofs;
        b.lamp(x, 0, top, 0.18, EYES).halo(x, 0, top, 0.4 * roofs, LAMP, 0.6);
        b.limb(-0.1, -2.1, 1.85 + 2 * sway, 0.08, -0.1, 2.1, 1.85 - 2 * sway, 0.08, WOOD);
        bones.shaft(0.08, 0.08, -0.1, -2.1, 1.85 + 2 * sway, -0.1, 2.1, 1.85 - 2 * sway);
        for (int i = 0; i < BossPoses.WEARS; i++) {
            double y = (i - 1.5) * 1.35;
            double z = 1.85 - sway * Math.signum(y);
            b.limb(-0.1, y, z, 0.03, -0.1, y, z - 0.5, 0.03, WOOD_DARK);
            b.lamp(-0.1, y, z - 0.75, 0.25, (i * 2 + i / 2) % BossPoses.WEARS < worn.worn() ? SPENT : LAMP);
            b.crag(-0.1, y, z - 0.55, 0.28, z - 0.4, 0.08, 6, ROOF);
            bones.skull(-0.1, y, z - 0.65, 0.17);
        }
    }

    /** Its hood thrown wide, a cave of eyes, its rags streaming behind it and its arms held out to what it sees; under it a skull all sockets. */
    private static void wideHood(BeingSketch b, BoneSketch bones, double sway, PilgrimagePoses worn) {
        for (int side = -1; side <= 1; side += 2) {
            b.limb(-0.5, 0.55 * side, 1.3, 0.42, -2.3, 1.1 * side + 3 * sway, 1.0 - sway * side, 0.06, side < 0 ? CLOAK : HOOD_SHADE);
            b.limb(0.3, 0.8 * side, 1.25, 0.26, 1.35, (0.95 + sway) * side, 1.3, 0.2, HOOD_SHADE)
                    .ball(1.5, (0.95 + sway) * side, 1.3, 0.14, DARK);
            bones.cage(0.36, 0.05, -0.5, 0.55 * side, 1.3, -2.1, 1.05 * side + 3 * sway, 1.0 - sway * side)
                    .bone(0.14, 0.3, 0.95 * side, 1.1, 0.85, 1.1 * side, 1.1, 1.35, (0.95 + sway) * side, 1.3)
                    .hand(1.35, (0.95 + sway) * side, 1.3, 0.3, 0);
        }
        b.limb(-0.6, 0, 1.6, 0.5, -2.7, -3 * sway, 1.5, 0.05, CLOAK);
        bones.cage(0.42, 0.04, -0.6, 0, 1.6, -2.5, -3 * sway, 1.5).skull(OPEN_X + 0.1, sway, OPEN_Z + 0.15, 0.82);
        b.crag(0.2, sway, 1.3, 0.95, 1.9, 1.05, SIDES, HOOD_SHADE);
        b.head(OPEN_X, sway, OPEN_Z, OPEN_R, HOOD, Face.hooded(DARK, 0.82, Face.Eyes.glowing(0, 0, 0, EYES)));
        b.limb(0, sway, 2.95, 0.5, -1.1, sway * 2, 3.3, 0.28, HOOD).limb(-1.1, sway * 2, 3.3, 0.28, -2.2, sway * 4, 2.9, 0.04, HOOD_SHADE);
        bones.shaft(0.2, 0.06, 0, sway, 2.95, -1.1, sway * 2, 3.3, -2, sway * 4, 2.95);
        for (OpenEyes pair : OPEN_EYES.subList(0, OPEN_EYES.size() - worn.worn())) {
            for (int side = -1; side <= 1; side += 2) {
                eye(b, sway, pair, side);
                double aside = side * pair.aside();
                bones.socket(OPEN_X + 0.35 * Math.cos(aside) * Math.cos(pair.up()), sway + 0.85 * Math.sin(aside),
                        OPEN_Z + 1.3 * Math.sin(pair.up()), 0.5 * pair.lengthwise());
            }
        }
    }

    /** What of its gaze is seen from {@code side}, and past the rim from behind, however many eyes have shut. */
    private static void sidelong(BeingSketch b, double sway, int side) {
        double looksX = Math.cos(SIDELONG);
        double looksY = Math.sin(SIDELONG) * side;
        double x = OPEN_X + SIDE_EYE[0];
        double y = sway + side * SIDE_EYE[1];
        b.facet(EYES, true, x - looksX, y - looksY, OPEN_Z, Arrays.stream(SIDE_ALMOND)
                .map(at -> new double[] {x + looksY * side * at[0], y - looksX * side * at[0], OPEN_Z + at[1]}).toList());
        b.facet(EYES, true, OPEN_X + OPEN_R * 2, sway, OPEN_Z, Arrays.stream(PAST_RIM)
                .map(at -> new double[] {OPEN_X + RIM - RIM_LEANS * at[1], sway + side * at[0], OPEN_Z + at[1]}).toList());
    }

    /** One eye of {@code pair} on its {@code side}: a flat almond in the dark of the hood, its inner corner low. */
    private static void eye(BeingSketch b, double sway, OpenEyes pair, int side) {
        double inner = -pair.lengthwise();
        double outer = pair.lengthwise();
        double lift = SLANT * pair.lengthwise();
        b.facet(EYES, true, OPEN_X, sway, OPEN_Z, List.of(inHood(sway, pair, side, inner, -lift),
                inHood(sway, pair, side, 0.35 * inner, pair.high() - 0.2 * lift), inHood(sway, pair, side, 0.4 * outer, pair.high() + 0.3 * lift),
                inHood(sway, pair, side, outer, lift), inHood(sway, pair, side, 0.1 * outer, -pair.high())));
    }

    /** A point {@code out} further aside than the middle of an eye, in radians, and {@code up} its face from there. */
    private static double[] inHood(double sway, OpenEyes pair, int side, double out, double up) {
        double aside = side * (pair.aside() + out);
        double forth = OPEN_R * (IN_HOOD * Math.cos(pair.up()) - Math.sin(LOOKS_UP) * up);
        return new double[] {OPEN_X + forth * Math.cos(aside), sway + forth * Math.sin(aside),
            OPEN_Z + OPEN_R * (IN_HOOD * Math.sin(pair.up()) + Math.cos(LOOKS_UP) * up)};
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
