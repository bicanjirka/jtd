package td.ui.paint;

import td.util.ThreadConfined;
import td.util.Threads;

import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

/**
 * Everything one painter keeps from one paint to the next: each {@link Part} a look keeps (its stamps, its glows, its
 * beings' pictures), and the one allowance a paint of the board spends on pictures seen for the first time. The painter
 * that owns it paints through it ({@link #paint}, {@link #paintBoard}): only inside one is it reachable
 * ({@link #current}), and only on the one thread that paints with it, so nothing in it is locked.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class KeptPictures {

    private static final ScopedValue<KeptPictures> PAINTING = ScopedValue.newInstance();
    private static final double PLAIN_SLACK = 1e-6;
    /** How long a paint of the board may spend painting pictures it has not kept yet. */
    private static final long FIRST_SIGHT_NANOS = 2_000_000L;
    /** A paint of the board that took less than this leaves the frame time to paint wanted pictures, up to {@link #WARM_NANOS}. */
    private static final long WARM_BELOW_NANOS = 8_000_000L;
    private static final long WARM_NANOS = 2_000_000L;

    private final FirstSightAllowance allowance = new FirstSightAllowance();
    /** Each part made so far; asked for by its key, never walked. */
    private final Map<Part<?>, Object> parts = new HashMap<>();
    /** What paints wanted pictures in the time a paint of the board left, in the order the parts were made. */
    private final List<LongConsumer> warmers = new ArrayList<>();
    /** The thread that painted with these pictures first, the one every later paint must run on. */
    private Thread painter;
    private long boardPaints;

    /**
     * Something a look keeps in each painter's pictures, made the first time a paint asks for it. A look holds its part
     * as a constant and asks {@code KeptPictures.current().part(KEPT)}, so what it keeps is the painter's, not its own.
     */
    public static final class Part<T> {

        private final Function<KeptPictures, T> made;

        private Part(Function<KeptPictures, T> made) {
            this.made = made;
        }

        /** A part {@code made} builds, given the pictures it is kept in. */
        public static <T> Part<T> of(Function<KeptPictures, T> made) {
            return new Part<>(made);
        }
    }

    /**
     * Whether {@code board} only moves and scales alike both ways: a kept picture is placed on it device pixel for
     * device pixel, any other is painted live.
     */
    public static boolean plain(AffineTransform board) {
        return board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                && Math.abs(board.getScaleX() - board.getScaleY()) < PLAIN_SLACK;
    }

    /** The pictures of the paint running on this thread. */
    public static KeptPictures current() {
        return PAINTING.orElseThrow(() -> new IllegalStateException(
                "Kept pictures are painted only inside a paint their owner opened (KeptPictures.paint)"));
    }

    /**
     * Runs {@code painting} with these pictures: what it places is kept here, and what is not kept yet is painted
     * whatever it takes. For a still render, a panel or a sheet.
     */
    public void paint(Runnable painting) {
        this.assertPainter();
        ScopedValue.where(PAINTING, this).run(painting);
    }

    /** As {@link #paint}, for a painting that makes something. */
    public <T> T painted(Supplier<T> painting) {
        this.assertPainter();
        return ScopedValue.where(PAINTING, this).call(painting::get);
    }

    /**
     * Runs {@code painting}, one paint of the board in a loop that paints it frame after frame: the pictures it shows for
     * the first time share one allowance, and what time it leaves goes to pictures wanted soon.
     */
    public void paintBoard(Runnable painting) {
        this.assertPainter();
        long start = System.nanoTime();
        this.boardPaints++;
        this.allowance.open(FIRST_SIGHT_NANOS);
        try {
            ScopedValue.where(PAINTING, this).run(painting);
        } finally {
            this.allowance.close();
        }
        long now = System.nanoTime();
        if (now - start < WARM_BELOW_NANOS) {
            long until = now + WARM_NANOS;
            this.warmers.forEach(warmer -> warmer.accept(until));
        }
    }

    /** The part {@code part} names, made the first time it is asked for. */
    @SuppressWarnings("unchecked")
    public <T> T part(Part<T> part) {
        Object kept = this.parts.get(part);
        if (kept == null) {
            kept = part.made.apply(this);
            this.parts.put(part, kept);
        }
        // A part is kept only under its own key, which made it.
        return (T) kept;
    }

    /** What every picture first seen in a paint of the board draws from. */
    public FirstSightAllowance allowance() {
        return this.allowance;
    }

    /**
     * Hands {@code warm} the time each paint of the board leaves, as the {@link System#nanoTime} it may paint wanted
     * pictures until.
     */
    public void warmWith(LongConsumer warm) {
        this.warmers.add(warm);
    }

    /** How many paints of the board these pictures have been through: what takes turns between paints counts by it. */
    public long boardPaints() {
        return this.boardPaints;
    }

    private void assertPainter() {
        if (this.painter == null) {
            this.painter = Thread.currentThread();
        }
        Threads.assertOn(this.painter, "Painting with kept pictures");
    }
}
