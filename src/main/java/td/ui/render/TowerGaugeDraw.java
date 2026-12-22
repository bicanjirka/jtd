package td.ui.render;

import java.util.List;

/**
 * The gauges at a tower's foot: rows of symbols along the front edge of its footing, one under another, centred on
 * {@code x} with their top at {@code y}, giving exactly what the tower's art shows only as mood.
 */
public record TowerGaugeDraw(float x, float y, List<Row> rows) implements TowerEffectDraw {

    /** The front edge of the footing, where a gauge's top lies, as a share of a cell below the tower's centre. */
    public static final float TOP_CELLS = 0.43f;

    public TowerGaugeDraw {
        rows = List.copyOf(rows);
    }

    /** Gauges side by side, from the left. */
    public record Row(List<Gauge> gauges) {

        public Row {
            gauges = List.copyOf(gauges);
        }

        public static Row of(Gauge... gauges) {
            return new Row(List.of(gauges));
        }
    }

    /** What a gauge counts, and so the shape it is drawn in. */
    public sealed interface Gauge permits Tally, Rounds, Charges, Queue, Fill, Notches, Nest {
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
     * The rounds up to a counted one, {@code fired} of the {@code every} gone, the last of them drawn as {@code counted}
     * and lit once it is next.
     */
    public record Rounds(BulletRound counted, int fired, int every) implements Gauge {
    }

    /** A pip per spell, in the order they were bought. */
    public record Charges(List<Pip> pips) implements Gauge {

        public Charges {
            pips = List.copyOf(pips);
        }
    }

    /** A spell's pip, filled {@code share} of the way toward its cast: 1 when it is ready. */
    public record Pip(SpellLook spell, float share) {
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
     * @param fire  the fire what fills it burns as, whose colour it is drawn in
     */
    public record Fill(float share, FlameDraw.Fire fire) implements Gauge {
    }

    /**
     * A notch for each of {@code days}.
     *
     * @param full     how many of them are full, the last of these in part while it fills
     * @param backward how far all of them are lit in the backward day's colour, 0..1
     */
    public record Notches(int days, float full, float backward) implements Gauge {
    }

    /**
     * A row of a nest's {@code places}, the first ones holding {@code held}, the next to leave first, the rest empty; the
     * first empty one {@code share} of the way to holding a missile of {@code coming}.
     *
     * @param share 0 to 1
     */
    public record Nest(List<LoadedMissile> held, int places, LoadedMissile coming, float share) implements Gauge {

        public Nest {
            held = List.copyOf(held);
            if (held.size() > places) {
                throw new IllegalArgumentException("A nest holds no more than its places: " + held.size() + " of " + places);
            }
        }
    }

}
