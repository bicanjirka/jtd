package td.ui.being;

import td.util.ThreadConfined;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The pictures kept within a budget of pixels. Past it the picture shown least lately is dropped, one at a time:
 * dropping them all at once would paint everything on the board again in one frame.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class PictureShelf {

    private final long pixelBudget;
    /** The one shown least lately first. */
    private final Map<PictureKey, Picture> kept = new LinkedHashMap<>(256, 0.75f, true);
    private long keptPixels;

    PictureShelf(long pixelBudget) {
        this.pixelBudget = pixelBudget;
    }

    /** The picture kept under {@code key}, now the one shown most lately. */
    Optional<Picture> shown(PictureKey key) {
        return Optional.ofNullable(this.kept.get(key));
    }

    /** The kept picture of {@code key}'s art turned the fewest steps from its facing, now the one shown most lately. */
    Optional<Picture> nearestFacing(PictureKey key) {
        for (int away = 1; away <= key.facings() / 2; away++) {
            Picture near = this.kept.get(key.turnedTo(key.facing() + away));
            if (near == null) {
                near = this.kept.get(key.turnedTo(key.facing() - away));
            }
            if (near != null) {
                return Optional.of(near);
            }
        }
        return Optional.empty();
    }

    /** Keeps {@code picture} under {@code key}, dropping what was shown least lately past the budget, never it. */
    void keep(PictureKey key, Picture picture) {
        if (this.kept.putIfAbsent(key, picture) != null) {
            return;
        }
        this.keptPixels += picture.pixels();
        Iterator<Picture> eldest = this.kept.values().iterator();
        while (this.keptPixels > this.pixelBudget && eldest.hasNext()) {
            Picture dropped = eldest.next();
            if (dropped == picture) {
                return;
            }
            this.keptPixels -= dropped.pixels();
            eldest.remove();
        }
    }
}
