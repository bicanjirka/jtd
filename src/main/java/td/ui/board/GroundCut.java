package td.ui.board;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.ui.paint.KeptPictures;
import td.ui.place.PlacePainter;
import td.util.Threads;

import java.awt.GraphicsConfiguration;
import java.util.Optional;
import java.util.concurrent.FutureTask;

/**
 * A ground cut on a thread of its own, which ends with it. That thread paints with kept pictures of its own and is reached
 * by nothing else: what it made is handed over finished, once, and is the taker's from then on.
 */
final class GroundCut {

    private static final Logger LOG = LoggerFactory.getLogger(GroundCut.class);

    private final GroundPainter.Layout layout;
    private final FutureTask<Made> work;

    /** The ground, and the place it was cut from: it is not to be worked out again for what stands and stirs on it. */
    record Made(GroundPainter.Painted ground, Optional<PlacePainter.CutPlace> place) {
    }

    private GroundCut(GroundPainter.Layout layout, FutureTask<Made> work) {
        this.layout = layout;
        this.work = work;
    }

    static GroundCut begin(GroundPainter.Layout layout, GraphicsConfiguration configuration) {
        FutureTask<Made> work = new FutureTask<>(() -> cut(layout, configuration));
        Thread.ofPlatform().daemon().name(Threads.GROUND_CUT).start(() -> run(work));
        return new GroundCut(layout, work);
    }

    private static void run(FutureTask<Made> work) {
        work.run();
        if (work.state() == FutureTask.State.FAILED) {
            LOG.warn("The ground could not be cut ahead, so the paint cuts it", work.exceptionNow());
        }
    }

    private static Made cut(GroundPainter.Layout layout, GraphicsConfiguration configuration) {
        return new KeptPictures().painted(() -> new Made(GroundPainter.painted(layout, configuration), layout.stage().map(stage ->
                PlacePainter.cutPlace(stage, new PlacePainter.Board(layout.scale(), layout.width(), layout.height(), false)))));
    }

    boolean isOf(GroundPainter.Layout other) {
        return this.layout.equals(other);
    }

    /** Whether its thread is done, with a ground or without. */
    boolean isOver() {
        return this.work.isDone();
    }

    /** What it made; empty while it is not over, and where the cut failed. */
    Optional<Made> made() {
        return this.work.state() == FutureTask.State.SUCCESS ? Optional.of(this.work.resultNow()) : Optional.empty();
    }
}
