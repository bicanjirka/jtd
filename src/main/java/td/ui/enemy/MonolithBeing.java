package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Bone;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A great standing stone that walks on two stone feet, runes cut round it and two narrow gold eyes high
 * up. Hits open veins of light in it, which close as it mends. Its first turn breaks it in three with that
 * light between; its last opens it, and what was inside hangs over the ground between the leaning leaves of its shell.
 */
final class MonolithBeing {

    private static final int SIDES = 5;
    private static final double SIDE = EnemyEffects.TAU / SIDES;
    /** From a block's corners in to the middle of its sides. */
    private static final double APOTHEM = Math.cos(SIDE / 2);
    /** What is laid on a block's side stands this much off it. */
    private static final double PROUD = 1.03;
    private static final Color[] STONE = {new Color(0x8C88B4), new Color(0x6C6894), new Color(0x5C5684)};
    private static final Color[] LIGHT = {new Color(0xB48CFF), new Color(0xC8A0FF)};
    private static final Color GOLD = BossLooks.of(EnemyLook.MONOLITH).lastLight();
    private static final Color CORE = new Color(0xFFF2C4);
    private static final Color AMBER = new Color(0xDC9E38);
    private static final Color DARK = BossLooks.of(EnemyLook.MONOLITH).dark();

    /** A ring of a block's corners: how high, how far out, how far its middle is ahead and how far its far side rises. */
    private record Ring(double z, double r, double x, double slant) {
    }

