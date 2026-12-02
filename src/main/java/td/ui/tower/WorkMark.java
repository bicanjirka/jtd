package td.ui.tower;

import td.ui.being.Being;

/**
 * A small being a family lays with its kept head for what comes and goes or counts up (a lit lens, a loaded round, a
 * ribbon in the wind, a magazine), built along {@code +x} as the head is and placed with it. A family hands the same
 * instance for the same mark, so its pictures are found without measuring it. A mark must hold a mass: a kept picture
 * is cropped to its masses.
 *
 * <p>A mark that moves on its own (a stone afloat) is one kept picture moved off the head's place by {@code x, y} in
 * cells across and down the board and {@code z} up, never a picture per place.
 *
 * @param layer where it lies against the head
 */
public record WorkMark(Being being, Layer layer, double x, double y, double z) {

    /** Where a mark lies against the head. */
    public enum Layer {
        /** Behind the head: under it while it faces the viewer, over it else. */
        TRAILING,
        /** Over the head. */
        OVER,
        /** Under the head, whichever way it faces: beyond it from the viewer. */
        BEHIND
    }

    /** A mark that lies over the head. */
    public static WorkMark over(Being being) {
        return new WorkMark(being, Layer.OVER, 0, 0, 0);
    }

    /** A mark that trails behind the head. */
    public static WorkMark trailing(Being being) {
        return new WorkMark(being, Layer.TRAILING, 0, 0, 0);
    }

    /** A mark beyond the head from the viewer. */
    public static WorkMark behind(Being being) {
        return new WorkMark(being, Layer.BEHIND, 0, 0, 0);
    }

    /** This mark moved {@code across} and {@code down} the board and {@code up} off the head's place, in cells. */
    public WorkMark moved(double across, double down, double up) {
        return new WorkMark(this.being, this.layer, across, down, up);
    }

    /** Whether it is painted before the head, while the head faces the viewer or not. */
    boolean beneath(boolean facesViewer) {
        return switch (this.layer) {
            case TRAILING -> facesViewer;
            case OVER -> false;
            case BEHIND -> true;
        };
    }

    /** Whether it stands off the head's place. */
    boolean moved() {
        return this.x != 0 || this.y != 0 || this.z != 0;
    }
}
