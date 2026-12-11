package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * The Golem's boss, the Landslide: golems that lay down on one another and slept until a wood grew on their backs. The
 * whole is eight of them, a half four, a quarter two, an eighth one. Hits wake them, their eyes opening a few at a time,
 * shake the wood off them and work them apart; a shield turns their stone pale.
 */
final class LandslideBeing {

    private static final Color SHADOWED = new Color(0x57534F);
    private static final Color STONE = new Color(0x7B766D);
    private static final Color WORN = new Color(0x98917F);
    private static final Color HARD = new Color(0xD3DCE0);
    private static final Color MOSS = new Color(0x7DA64A);
    private static final Color PINE = new Color(0x3E7D4B);
    private static final Color SHUT = new Color(0x35312E);
    private static final Color EYE = new Color(0xE4FFB4);
    private static final Color SEAM = new Color(0xB6F07E);
    private static final double HARDENS = 0.62;
    /** How far apart hits have worked the stones ahead and the stones behind, by how far worn it is. */
    private static final double[] PARTED = {0.02, 0.07, 0.12, 0.18};

    /** By size: the golems it is made of, from the one that wakes first. */
    private static final List<List<Golem>> SIZES = List.of(
            List.of(Golem.of(0.42, 0.36, 0.5, 0.56, 1.36, 0.36, 5), Golem.of(0.42, -0.36, 0.45, 0.56, 1.22, 0.36, 5),
                    Golem.of(0.78, 0.95, 0, 0.42, 0.74, 0.3, 5), Golem.of(0.78, -0.95, 0, 0.42, 0.68, 0.3, 5),
                    Golem.of(-0.3, 0.3, 0.7, 0.66, 2.2, 0.24, 6).withWood(), Golem.of(-0.36, -0.42, 0.6, 0.6, 1.75, 0.24, 5).withWood(),
                    Golem.of(-0.66, 0.82, 0, 0.5, 1.0, 0.32, 5).withWood(), Golem.of(-0.66, -0.82, 0, 0.5, 0.9, 0.32, 5).withWood()),
            List.of(Golem.of(0.42, 0, 0.5, 0.58, 1.45, 0.4, 5), Golem.of(0.6, 0.88, 0, 0.46, 0.8, 0.32, 5),
                    Golem.of(0.6, -0.88, 0, 0.46, 0.74, 0.32, 5), Golem.of(-0.4, 0, 0.3, 0.88, 2.0, 0.3, 6).withWood()),
            List.of(Golem.of(0.2, 0, 0.95, 0.56, 1.8, 0.36, 5).withWood(), Golem.of(-0.06, 0, 0.14, 0.88, 1.1, 0.62, 6)),
            List.of(Golem.of(0, 0, 0.16, 0.8, 1.5, 0.44, 6).withWood()));
    /** By size and how far worn it is: how many of its golems are awake. */
    private static final int[][] AWAKE = {{2, 4, 6, 8}, {1, 2, 3, 4}, {1, 1, 2, 2}, {1, 1, 1, 1}};

    /** The size that is one golem on another's back, all its bones the rider's. */
    private static final int RIDDEN = 2;

    /** One golem of it: where it lies, then the height and the width of its foot and of its top. */
    private record Golem(double x, double y, double z0, double r0, double z1, double r1, int sides, boolean wooded) {

        static Golem of(double x, double y, double z0, double r0, double z1, double r1, int sides) {
            return new Golem(x, y, z0, r0, z1, r1, sides, false);
        }

        /** With a tree on it. */
        Golem withWood() {
            return new Golem(this.x, this.y, this.z0, this.r0, this.z1, this.r1, this.sides, true);
        }

        Golem at(double dx, double dy) {
            return new Golem(this.x + dx, this.y + dy, this.z0, this.r0, this.z1, this.r1, this.sides, this.wooded);
        }
    }