    private MonolithBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.MONOLITH, MonolithBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        BossPoses worn = BossPoses.numbered(pose.body());
        return switch (worn.phase()) {
            case 0 -> whole(pose, worn.wear());
            case 1 -> broken(pose, worn.wear());
            default -> opened(pose, worn.wear());
        };
    }

    private static Being whole(BeingPose pose, int wear) {
        BeingSketch b = new BeingSketch();
        feet(b, pose, STONE[0]);
        List<Ring> stone = List.of(new Ring(0.3, 0.9, 0, 0), new Ring(1.4, 1.04, 0, 0), new Ring(3.2, 0.84, 0.04 * pose.step(), 0),
                new Ring(wear > 2 ? 4 : 4.7, 0.5, 0.06 * pose.step(), wear > 2 ? -0.5 : 0.3));
        block(b, stone, 0, STONE[0]);
        Color light = BeingPainter.mix(LIGHT[0], Color.WHITE, 0.5 * pose.cast());
        runes(b, stone.get(1), 2, light);
        veins(b, stone.get(1), wear, light);
        eyes(b, stone.get(1), stone.get(2), 0, 2.85, GOLD);
        b.bones(entombed(0.04 * pose.step()));
        return b.halo(0.8, 0, 1.7, 1 + pose.cast(), LIGHT[0], 0.22 + 0.06 * wear + 0.3 * pose.cast()).shadow(1.05)
                .sinking(pose.death());
    }

    private static Being broken(BeingPose pose, int wear) {
        BeingSketch b = new BeingSketch();
        feet(b, pose, STONE[1]);
        double rock = 0.05 * pose.step();
        double gap = 0.55 + 0.1 * wear;
        Color light = BeingPainter.mix(LIGHT[1], Color.WHITE, 0.2 + 0.1 * wear + 0.3 * pose.cast());
        Ring low = new Ring(0.3, 1.0, 0, 0);
        double middle = 1.25 + gap;
        double top = middle + 1.0 + gap;
        b.flow(0, 0, 0.8, 0.74, rock, 0, top + 0.1, 0.56, light);
        block(b, List.of(low, new Ring(1.25, 0.92, 0, 0.12)), 0, STONE[1]);
        List<Ring> waist = List.of(new Ring(middle, 0.96, -rock, -0.1), new Ring(middle + 1.0, 0.9, rock, 0.1));
        block(b, waist, 0.35, STONE[1]);
        List<Ring> head = List.of(new Ring(top, 0.84, rock, -0.1), new Ring(top + 1.0, 0.7, rock * 2, 0),
                new Ring(top + 1.5, 0.3, rock * 2, 0.5));
        block(b, head, 0.1, STONE[1]);
        runes(b, low, 0.85, light);
        runes(b, waist.getFirst(), middle + 0.5, light);
        veins(b, low, wear, light);
        eyes(b, head.get(0), head.get(1), 0.1, top + 0.6, GOLD);
        b.bones(parted(middle, top, rock));
        return b.halo(0, 0, middle - 0.2, 1.4, LIGHT[1], 0.35 + 0.3 * pose.cast()).shadow(1.15).sinking(pose.death());
    }

    /** Three leaves of its shell round what was inside, leaning farther open as it is worn. */
    private static Being opened(BeingPose pose, int wear) {
        BeingSketch b = new BeingSketch();
        double lean = 0.5 + 0.2 * wear + 1.2 * pose.death();
        double tall = 1 - 0.5 * pose.death();
        double swell = (1 + 0.06 * pose.step() + 0.15 * pose.cast()) * (1 - pose.death());
        for (int i = 0; i < 3; i++) {
            b.turned(Math.PI + (i - 1) * EnemyEffects.TAU / 3, part -> {
                List<Ring> leaf = List.of(new Ring(0.1, 0.3, 0.55, 0), new Ring(1.3 * tall, 0.66, 0.85 + 0.2 * lean, 0),
                        new Ring(2.7 * tall, 0.5, 0.75 + 0.8 * lean, 0), new Ring(3.9 * tall, 0.12, 0.65 + 1.2 * lean, 0));
                block(part, leaf, 0, STONE[2], BeingPainter.mix(STONE[2], GOLD, 0.6));
                part.mark(GOLD, 0.12, new double[] {1, 0, 0.3}, 1.5 + 0.3 * lean, 0, 1.0, 1.55 + 0.4 * lean, 0.12, 1.6,
                        1.4 + 0.8 * lean, -0.05, 2.4);
            });
        }
        if (swell > 0) {
            List<Ring> crystal = List.of(new Ring(0.2, 0.2, 0, 0), new Ring(1.8, 0.64 * swell, 0, 0), new Ring(2.8, 0.5 * swell, 0, 0),
                    new Ring(4, 0.04, 0, 0));
            cut(b, crystal);
            eyes(b, crystal.get(1), crystal.get(2), 0, 2.35, DARK);
        }
        b.bones(hatched(lean));
        block(b, List.of(new Ring(3.75, 0.12, 0, 0), new Ring(4.2, 0.42, 0, 0), new Ring(5.0, 0.04, -0.1, 0)), 0.3, STONE[2]);
        return b.halo(0, 0, 1.8, 2.2, GOLD, 0.35 * swell).hover(0.5).shadow(1.4).done();
    }

    /** What was walled up in the stone. */
    private static List<Bone> entombed(double sway) {
        BoneSketch bones = new BoneSketch().skull(0.05 + sway, 0, 3.75, 0.4).cage(0.56, 0.42, sway, 0, 3.0, 0, 0, 1.35)
                .bone(0.11, 0, -0.3, 0.95, 0, 0.3, 0.95);
        for (int side = -1; side <= 1; side += 2) {
            bones.bone(0.1, 0, side * 0.5, 2.85, 0.1, side * 0.74, 1.9, 0.3, side * 0.6, 1.2).hand(0.3, side * 0.6, 1.2, 0.2, side * 0.6)
                    .bone(0.12, 0, side * 0.28, 0.9, 0.22, side * 0.44, 0.5, 0.2, side * 0.5, 0);
        }
        return bones.done();
    }

    /** The same broken apart with the stone, its joints hanging in the light between. */
    private static List<Bone> parted(double middle, double top, double rock) {
        BoneSketch bones = new BoneSketch().skull(rock, 0, top + 0.5, 0.44).cage(0.62, 0.46, rock, 0, middle + 0.95, -rock, 0, middle + 0.05)
                .joint(rock, 0, top - 0.3, 0.1).joint(0, 0, middle - 0.35, 0.1).bone(0.12, 0, -0.34, 0.95, 0, 0.34, 0.95);
        for (int side = -1; side <= 1; side += 2) {
            bones.bone(0.1, 0, side * 0.62, middle + 0.9, 0.2, side * 0.84, middle + 0.1).hand(0.25, side * 0.84, middle, 0.22, 0)
                    .bone(0.12, 0, side * 0.3, 0.8, 0.26, side * 0.52, 0);
        }
        return bones.done();
    }

    /** What hatched, upright in its shell, and the ribs that shell hung on. */
    private static List<Bone> hatched(double lean) {
        BoneSketch bones = new BoneSketch().skull(0, 0, 4.3, 0.4).shaft(0.14, 0.05, 0, 0, 3.9, 0, 0, 0.2).cage(0.46, 0.14, 0, 0, 3.2, 0, 0, 1.2);
        for (int i = 0; i < 3; i++) {
            bones.turned(Math.PI + (i - 1) * EnemyEffects.TAU / 3, leaf -> {
                leaf.shaft(0.15, 0.04, 0.6, 0, 0.3, 0.85 + 0.2 * lean, 0, 1.3, 0.75 + 0.8 * lean, 0, 2.7, 0.65 + 1.15 * lean, 0, 3.6);
                for (int rib = 0; rib < 4; rib++) {
                    double x = 0.72 + 0.1 * rib + 0.27 * rib * lean;
                    double z = 0.7 + 0.65 * rib;
                    double wide = 0.42 - 0.06 * rib;
                    leaf.shaft(0.07, 0.07, x + 0.12, -wide, z - 0.25, x, 0, z, x + 0.12, wide, z - 0.25);
                }
            });
        }
        return bones.done();
    }

    private static void feet(BeingSketch b, BeingPose pose, Color stone) {
        Color dark = BeingPainter.mix(stone, Color.BLACK, 0.3);
        b.stone(0.26 + 0.24 * pose.step(), 0.52, 0.24, 0.36, dark).stone(0.26 - 0.24 * pose.step(), -0.52, 0.24, 0.36, dark);
    }

    /** A block of cut stone up through {@code rings}, turned by {@code twist}. */
    private static void block(BeingSketch b, List<Ring> rings, double twist, Color color) {
        block(b, rings, twist, color, color);
    }

    /** One whose sides turned back, away from {@code +x}, are {@code behind}. */
    private static void block(BeingSketch b, List<Ring> rings, double twist, Color color, Color behind) {
        for (int k = 0; k + 1 < rings.size(); k++) {
            Ring low = rings.get(k);
            Ring high = rings.get(k + 1);
            for (int i = 0; i < SIDES; i++) {
                b.facet(Math.cos((i + 1) * SIDE) < 0 ? behind : color, false, (low.x() + high.x()) / 2, 0, (low.z() + high.z()) / 2, List.of(corner(low, i, twist),
                        corner(low, i + 1, twist), corner(high, i + 1, twist), corner(high, i, twist)));
            }
        }
        Ring top = rings.getLast();
        List<double[]> lid = new ArrayList<>();
        for (int i = 0; i < SIDES; i++) {
            lid.add(corner(top, i, twist));
        }
        b.facet(BeingPainter.mix(color, Color.WHITE, 0.15), false, top.x(), 0, rings.getFirst().z() - 1, lid);
    }

    /** A crystal up through {@code rings}, alight: palest where it looks, darker each side round from there. */
    private static void cut(BeingSketch b, List<Ring> rings) {
        for (int k = 0; k + 1 < rings.size(); k++) {
            Ring low = rings.get(k);
            Ring high = rings.get(k + 1);
            for (int i = -1; i < SIDES - 1; i++) {
                double ahead = Math.cos((i + 1) * SIDE);
                b.facet(ahead > 0.9 ? CORE : ahead > 0 ? GOLD : AMBER, true, 0, 0, (low.z() + high.z()) / 2,
                        List.of(corner(low, i, 0), corner(low, i + 1, 0), corner(high, i + 1, 0), corner(high, i, 0)));
            }
        }
    }

    private static double[] corner(Ring ring, int i, double twist) {
        double angle = (i + 0.5) * SIDE + twist;
        return new double[] {ring.x() + ring.r() * Math.cos(angle), ring.r() * Math.sin(angle),
            ring.z() - ring.slant() * Math.cos(angle)};
    }

    /** Its rune, a stem with two branches, on every side round {@code ring}, its middle {@code z} up. */
    private static void runes(BeingSketch b, Ring ring, double z, Color light) {
        double out = ring.r() * APOTHEM + 0.02;
        double[] facing = {1, 0, 0.3};
        for (int i = 0; i < SIDES; i++) {
            b.turned(i * SIDE, part -> part.mark(light, 0.1, facing, out, 0, z + 0.42, out, 0, z - 0.42)
                    .mark(light, 0.08, facing, out, -0.26, z + 0.32, out, 0, z + 0.06, out, 0.26, z + 0.32)
                    .mark(light, 0.08, facing, out, -0.2, z - 0.36, out, 0, z - 0.14, out, 0.2, z - 0.36));
        }
    }

    /** The veins hits have opened up the sides from {@code ring}, {@code wear} to a side. */
    private static void veins(BeingSketch b, Ring ring, int wear, Color light) {
        double out = ring.r() * APOTHEM + 0.02;
        for (int i = 0; i < SIDES; i++) {
            int side = i;
            b.turned(i * SIDE, part -> {
                for (int k = 0; k < wear; k++) {
                    double at = (k % 2 == 0 ? 0.42 : -0.42) * (1 - 0.2 * k);
                    double up = 0.35 + 0.35 * ((side + k) % 3);
                    part.mark(light, 0.07 + 0.02 * wear, new double[] {1, 0, 0.3}, out, at * 0.5, up, out, at, up + 0.4,
                            out - 0.02, at * 0.6, up + 0.8, out - 0.06, at * 0.9, up + 1.2);
                }
            });
        }
    }

    /**
     * Two slits in the face that looks ahead, {@code z} up between {@code low} and {@code high}, low where they near each
     * other; each runs on round its corner, so that it is seen from the side too.
     */
    private static void eyes(BeingSketch b, Ring low, Ring high, double twist, double z, Color color) {
        double middle = (low.x() + high.x()) / 2;
        for (int side = -1; side <= 1; side += 2) {
            b.facet(color, true, middle, 0, z, List.of(onSide(low, high, twist, side * 0.2, z - 0.18), onSide(low, high, twist, side, z - 0.06),
                    onSide(low, high, twist, side, z + 0.28), onSide(low, high, twist, side * 0.5, z + 0.1)));
            b.facet(color, true, middle, 0, z, List.of(onSide(low, high, twist, side, z - 0.06), onSide(low, high, twist, side * 1.4, z + 0.2),
                    onSide(low, high, twist, side, z + 0.28)));
        }
    }

    /**
     * A place on a block's sides {@code z} up between two of its rings, {@code round} from the middle of the face that
     * looks ahead: at 1 on its corner, at 3 on the next one.
     */
    private static double[] onSide(Ring low, Ring high, double twist, double round, double z) {
        int side = (int) Math.floor((round + 1) / 2);
        double across = (round + 1) / 2 - side;
        double up = (z - low.z()) / (high.z() - low.z());
        double[] from = between(corner(low, side - 1, twist), corner(high, side - 1, twist), up);
        double[] to = between(corner(low, side, twist), corner(high, side, twist), up);
        double[] at = between(from, to, across);
        return new double[] {at[0] * PROUD, at[1] * PROUD, at[2]};
    }

    private static double[] between(double[] a, double[] b, double share) {
        return new double[] {a[0] + (b[0] - a[0]) * share, a[1] + (b[1] - a[1]) * share, a[2] + (b[2] - a[2]) * share};
    }
}
