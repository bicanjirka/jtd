package td.ui.place;

import java.awt.Color;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** The windows of the city's houses, laid once all of it stands, and only those that are seen whole: a sliver of one reads as a spark. */
final class CityWindows {

    private final List<Window> windows = new ArrayList<>();

    /** One in what was laid on the city before as many pieces as {@code since} counts. */
    private record Window(Shape shape, int since) {
    }

    /** Remembers {@code shape} in the house laid last on {@code onto}. */
    void cut(LaidPieces onto, Shape shape) {
        this.windows.add(new Window(shape, onto.count()));
    }

    /** Lays those on {@code back} in {@code tone} that nothing laid on it later hides, nor anything of {@code front}. */
    void lay(LaidPieces back, LaidPieces front, Color tone) {
        for (Window window : this.windows) {
            if (!back.hidesSince(window.since(), window.shape()) && !front.hidesSince(0, window.shape())) {
                back.lay(window.shape(), tone);
            }
        }
    }
}
