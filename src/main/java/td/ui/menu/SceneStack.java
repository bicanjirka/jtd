package td.ui.menu;

import td.ui.paint.Easing;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * Which scenes lie over the menu, the newest on top, and how long each has moved. A scene that comes always starts as
 * nothing on top of what is there, so the pointer may turn round at any moment and nothing jumps.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class SceneStack {

    private static final double SPREAD_SECONDS = 0.55;
    private static final double CLEAR_SECONDS = 0.7;
    /** How long the pointer may be between two cards before the scene goes. */
    private static final double LINGER_SECONDS = 0.35;
    private static final double START_SECONDS = 0.35;
    private static final double STOP_SECONDS = 0.6;

    private final double[] seconds;
    private final double[] pace;
    private final List<Layer> layers = new ArrayList<>();
    private OptionalInt pointed = OptionalInt.empty();
    private double offCards;

    /** One scene, or the bare menu where {@code scene} is empty, {@code share} of the way over what is under it. */
    record Layer(OptionalInt scene, double share) {

        double spread() {
            return Easing.inOut(this.share);
        }

        private Layer after(double passed) {
            double length = this.scene.isPresent() ? SPREAD_SECONDS : CLEAR_SECONDS;
            return new Layer(this.scene, Math.min(1, this.share + passed / length));
        }
    }

    SceneStack(int scenes) {
        this.seconds = new double[scenes];
        this.pace = new double[scenes];
        this.layers.add(new Layer(OptionalInt.empty(), 1));
    }

    /** The pointer is on card {@code scene}, or on none. */
    void point(OptionalInt scene) {
        this.pointed = scene;
        this.offCards = 0;
    }

    void advance(double passed) {
        this.offCards += passed;
        boolean isLingering = this.pointed.isEmpty() && this.offCards < LINGER_SECONDS;
        if (!isLingering && !this.layers.getLast().scene().equals(this.pointed)) {
            this.layers.add(new Layer(this.pointed, 0));
        }
        this.layers.replaceAll(layer -> layer.after(passed));
        while (this.layers.size() > 1 && this.layers.get(1).share() >= 1) {
            this.layers.removeFirst();
        }
        OptionalInt top = this.layers.getLast().scene();
        for (int i = 0; i < this.pace.length; i++) {
            boolean isMoving = top.equals(OptionalInt.of(i));
            this.pace[i] = Math.clamp(this.pace[i] + (isMoving ? passed / START_SECONDS : -passed / STOP_SECONDS), 0, 1);
            this.seconds[i] += passed * Easing.inOut(this.pace[i]);
        }
    }

    /** Whether nothing will move until the pointer does. */
    boolean isStill() {
        if (this.layers.size() > 1 || this.layers.getFirst().scene().isPresent() || this.pointed.isPresent()) {
            return false;
        }
        for (double each : this.pace) {
            if (each > 0) {
                return false;
            }
        }
        return true;
    }

    /** From the bottom up. */
    List<Layer> layers() {
        return List.copyOf(this.layers);
    }

    /** How far scene {@code scene} lies over the menu, 0 to 1: 0 unless it is the topmost. */
    double coverOf(int scene) {
        Layer top = this.layers.getLast();
        return top.scene().equals(OptionalInt.of(scene)) ? top.share() : 0;
    }

    double secondsOf(int scene) {
        return this.seconds[scene];
    }

    /** How awake scene {@code scene} is, 0 to 1. */
    double paceOf(int scene) {
        return Easing.inOut(this.pace[scene]);
    }
}