    private LandslideBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LANDSLIDE, LandslideBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        LandslidePoses worn = LandslidePoses.numbered(pose.phase());
        double step = pose.step();
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        limbs(b, worn, step);
        List<Golem> golems = SIZES.get(worn.size());
        int awake = gone > 0 ? 0 : AWAKE[worn.size()][worn.wear()];
        double parted = worn.size() == LandslidePoses.SIZES - 1 ? 0 : PARTED[worn.wear()];
        BoneSketch bones = new BoneSketch();
        for (int i = 0; i < golems.size(); i++) {
            Golem golem = golems.get(i);
            // What stands on the ground swings as it steps, and what it carries rocks.
            double swing = golem.z0() == 0 ? 0.14 * step * Math.signum(golem.y()) * Math.signum(golem.x()) : 0;
            double rock = golem.z0() == 0 ? 0 : 0.05 * step;
            Golem lies = golem.at(Math.signum(golem.x()) * parted + swing, rock);
            golem(b, lies, worn, i < awake, i);
            if (worn.size() != RIDDEN || i == 0) {
                bones(bones, lies);
            }
        }
        if (worn.size() < 2) {
            b.crag(0, 0, 0.1, 0.62, 0.85, 0.2, 6, worn.wear() == LandslidePoses.WEARS - 1 && gone == 0 ? SEAM : toned(SHADOWED, worn));
        }
        if (worn.size() > 1) {
            limbBones(bones, step);
        }
        return b.bones(bones.done()).shadow(1.15).sinking(gone);
    }

    /** What a small one stands on, and an eighth's fists. */
    private static void limbs(BeingSketch b, LandslidePoses worn, double step) {
        if (worn.size() < 2) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            b.crag(0.1 + 0.22 * step * side, side * 0.46, 0, 0.34, 0.34, 0.28, 5, toned(SHADOWED, worn));
            b.crag(0.28 - 0.26 * step * side, side * 0.98, 0.2, 0.22, 0.72, 0.34, 5, toned(STONE, worn));
        }
    }

    /** Every stone of it is somebody: a skull over a curl of ribs. */
    private static void bones(BoneSketch bones, Golem g) {
        double high = g.z1() - g.z0();
        double wide = (g.r0() + g.r1()) / 2;
        double skull = 0.12 + 0.3 * wide;
        bones.skull(g.x() + 0.12, g.y(), g.z1() - high * 0.1, skull)
                .cage(wide * 0.75, wide * 0.5, g.x(), g.y(), g.z1() - high * 0.1 - skull * 3.2, g.x(), g.y(), Math.min(g.z0() - 0.1, g.z1() - 1.6));
    }

    private static void limbBones(BoneSketch bones, double step) {
        for (int side = -1; side <= 1; side += 2) {
            double x = 0.28 - 0.26 * step * side;
            bones.bone(0.12, 0, side * 0.22, 0.3, 0.1 + 0.22 * step * side, side * 0.46, 0)
                    .bone(0.13, 0, side * 0.5, 0.95, x, side * 0.92, 0.5).hand(x, side * 0.92, 0.5, 0.26, 0.4 * side);
        }
    }

    private static void golem(BeingSketch b, Golem g, LandslidePoses worn, boolean isAwake, int number) {
        Color stone = toned(number % 3 == 0 ? WORN : number % 3 == 1 ? STONE : BeingPainter.mix(STONE, SHADOWED, 0.4), worn);
        b.crag(g.x(), g.y(), g.z0(), g.r0(), g.z1(), g.r1(), g.sides(), stone);
        double high = g.z1() - g.z0();
        double up = g.z0() + high * 0.66;
        double out = (g.r0() + (g.r1() - g.r0()) * 0.66) * Math.cos(Math.PI / g.sides()) + 0.03;
        double eye = 0.05 + 0.07 * g.r0();
        for (int side = -1; side <= 1; side += 2) {
            b.lamp(g.x() + out, g.y() + side * g.r0() * 0.3, up, isAwake ? eye : eye * 0.7, isAwake ? EYE : SHUT);
        }
        // Hits shake the wood off it.
        double wood = 1 - 0.22 * worn.wear();
        if (g.wooded()) {
            Color moss = worn.hardened() ? BeingPainter.mix(MOSS, HARD, 0.6) : MOSS;
            b.crag(g.x(), g.y(), g.z1() - high * 0.2 * wood, g.r1() + (g.r0() - g.r1()) * 0.2 * wood + 0.04, g.z1() + 0.07, g.r1() * 0.8, g.sides(), moss);
            if (number % 4 <= 3 - worn.wear()) {
                pine(b, g.x() - 0.05, g.y(), g.z1() + 0.02, 0.5 + 0.1 * number % 3);
            }
        }
    }

    private static void pine(BeingSketch b, double x, double y, double z, double tall) {
        b.crag(x, y, z, 0.26, z + tall, 0.02, 5, PINE);
        b.crag(x, y, z + tall * 0.5, 0.19, z + tall * 1.35, 0.01, 5, PINE);
    }

    private static Color toned(Color stone, LandslidePoses worn) {
        return worn.hardened() ? BeingPainter.mix(stone, HARD, HARDENS) : stone;
    }
}
