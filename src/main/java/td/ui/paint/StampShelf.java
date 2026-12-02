package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Kept stamps within a count and a budget of pixels. Past either the stamp shown least lately is dropped, one at a
 * time: a key that changes every frame must not leak, a few large stamps must not hold the memory of thousands of
 * small ones, and dropping them all at once would paint every stamp on the board again in one frame.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class StampShelf<K> {

    private final int mostKept;
    private final long pixelBudget;
    /** The one shown least lately first. */
    private final Map<K, Stamp> kept = new LinkedHashMap<>(256, 0.75f, true);
    private long keptPixels;

    StampShelf(int mostKept, long pixelBudget) {
        this.mostKept = mostKept;
        this.pixelBudget = pixelBudget;
    }

    record Stamp(BufferedImage image, int centreX, int centreY) {

        long pixels() {
            return (long) this.image.getWidth() * this.image.getHeight();
        }
    }

    /** The stamp kept under {@code key}, now the one shown most lately. */
    Optional<Stamp> shown(K key) {
        return Optional.ofNullable(this.kept.get(key));
    }

    /** Keeps {@code stamp} under {@code key}, dropping what was shown least lately past either budget, never it. */
    void keep(K key, Stamp stamp) {
        Stamp replaced = this.kept.put(key, stamp);
        if (replaced != null) {
            this.keptPixels -= replaced.pixels();
        }
        this.keptPixels += stamp.pixels();
        Iterator<Stamp> eldest = this.kept.values().iterator();
        while ((this.keptPixels > this.pixelBudget || this.kept.size() > this.mostKept) && eldest.hasNext()) {
            Stamp dropped = eldest.next();
            if (dropped == stamp) {
                return;
            }
            this.keptPixels -= dropped.pixels();
            eldest.remove();
        }
    }
}
