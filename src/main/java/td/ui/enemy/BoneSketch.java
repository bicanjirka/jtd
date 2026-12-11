package td.ui.enemy;

import td.ui.being.BeingPoint;
import td.ui.being.Bone;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The bones a being declares, under construction, in its own space as {@code BeingSketch} has its masses. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BoneSketch {

    private static final double KNUCKLE = 1.7;
    private static final int RING_POINTS = 10;

    private final List<Bone> bones = new ArrayList<>();

    /** A bone through {@code path} ({@code x, y, z} triples), {@code wide} and knuckled at both its ends. */
    BoneSketch bone(double wide, double... path) {
        this.joint(path[0], path[1], path[2], wide * KNUCKLE / 2);
        int last = path.length - 3;
        this.joint(path[last], path[last + 1], path[last + 2], wide * KNUCKLE / 2);
        return this.shaft(wide, wide, path);
    }

    /** One through {@code path}, {@code from} wide at its start and {@code to} at its end. */
    BoneSketch shaft(double from, double to, double... path) {
        this.bones.add(new Bone.Shaft(points(path), from, to));
        return this;
    }

    BoneSketch joint(double x, double y, double z, double reach) {
        return this.shaft(reach * 2, reach * 2, x, y, z);
    }

    /** A flat one round its corners. */
    BoneSketch plate(double... corners) {
        this.bones.add(new Bone.Plate(points(corners)));
        return this;
    }

    /** A spine from the first of {@code path} to the last, neck to hips, its ribs reaching {@code from} aside of it at the neck and {@code to} at the hips. */
    BoneSketch cage(double from, double to, double... path) {
        List<BeingPoint> spine = points(path);
        this.bones.add(new Bone.Cage(spine.getFirst(), spine.getLast(), from, to));
        return this;
    }

    BoneSketch skull(double x, double y, double z, double reach) {
        this.bones.add(new Bone.Skull(new BeingPoint(x, y, z), reach));
        return this;
    }

    BoneSketch socket(double x, double y, double z, double reach) {
        this.bones.add(new Bone.Socket(new BeingPoint(x, y, z), reach));
        return this;
    }

    /** A ring lying flat. */
    BoneSketch ring(double x, double y, double z, double reach, double wide) {
        double[] round = new double[(RING_POINTS + 1) * 3];
        for (int i = 0; i <= RING_POINTS; i++) {
            double angle = i * EnemyEffects.TAU / RING_POINTS;
            round[i * 3] = x + Math.cos(angle) * reach;
            round[i * 3 + 1] = y + Math.sin(angle) * reach;
            round[i * 3 + 2] = z;
        }
        return this.shaft(wide, wide, round);
    }

    /** A hand of three fingers spread {@code toward}, in radians. */
    BoneSketch hand(double x, double y, double z, double reach, double toward) {
        for (int finger = -1; finger <= 1; finger++) {
            double angle = toward + finger * 0.6;
            this.shaft(reach * 0.36, reach * 0.22, x, y, z, x + Math.cos(angle) * reach, y + Math.sin(angle) * reach, z);
        }
        return this;
    }

    /** What {@code part} builds along {@code +x}, turned {@code radians} in plan. */
    BoneSketch turned(double radians, Consumer<BoneSketch> part) {
        BoneSketch built = new BoneSketch();
        part.accept(built);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        built.bones.forEach(bone -> this.bones.add(bone.moved(point -> point.turned(cos, sin, 0), 1)));
        return this;
    }

    /** All of it grown {@code by} round the being's point. */
    BoneSketch grown(double by) {
        this.bones.replaceAll(bone -> bone.moved(point -> new BeingPoint(point.x() * by, point.y() * by, point.z() * by), by));
        return this;
    }

    List<Bone> done() {
        return List.copyOf(this.bones);
    }

    private static List<BeingPoint> points(double... path) {
        List<BeingPoint> points = new ArrayList<>(path.length / 3);
        for (int i = 0; i + 2 < path.length; i += 3) {
            points.add(new BeingPoint(path[i], path[i + 1], path[i + 2]));
        }
        return points;
    }
}
