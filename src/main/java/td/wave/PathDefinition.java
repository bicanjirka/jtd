package td.wave;

import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.PathSmoothing;

import java.util.List;

/**
 * One lane's authored corners, smoothing, waves, colour, pace and the shortcuts its walls bar. Colour and pace default
 * to white and {@code 1x}, and no wall bars a shortcut; set them with {@link #withColor}, {@link #withSpeed} and
 * {@link #withShortcuts}.
 */
public record PathDefinition(List<Point> corners, PathSmoothing smoothing, List<WaveDefinition> waves,
                              PathColor color, float speedMultiplier, List<ShortcutDefinition> shortcuts) {

    public PathDefinition {
        corners = List.copyOf(corners);
        waves = List.copyOf(waves);
        shortcuts = List.copyOf(shortcuts);
        if (corners.size() < 2) {
            throw new IllegalArgumentException("A path needs at least 2 corners, had " + corners.size());
        }
        if (speedMultiplier <= 0f) {
            throw new IllegalArgumentException("A path's speed multiplier must be positive, was " + speedMultiplier);
        }
    }

    /** An unsmoothed path. */
    public static PathDefinition of(List<Point> corners, List<WaveDefinition> waves) {
        return smoothed(corners, waves, PathSmoothing.none());
    }

    public static PathDefinition smoothed(List<Point> corners, List<WaveDefinition> waves, PathSmoothing smoothing) {
        return new PathDefinition(corners, smoothing, waves, PathColor.DEFAULT, 1f, List.of());
    }

    public PathDefinition withColor(PathColor color) {
        return new PathDefinition(this.corners, this.smoothing, this.waves, color, this.speedMultiplier, this.shortcuts);
    }

    /** The same lane with other waves. */
    public PathDefinition withWaves(List<WaveDefinition> waves) {
        return new PathDefinition(this.corners, this.smoothing, waves, this.color, this.speedMultiplier, this.shortcuts);
    }

    /** Multiplies the speed of every enemy this lane's waves send. */
    public PathDefinition withSpeed(float speedMultiplier) {
        return new PathDefinition(this.corners, this.smoothing, this.waves, this.color, speedMultiplier, this.shortcuts);
    }

    /** A wall on the lane bars each, until it comes down in play. */
    public PathDefinition withShortcuts(List<ShortcutDefinition> shortcuts) {
        return new PathDefinition(this.corners, this.smoothing, this.waves, this.color, this.speedMultiplier, shortcuts);
    }
}
