package td.ui.tower;

import td.ui.being.Being;

/**
 * A small being a family lays with its kept head for what comes and goes or counts up (a lit lens, a loaded round, a
 * ribbon in the wind, a magazine), built along {@code +x} as the head is and placed with it. A family hands the same
 * instance for the same mark, so its pictures are found without measuring it. A mark must hold a mass: a kept picture
 * is cropped to its masses.
 *
 * @param layer where it lies against the head
 */
public record WorkMark(Being being, Layer layer) {

    /** Where a mark lies against the head. */
    public enum Layer {
        /** Behind the head: under it while it faces the viewer, over it else. */
        TRAILING,
        /** Over the head. */
        OVER
    }

    /** A mark that lies over the head. */
    public static WorkMark over(Being being) {
        return new WorkMark(being, Layer.OVER);
    }

    /** A mark that trails behind the head. */
    public static WorkMark trailing(Being being) {
        return new WorkMark(being, Layer.TRAILING);
    }

    /** Whether it is painted before the head, while the head faces the viewer or not. */
    boolean beneath(boolean facesViewer) {
        return switch (this.layer) {
            case TRAILING -> facesViewer;
            case OVER -> false;
        };
    }
}
