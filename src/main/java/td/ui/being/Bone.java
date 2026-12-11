package td.ui.being;

import java.util.List;
import java.util.function.UnaryOperator;

/** One bone of a being that declares its own, in its own space: nothing paints it but an x-ray. */
public sealed interface Bone {

    /** This bone with each of its points where {@code way} takes it, {@code by} as wide. */
    Bone moved(UnaryOperator<BeingPoint> way, double by);

    /** A bone along {@code path}, rounded at both ends, {@code from} wide where it starts and {@code to} where it ends. */
    record Shaft(List<BeingPoint> path, double from, double to) implements Bone {

        public Shaft {
            path = List.copyOf(path);
        }

        @Override
        public Shaft moved(UnaryOperator<BeingPoint> way, double by) {
            return new Shaft(this.path.stream().map(way).toList(), this.from * by, this.to * by);
        }
    }

    /** A flat bone round its corners. */
    record Plate(List<BeingPoint> corners) implements Bone {

        public Plate {
            corners = List.copyOf(corners);
        }

        @Override
        public Plate moved(UnaryOperator<BeingPoint> way, double by) {
            return new Plate(this.corners.stream().map(way).toList());
        }
    }

    /** A spine with ribs across it on the screen, reaching so far aside of it at the neck and at the hips. */
    record Cage(BeingPoint neck, BeingPoint hips, double atNeck, double atHips) implements Bone {

        @Override
        public Cage moved(UnaryOperator<BeingPoint> way, double by) {
            return new Cage(way.apply(this.neck), way.apply(this.hips), this.atNeck * by, this.atHips * by);
        }
    }

    /** A skull on the screen, its face toward the eye whichever way the being faces. */
    record Skull(BeingPoint middle, double reach) implements Bone {

        @Override
        public Skull moved(UnaryOperator<BeingPoint> way, double by) {
            return new Skull(way.apply(this.middle), this.reach * by);
        }
    }

    /** A hole through every other bone. */
    record Socket(BeingPoint middle, double reach) implements Bone {

        @Override
        public Socket moved(UnaryOperator<BeingPoint> way, double by) {
            return new Socket(way.apply(this.middle), this.reach * by);
        }
    }
}
