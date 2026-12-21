package td.ui.paint;

import td.util.ThreadConfined;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Kept pictures within a budget of pixels, and of count where a key could change every frame. Past either the picture
 * shown least lately is dropped, one at a time: a few large pictures must not hold the memory of thousands of small
 * ones, and dropping them all at once would paint everything on the board again in one frame.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class PictureShelf<K> {

    private final int mostKept;
    private final long pixelBudget;
    /** The one shown least lately first. */
    private final Map<K, Picture> kept = new LinkedHashMap<>(256, 0.75f, true);
    private long keptPixels;
    private long drops;

    private PictureShelf(int mostKept, long pixelBudget) {
        this.mostKept = mostKept;
        this.pixelBudget = pixelBudget;
    }

    /** A shelf bounded by its pixels alone, for keys drawn from a set that is bounded already. */
    public static <K> PictureShelf<K> ofPixels(long pixelBudget) {
        return new PictureShelf<>(Integer.MAX_VALUE, pixelBudget);
    }

    /** A shelf of at most {@code mostKept} pictures within {@code pixelBudget} pixels. */
    public static <K> PictureShelf<K> of(int mostKept, long pixelBudget) {
        return new PictureShelf<>(mostKept, pixelBudget);
    }

    /** The picture kept under {@code key}, now the one shown most lately. */
    public Optional<Picture> shown(K key) {
        return Optional.ofNullable(this.kept.get(key));
    }

    /** Keeps {@code picture} under {@code key}, dropping what was shown least lately past either budget, never it. */
    public void keep(K key, Picture picture) {
        Picture replaced = this.kept.put(key, picture);
        if (replaced != null) {
            this.keptPixels -= replaced.pixels();
        }
        this.keptPixels += picture.pixels();
        Iterator<Picture> eldest = this.kept.values().iterator();
        while ((this.keptPixels > this.pixelBudget || this.kept.size() > this.mostKept) && eldest.hasNext()) {
            Picture dropped = eldest.next();
            if (dropped == picture) {
                return;
            }
            this.keptPixels -= dropped.pixels();
            eldest.remove();
            this.drops++;
        }
    }

    /** What it holds now against its budget of pixels, and how many it has dropped since it was made. */
    public Tally tally() {
        return new Tally(this.kept.size(), this.keptPixels, this.pixelBudget, this.drops);
    }

    /** What a shelf holds, for a report. */
    public record Tally(int pictures, long pixels, long pixelBudget, long dropped) {
    }
}
