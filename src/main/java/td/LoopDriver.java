package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.level.LevelOutcome;
import td.sound.scene.SoundScene;
import td.wave.Wave;
import td.wave.WaveProgress;

import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Runs the game loop's two pulses: a tick runs the engine, a render pulse describes the moment as a frame of type
 * {@code F}, published for the EDT to paint, and as a sound scene. Both tell the EDT what they changed in the round. The
 * published frame is the one snapshot the EDT reads, through {@link #frame()}.
 * <p>
 * The end of a level is told in two steps (ADR 0052): that it is decided, at once, and no tick runs until the EDT has
 * taken that; and that its results are due, once no boss holds the game still and, in a won level, the last death has
 * read and the light is at rest.
 */
final class LoopDriver<F> {

    private static final Logger LOG = LoggerFactory.getLogger(LoopDriver.class);

    private final GameEngine engine;
    private final GameLoop loop;
    private final Standstill standstill;
    private final Runnable devChanges;
    private final RenderPulse<F> pulse;
    private final IntFunction<String> tickDump;
    private final Executor eventDispatch;
    private final Reactions reactions;
    private final ShowLengths<F> lengths;
    private final Runnable applyRequests;
    private final Runnable showFrame;
    /** Whether a published frame still waits for the EDT to show it. */
    private final AtomicBoolean frameWaiting = new AtomicBoolean();

    // Reset on the EDT only while the loop is stopped, so there is one writer at a time.
    private volatile int gameTime;
    // The one snapshot the EDT reads. Null until the first frame of a level: an Optional would cost a wrapper a frame.
    private volatile F latestFrame;
    private volatile SoundScene latestScene = SoundScene.silent(0);
    /** The EDT has yet to take the level's end: set by the loop, cleared by the EDT. */
    private volatile boolean endUntaken;
    /** The EDT has yet to be told the results are due. */
    private volatile boolean resultsOwed;
    /** The player wants the results now: set by the EDT, read by the next render pulse. */
    private volatile boolean resultsAsked;
    /** The tick by which the last death has read. */
    private volatile int readAt;
    /** The player wants what the game is slowed for at their own speed: set by the EDT, cleared once a fast game shows no such thing. */
    private volatile boolean playsOn;
    /** Counts the games the EDT put in play, so that what an earlier one ended with reaches no later one. */
    private volatile int game;

    /**
     * @param devChanges runs the dev panel's queued changes, once a frame
     * @param tickDump   the board after the tick of that time, as text for the debug log
     * @param eventDispatch runs a task on the EDT, later
     * @param lengths how long a boss's turn and the last death take to show, and what a fast game slows for
     */
    LoopDriver(GameEngine engine, Runnable devChanges, RenderPulse<F> pulse, IntFunction<String> tickDump,
            Executor eventDispatch, Reactions reactions, ShowLengths<F> lengths) {
        this.engine = engine;
        this.devChanges = devChanges;
        this.pulse = pulse;
        this.tickDump = tickDump;
        this.eventDispatch = eventDispatch;
        this.reactions = reactions;
        this.lengths = lengths;
        this.applyRequests = engine::applyRequests;
        this.showFrame = this::showFrame;
        this.standstill = new Standstill(engine.getGameWorld().phaseTurn(), lengths.standstillSeconds());
        this.loop = new GameLoop(this::tick, this::render);
    }

    /**
     * What the EDT does about a change a pulse made: a new wave, any other change to the round, the level's end, and a
     * frame published.
     */
    record Reactions(Runnable waveChanged, Runnable roundChanged, EndReactions ended, Runnable framePublished) {
    }

    /**
     * What the EDT does about the level's end, each once.
     *
     * @param decided    the level was won or lost; no tick runs until this has returned
     * @param resultsDue the results may be shown
     */
    record EndReactions(Consumer<LevelOutcome> decided, Runnable resultsDue) {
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

    /** What can be heard as of the last pulse; silent before a level's first. Any thread. */
    SoundScene scene() {
        return this.latestScene;
    }

    /** Forgets the time, the frame, the sounds and the end of the level before. EDT, while the loop is stopped. */
    void reset() {
        this.latestFrame = null;
        this.gameTime = 0;
        this.forgetEnd();
        this.latestScene = SoundScene.silent(this.game);
    }

    /**
     * Another game is in play: the end of the one before holds it no more, and what of that end is still on its way to
     * the EDT does nothing. EDT, while the loop is stopped.
     */
    void forgetEnd() {
        this.game++;
        this.endUntaken = false;
        this.resultsOwed = false;
        this.playsOn = false;
    }

    /**
     * Has the results come with the next render pulse, ending a boss's standstill and the wait together. EDT.
     *
     * @return whether the results were still to come; if not, nothing is skipped
     */
    boolean skipToResults() {
        if (!this.resultsOwed) {
            return false;
        }
        this.resultsAsked = true;
        this.engine.getGameWorld().phaseTurn().skip();
        return true;
    }

    /** Has what the game is slowed for now, if anything, go on at the player's own speed. EDT. */
    void playOn() {
        this.playsOn = true;
    }

    private void tick() {
        int time = ++this.gameTime;
        RoundState before = this.engine.round();
        this.engine.doTick(time);
        this.reportRoundChange(before);
        this.holdOrRelease();
        this.slowOrRelease();
        // Alpha 0: a tick-boundary dump wants the tick's result, not an interpolation.
        if (LOG.isDebugEnabled()) {
            LOG.debug("Board state after tick {}:\n{}", time, this.tickDump.apply(time));
        }
    }

    /**
     * The render pulse, on the {@code game-loop} thread: publishes an immutable frame and scene of the moment and asks
     * the EDT to paint the frame, so nothing off this thread reads live simulation state.
     */
    private void render() {
        double animationSeconds = this.loop.animationSeconds();
        this.standstill.advance(animationSeconds);
        this.devChanges.run();
        RoundState before = this.engine.round();
        this.applyRequests.run();
        this.reportRoundChange(before);
        // After the requests, since one of them may have decided the level.
        this.holdOrRelease();
        RenderPulse.Described<F> moment = this.pulse.run(this.game, this.gameTime, this.loop.tickInterpolationAlpha(),
                animationSeconds, this.loop.speedMultiplier());
        this.latestFrame = moment.frame();
        this.latestScene = moment.scene();
        this.slowOrRelease();
        this.reportResults();
        // At most one waits: an EDT slower than the pulse would fall ever further behind, and its input with it.
        if (this.frameWaiting.compareAndSet(false, true)) {
            this.eventDispatch.execute(this.showFrame);
        }
    }

    /** No tick runs while a boss holds the game still, nor before the EDT has taken the level's end. */
    private void holdOrRelease() {
        this.loop.setHeld(this.standstill.isOn() || this.endUntaken);
    }

    /**
     * A fast game runs at normal speed while something plays on the ticks that would pass unseen (ADR 0064), unless the
     * player has it play on. Asked after a tick too: several run between two frames.
     */
    private void slowOrRelease() {
        if (!this.loop.isFast()) {
            return;
        }
        boolean shows = !this.engine.outcome().isOver()
                && (this.lengths.slow().ofBosses().test(this.gameTime) || this.pulse.isFallHeard(this.gameTime) || this.isPlaceTurning());
        if (!shows) {
            this.playsOn = false;
        }
        this.loop.setSlowed(shows && !this.playsOn);
    }

    /** The next round, once sent, runs what is left of the turn out. */
    private boolean isPlaceTurning() {
        return this.latestFrame != null && this.engine.isWaveReady() && this.lengths.slow().ofPlace().test(this.latestFrame);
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
            this.logSent(after);
            this.eventDispatch.execute(this.reactions.waveChanged());
        } else if (!after.equals(before)) {
            this.eventDispatch.execute(this.reactions.roundChanged());
        }
        LevelOutcome outcome = after.outcome();
        if (outcome.isOver() && !before.outcome().isOver()) {
            this.reportDecided(outcome);
        }
    }

    /** Tells the log of a round that went out; the engine does not, since one also runs where no game is played. */
    private void logSent(RoundState now) {
        if (now.phase() == RoundState.Phase.RUNNING) {
            WaveProgress sent = this.engine.waveProgress();
            LOG.info("Round {}/{} started, {} lanes, {} enemies", now.wave(), this.engine.getWaveCount(), sent.current().size(),
                    sent.current().stream().mapToInt(Wave::enemyCount).sum());
        }
    }

    /** Has the EDT take the end, and notes when the last death has read: with the standstill it makes, if it makes one. */
    private void reportDecided(LevelOutcome outcome) {
        boolean waits = outcome == LevelOutcome.WON && !this.standstill.isOn();
        this.readAt = this.gameTime + (waits ? this.lengths.endingTicks().applyAsInt(this.gameTime) : 0);
        this.resultsAsked = false;
        this.endUntaken = true;
        this.resultsOwed = true;
        this.tellOfThisGame(() -> {
            try {
                this.reactions.ended().decided().accept(outcome);
            } finally {
                this.endUntaken = false;
            }
        });
    }

    /** Has the EDT show the results, once they are due. The frame just built is the one that counts. */
    private void reportResults() {
        if (this.resultsOwed && !this.standstill.isOn() && this.isEndRead()) {
            this.resultsOwed = false;
            this.tellOfThisGame(this.reactions.ended().resultsDue());
        }
    }

    private boolean isEndRead() {
        return this.resultsAsked || this.engine.outcome() == LevelOutcome.LOST
                || this.gameTime >= this.readAt && this.lengths.atRest().test(this.latestFrame);
    }

    /** Runs {@code reaction} on the EDT, unless another game is in play by then. */
    private void tellOfThisGame(Runnable reaction) {
        int told = this.game;
        this.eventDispatch.execute(() -> {
            if (this.game == told) {
                reaction.run();
            }
        });
    }
}
