package td.ui.being;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * One bone of a being that declares its own, in its own space: nothing paints it but an x-ray.
 *
 * @param path the points it runs through: where it starts and ends, its corners, or its middle alone
 * @param from how wide it is where it starts, or how far it reaches from its middle
 * @param to   how wide it is where it ends
 */
public record Bone(Kind kind, List<BeingPoint> path, double from, double to) {

    /** What a bone looks like. Those told by the screen look the same whichever way the being faces. */
    public enum Kind {
        /** A bone along its path, rounded at both ends. */
        SHAFT,
        /** A flat bone round its path. */
        PLATE,
        /** A spine along its path with ribs across it, on the screen. */
        CAGE,
        /** A skull round its middle with its face toward the eye, on the screen. */
        SKULL,
        /** A hole round its middle through every other bone. */
        SOCKET
    }

    public Bone {
        path = List.copyOf(path);
    }

    public static Bone shaft(double from, double to, List<BeingPoint> path) {
        return new Bone(Kind.SHAFT, path, from, to);
    }

    public static Bone plate(List<BeingPoint> path) {
        return new Bone(Kind.PLATE, path, 0, 0);
    }

    public static Bone cage(double from, double to, List<BeingPoint> path) {
        return new Bone(Kind.CAGE, path, from, to);
    }

    public static Bone skull(BeingPoint middle, double reach) {
        return new Bone(Kind.SKULL, List.of(middle), reach, reach);
    }

    public static Bone socket(BeingPoint middle, double reach) {
        return new Bone(Kind.SOCKET, List.of(middle), reach, reach);
    }

    /** This bone with each of its points where {@code way} takes it, {@code by} as wide. */
    public Bone moved(UnaryOperator<BeingPoint> way, double by) {
        return new Bone(this.kind, this.path.stream().map(way).toList(), this.from * by, this.to * by);
    }
}
