package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.enemy.EnemyInspection;
import td.enemy.PhaseTurn;
import td.level.LevelOutcome;

import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.ToDoubleFunction;

/**
 * Runs the game loop's two pulses: a tick runs the engine, a render pulse builds a frame of type {@code F} and
 * publishes it for the EDT to paint. Both tell the EDT what they changed in the round. The published frame is the
 * one snapshot the EDT reads, through {@link #frame()}.
 */
final class LoopDriver<F> {

    private static final Logger LOG = LoggerFactory.getLogger(LoopDriver.class);

    private final GameEngine engine;
    private final GameLoop loop;
    private final Standstill standstill;
    private final Runnable devChanges;
    private final FrameSource<F> frames;
    private final IntFunction<String> tickDump;
    private final Executor eventDispatch;
    private final Reactions reactions;
    private final Runnable applyRequests;
    private final Runnable showFrame;
    /** Whether a published frame still waits for the EDT to show it. */
    private final AtomicBoolean frameWaiting = new AtomicBoolean();

    // Reset on the EDT only while the loop is stopped, so there is one writer at a time.
    private volatile int gameTime;
    // The one snapshot the EDT reads. Null until the first frame of a level: an Optional would cost a wrapper a frame.
    private volatile F latestFrame;
    /** The level ended, which the EDT is told only once the game no longer stands still. */
    private volatile Optional<LevelOutcome> untold = Optional.empty();

    /**
     * @param devChanges runs the dev panel's queued changes, once a frame
     * @param tickDump   the board after the tick of that time, as text for the debug log
     * @param eventDispatch runs a task on the EDT, later
     * @param standstillSeconds how long the game stands still for a boss's turn
     */
    LoopDriver(GameEngine engine, Runnable devChanges, FrameSource<F> frames, IntFunction<String> tickDump,
            Executor eventDispatch, Reactions reactions, ToDoubleFunction<PhaseTurn.Occasion> standstillSeconds) {
        this.engine = engine;
        this.devChanges = devChanges;
        this.frames = frames;
        this.tickDump = tickDump;
        this.eventDispatch = eventDispatch;
        this.reactions = reactions;
        this.applyRequests = engine::applyRequests;
        this.showFrame = this::showFrame;
        this.standstill = new Standstill(engine.getGameWorld().phaseTurn(), standstillSeconds);
        this.loop = new GameLoop(this::tick, this::render);
    }

    /** What builds a frame from the tick time, the interpolation alpha, the wall clock and the selected enemy. */
    @FunctionalInterface
    interface FrameSource<F> {
        F build(int time, double alpha, double animationSeconds, Optional<EnemyInspection> inspection);
    }

    /**
     * What the EDT does about a change a pulse made: a new wave, any other change to the round, the level's end
     * (once, after the transition), and a frame published.
     */
    record Reactions(Runnable waveChanged, Runnable roundChanged, Consumer<LevelOutcome> levelEnded,
            Runnable framePublished) {
    }

    GameLoop loop() {
        return this.loop;
    }

    /** The time of the last tick run; any thread. */
    int time() {
        return this.gameTime;
    }

    /** The last published frame; empty before a level's first. Any thread. */
    Optional<F> frame() {
        return Optional.ofNullable(this.latestFrame);
    }

    /** Forgets the time and the frame of the level before. EDT, while the loop is stopped. */
    void reset() {
        this.latestFrame = null;
        this.gameTime = 0;
        this.untold = Optional.empty();
    }

    private void tick() {
        if (this.engine.outcome().isOver()) {
            return;
        }
        int time = ++this.gameTime;
        RoundState before = this.engine.round();
        this.engine.doTick(time);
        this.loop.setHeld(this.standstill.isOn());
        this.reportRoundChange(before);
        // Alpha 0: a tick-boundary dump wants the tick's result, not an interpolation.
        if (LOG.isDebugEnabled()) {
            LOG.debug("Board state after tick {}:\n{}", time, this.tickDump.apply(time));
        }
    }

    /**
     * The render pulse, on the {@code game-loop} thread: builds an immutable frame, publishes it and asks the EDT to
     * paint it, so the EDT never reads live simulation state. Stamps the towers sold since on the wall clock first,
     * so a tower sold while paused sinks at once.
     * <p>
     * Keeps running after the game ends, so the final board can still be inspected.
     */
    private void render() {
        double animationSeconds = this.loop.animationSeconds();
        this.standstill.advance(animationSeconds);
        this.loop.setHeld(this.standstill.isOn());
        this.devChanges.run();
        RoundState before = this.engine.round();
        this.applyRequests.run();
        this.reportRoundChange(before);
        this.reportEnd();
        int time = this.gameTime;
        this.engine.getGameWorld().towers().noteDepartures(animationSeconds);
        this.latestFrame = this.frames.build(time, this.loop.tickInterpolationAlpha(), animationSeconds,
                this.engine.inspectSelectedEnemy());
        // At most one waits: an EDT slower than the pulse would fall ever further behind, and its input with it.
        if (this.frameWaiting.compareAndSet(false, true)) {
            this.eventDispatch.execute(this.showFrame);
        }
    }

    /** On the EDT. Cleared first, so a frame published while this one shows is shown after it. */
    private void showFrame() {
        this.frameWaiting.set(false);
        this.reactions.framePublished().run();
    }

    /** Has the EDT show what the change since {@code before} did to the round. */
    private void reportRoundChange(RoundState before) {
        RoundState after = this.engine.round();
        if (after.wave() != before.wave()) {
            this.eventDispatch.execute(this.reactions.waveChanged());
        } else if (!after.equals(before)) {
            this.eventDispatch.execute(this.reactions.roundChanged());
        }
        LevelOutcome outcome = after.outcome();
        if (outcome.isOver() && !before.outcome().isOver()) {
            this.untold = Optional.of(outcome);
        }
    }

    /** Has the EDT show how the level ended, once a boss whose fall ended it has fallen. */
    private void reportEnd() {
        if (this.untold.isPresent() && !this.standstill.isOn()) {
            this.untold.filter(this.engine.outcome()::equals).ifPresent(outcome -> this.eventDispatch.execute(() -> this.reactions.levelEnded().accept(outcome)));
            this.untold = Optional.empty();
        }
    }
}
