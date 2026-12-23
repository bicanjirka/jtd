package td.ui.board;

import td.ui.render.GroundMood;
import td.util.ThreadConfined;

import java.util.LinkedHashMap;
import java.util.Optional;

/**
 * The darks worked out lately for the ground of one layout, so a mood that comes back is laid, not worked out again: a
 * fight goes through several, and sweeps each in over the last.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeptDarks {

    private static final int MOST_KEPT = 4;

    private Optional<GroundPainter.Layout> layout = Optional.empty();
    /** The one laid least lately first. */
    private final LinkedHashMap<GroundMood, GroundDark.Dark> kept = new LinkedHashMap<>(MOST_KEPT * 2, 0.75f, true);

    /** How {@code mood} opens the ground of {@code asked}. */
    GroundDark.Dark of(GroundPainter.Layout asked, GroundMood mood) {
        if (this.layout.filter(asked::equals).isEmpty()) {
            this.layout = Optional.of(asked);
            this.kept.clear();
        }
        GroundDark.Dark dark = this.kept.computeIfAbsent(mood, _ -> GroundDark.Dark.of(asked, mood));
        if (this.kept.size() > MOST_KEPT) {
            this.kept.pollFirstEntry();
        }
        return dark;
    }
}
