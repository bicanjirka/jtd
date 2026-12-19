package td.ui.render;

import java.util.List;

/**
 * A gauge at a tower's foot: a strip of symbols along the front edge of its footing, centred on {@code x} with its top
 * at {@code y}, giving exactly what the tower's art shows only as mood.
 */
public record TowerGaugeDraw(float x, float y, Gauge gauge) implements TowerEffectDraw {

    /** The front edge of the footing, where a gauge's top lies, as a share of a cell below the tower's centre. */
    public static final float TOP_CELLS = 0.43f;

    /** What a gauge counts, and so the shape it is drawn in. */
    public sealed interface Gauge permits Tally, Charges, Queue, Fill, Notches {
    }

    /**
     * Stacks up to a cap, the one that fades next {@code fading} of the way through its wait.
     *
     * @param fading 0 to 1
     */
    public record Tally(int stacks, float fading) implements Gauge {

        public Tally {
            if (stacks < 1) {
                throw new IllegalArgumentException("A tally shows at least one stack: " + stacks);
            }
        }
    }

    /**
     * A pip per ability in {@code tone}, each filled as far as its ability is toward a cast, 1 when ready.
     *
     * @param fills each 0 to 1, in the order the abilities were bought
     */
    public record Charges(EffectLook tone, List<Float> fills) implements Gauge {

        public Charges {
            fills = List.copyOf(fills);
        }
    }

    /**
     * The shells a magazine holds, in the order it fires them, the {@code front} first ones those the next firing
     * loads.
     */
    public record Queue(List<LoadedShell> shells, int front) implements Gauge {

        public Queue {
            shells = List.copyOf(shells);
        }
    }

    /**
     * A bar of what the tower uses up.
     *
     * @param share how full it is, 0 to 1
     */
    public record Fill(float share) implements Gauge {
    }

    /** A notch for each of {@code days}, {@code full} of them full; all of them lit while the day runs {@code backward}. */
    public record Notches(int days, int full, boolean backward) implements Gauge {
    }
}
