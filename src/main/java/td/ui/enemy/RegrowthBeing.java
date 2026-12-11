package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Salamander's boss, the Regrowth: a low broad lizard in plates of old orange hide. Each
 * phase it is bigger and more of it is new flesh: legs and gills it never had, and eyes. Hits tear its plates off.
 */
final class RegrowthBeing {

    private static final Color HIDE = new Color(0xCF4F1C);
    private static final Color DARK = new Color(0x6E2415);
    private static final Color THIGH = new Color(0xA63C18);
    private static final Color STRIPE = new Color(0xFFC01E);
    private static final Color NEW = new Color(0x9BCB1E);
    private static final Color EYE = new Color(0xFFE14A);
    private static final Color PUPIL = new Color(0x2A0F12);
    private static final Color DEEP = new Color(0x35520E);
    private static final Color FANG = new Color(0xFFF1D2);
    private static final double[] PLATES = {0.5, 0.08, -0.36, -0.8};
    private static final double[] PLATE_WIDTHS = {0.6, 0.5, 0.44, 0.5};
    private static final double SIZE = 1.15;
    /** How much bigger each phase makes it. */
    private static final double GROWTH = 0.15;

    private final BeingSketch sketch = new BeingSketch();
    private final double scale;

    private RegrowthBeing(double scale) {
        this.scale = scale;
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.REGROWTH, RegrowthBeing::whole, EnemyLook.REGROWTH_TAIL, RegrowthTailBeing::drawn);
    }

    private static Being whole(BeingPose pose) {
        return new RegrowthBeing(SIZE + GROWTH * BossPoses.numbered(pose.phase()).phase()).drawn(pose);
    }

    private Being drawn(BeingPose pose) {
        BossPoses worn = BossPoses.numbered(pose.phase());
        int phase = worn.phase();
        double step = pose.step();
        for (int side = -1; side <= 1; side += 2) {
            this.leg(0.42, side, 0.5, step * side, THIGH, HIDE);
            this.leg(-0.72, side, -0.55, -step * side, THIGH, HIDE);
            if (phase >= 1) {
                this.leg(-0.14, side, 0.1, -step * side, DEEP, NEW);
            }
            if (phase >= 3) {
                this.leg(-1.0, side, -1.1, step * side, DEEP, NEW);
            }
        }
        Color flesh = phase == 0 ? HIDE : BeingPainter.mix(HIDE, NEW, 0.25 * phase);
        this.slab(0.14, 0.5, 0.86, BeingPainter.mix(DARK, DEEP, phase / 4.0), -1.2, 0.22, -0.85, 0.6, -0.2, 0.44, 0.4, 0.68, 0.85, 0.4);
        // Under the plates it is new all through.
        this.slab(0.46, 0.64, 0.82, NEW, -1.05, 0.16, -0.8, 0.46, -0.2, 0.34, 0.4, 0.52, 0.75, 0.3);
        for (int i = 0; i < 4; i++) {
            this.flat(DEEP, 0.5 - 0.36 * i, 0, 0.66, 0.4 - 0.36 * i, 0.12, 0.66, 0.28 - 0.36 * i, 0, 0.66, 0.4 - 0.36 * i, -0.12, 0.66);
        }
        int bare = phase == 3 ? 2 : Math.min(phase, 1);
        int left = PLATES.length - bare - Math.max(0, worn.wear() - bare);
        for (int i = left - 1; i >= 0; i--) {
            this.plate(PLATES[i], PLATE_WIDTHS[i]);
        }
        this.gills(phase, pose.cast());
        this.head(phase, flesh);
        return this.sketch.bones(bones(phase, step, pose.cast()).grown(this.scale).done()).shadow(1.15 * this.scale).sinking(pose.death());
    }

    private static BoneSketch bones(int phase, double step, double cast) {
        BoneSketch bones = new BoneSketch().shaft(0.13, 0.1, 0.95, 0, 0.7, -1.25, 0, 0.35);
        for (int i = 0; i < 9; i++) {
            bones.joint(0.62 - 0.22 * i, 0, 0.7 - 0.02 * i, 0.11 - 0.004 * i);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                double x = 0.34 - 0.16 * i;
                double wide = 0.5 - 0.03 * Math.abs(i - 1);
                bones.shaft(0.07, 0.05, x, 0, 0.7, x + 0.02, side * wide * 0.7, 0.75, x - 0.14, side * wide, 0.5);
            }
            legBones(bones, 0.42, side, 0.5, step * side);
            legBones(bones, -0.72, side, -0.55, -step * side);
            if (phase >= 1) {
                legBones(bones, -0.14, side, 0.1, -step * side);
            }
            if (phase >= 3) {
                legBones(bones, -1.0, side, -1.1, step * side);
            }
            for (int i = Math.min(phase, 2); i >= 0; i--) {
                double round = Math.toRadians(66 + 30 * i);
                double out = 0.46 + 0.2 * phase + 0.12 * cast - 0.08 * i;
                double x = 0.86 - 0.08 * i;
                bones.shaft(0.08, 0.04, x, side * 0.44, 0.6, x + Math.cos(round) * out * 0.6, side * (0.46 + Math.sin(round) * out * 0.6), 0.8,
                        x + Math.cos(round) * out - 0.2, side * (0.46 + Math.sin(round) * out), 0.88);
            }
        }
        return skull(bones, phase);
    }

    /** A lizard's skull from above: a wedge of bone, its teeth along it and a socket for every eye. */
    private static BoneSketch skull(BoneSketch bones, int phase) {
        bones.plate(0.78, 0.22, 0.75, 1.0, 0.5, 0.75, 1.42, 0.42, 0.75, 1.76, 0.14, 0.75, 1.76, -0.14, 0.75, 1.42, -0.42, 0.75,
                1.0, -0.5, 0.75, 0.78, -0.22, 0.75);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                double x = 1.2 + 0.16 * i;
                double y = side * (0.66 - 0.1 * i);
                bones.plate(x, y * 0.94, 0.4, x + 0.14, y * 0.82, 0.4, x + 0.11, y * 1.2, 0.22);
            }
            bones.socket(1.26, side * 0.25, 0.78, 0.17).socket(1.64, side * 0.08, 0.75, 0.05);
            if (phase >= 2) {
                bones.socket(0.98, side * 0.36, 0.78, 0.1);
            }
            if (phase == 3) {
                bones.socket(1.48, side * 0.2, 0.78, 0.07);
            }
        }
        return bones;
    }

    private static void legBones(BoneSketch bones, double x, int side, double ahead, double step) {
        double kx = x + ahead * 0.35 + 0.1 * step;
        double fx = x + ahead + 0.26 * step;
        bones.bone(0.1, x, side * 0.28, 0.5, kx, side * 0.96, 0.5).bone(0.09, kx, side * 0.96, 0.5, fx, side * 1.24, 0.1);
        for (int toe = -1; toe <= 1; toe++) {
            bones.shaft(0.07, 0.05, fx, side * 1.24, 0.1, fx + 0.22 * toe, side * (1.48 - 0.06 * Math.abs(toe)), 0.04);
        }
    }

    /** Fronds swept back from its neck, more of them and longer each phase. */
    private void gills(int phase, double cast) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = Math.min(phase, 2); i >= 0; i--) {
                double round = Math.toRadians(66 + 30 * i);
                double out = 0.5 + 0.2 * phase + 0.12 * cast - 0.08 * i;
                double dx = Math.cos(round);
                double dy = Math.sin(round);
                double x = 0.86 - 0.08 * i;
                double y = 0.46;
                double mx = x + dx * out * 0.6;
                double my = y + dy * out * 0.6;
                double tx = x + dx * out - 0.22;
                double ty = y + dy * out;
                this.flat(DEEP, x + 0.14, side * y, 0.6, mx + 0.12, side * my, 0.8, tx, side * ty, 0.9, mx - 0.08, side * my, 0.74,
                        x - 0.16, side * y, 0.56);
                this.flat(NEW, x + 0.14, side * y, 0.62, mx + 0.12, side * my, 0.82, tx, side * ty, 0.92, mx + 0.01, side * my, 0.8);
            }
        }
    }

    /** A broad wedge with its teeth bared. */
    private void head(int phase, Color skin) {
        this.slab(0.1, 0.3, 0.96, DARK, 0.7, 0.42, 1.0, 0.68, 1.5, 0.6, 1.86, 0.26);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                double x = 1.2 + 0.16 * i;
                double y = side * (0.66 - 0.1 * i);
                this.flat(FANG, x, y * 0.96, 0.36, x + 0.16, y * 0.82, 0.36, x + 0.12, y * 1.24, 0.2);
            }
        }
        this.slab(0.34, 0.76, 0.72, skin, 0.62, 0.36, 0.96, 0.66, 1.45, 0.56, 1.82, 0.22);
        this.flat(phase >= 2 ? NEW : STRIPE, 0.62, 0.1, 0.78, 1.2, 0.16, 0.79, 1.56, 0, 0.78, 1.2, -0.16, 0.79, 0.62, -0.1, 0.78);
        for (int side = -1; side <= 1; side += 2) {
            this.flat(BeingPainter.mix(skin, PUPIL, 0.55), 1.0, side * 0.62, 0.84, 1.1, side * 0.3, 0.92, 1.66, side * 0.12, 0.9, 1.5, side * 0.5, 0.8);
            this.eye(1.3, side * 0.37, 0.19);
            if (phase >= 2) {
                this.eye(1.02, side * 0.48, 0.13);
            }
            if (phase == 3) {
                this.eye(1.52, side * 0.24, 0.11);
            }
        }
    }

    /** A slit eye, slanting in toward its snout. */
    private void eye(double x, double y, double wide) {
        double in = Math.signum(y) * wide * 0.45;
        this.flat(EYE, x - wide, y + in, 0.94, x + wide * 0.1, y + in * 1.6, 0.94, x + wide * 1.3, y - in * 1.4, 0.94, x - wide * 0.2, y - in * 1.2, 0.94);
        this.flat(PUPIL, x - wide * 0.1, y + in * 1.3, 0.98, x + wide * 0.35, y, 0.98, x - wide * 0.05, y - in, 0.98, x - wide * 0.2, y, 0.98);
    }

    /** A plate of old hide across its back, the halves either side of its ridge apart in tone. */
    private void plate(double x, double wide) {
        for (int side = -1; side <= 1; side += 2) {
            this.flat(side < 0 ? HIDE : BeingPainter.mix(HIDE, DARK, 0.28), x + 0.2, 0, 0.82, x + 0.14, side * wide, 0.56,
                    x - 0.16, side * wide * 1.05, 0.56, x - 0.3, 0, 0.94);
        }
        this.flat(STRIPE, x + 0.14, 0, 0.9, x - 0.1, 0.12, 0.92, x - 0.34, 0, 0.96, x - 0.1, -0.12, 0.92);
    }

    /** A leg out from {@code x}, its foot {@code ahead} of there. */
    private void leg(double x, int side, double ahead, double step, Color shade, Color skin) {
        double kx = x + ahead * 0.35 + 0.1 * step;
        double fx = x + ahead + 0.26 * step;
        this.flat(shade, x + 0.24, side * 0.4, 0.4, kx + 0.14, side * 1.02, 0.5, kx - 0.16, side * 1.0, 0.5, x - 0.22, side * 0.4, 0.4);
        this.flat(skin, kx + 0.14, side * 0.96, 0.52, fx + 0.16, side * 1.26, 0.1, fx - 0.14, side * 1.26, 0.1, kx - 0.16, side * 0.94, 0.52);
        for (int toe = -1; toe <= 1; toe++) {
            this.flat(skin, fx - 0.1, side * 1.22, 0.1, fx + 0.1, side * 1.2, 0.1, fx + 0.1 + 0.24 * toe, side * (1.54 - 0.06 * Math.abs(toe)), 0.04);
        }
    }

    /** A flat piece through the given corners, three numbers each. */
    private void flat(Color color, double... corners) {
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < corners.length; i += 3) {
            points.add(new double[] {corners[i] * this.scale, corners[i + 1] * this.scale, corners[i + 2] * this.scale});
        }
        this.sketch.facet(color, false, points.getFirst()[0], 0, -5, points);
    }

    /** A block of the outline {@code half} gives, pairs of how far along and how far aside, and the same on its other side. */
    private void slab(double z0, double z1, double top, Color color, double... half) {
        List<double[]> foot = new ArrayList<>();
        for (int i = 0; i < half.length; i += 2) {
            foot.add(this.point(half[i], half[i + 1], z0));
        }
        for (int i = half.length - 2; i >= 0; i -= 2) {
            foot.add(this.point(half[i], -half[i + 1], z0));
        }
        double middle = foot.stream().mapToDouble(corner -> corner[0]).average().orElse(0);
        List<double[]> roof = foot.stream()
                .map(corner -> new double[] {middle + (corner[0] - middle) * top, corner[1] * top, z1 * this.scale}).toList();
        for (int i = 0; i < foot.size(); i++) {
            int next = (i + 1) % foot.size();
            this.sketch.facet(color, false, middle, 0, (z0 + z1) / 2 * this.scale,
                    List.of(foot.get(i), foot.get(next), roof.get(next), roof.get(i)));
        }
        this.sketch.facet(color, false, middle, 0, z0 * this.scale, roof);
    }

    private double[] point(double x, double y, double z) {
        return new double[] {x * this.scale, y * this.scale, z * this.scale};
    }
}
