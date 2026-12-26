package td;

import td.sound.scene.SoundScene;
import td.ui.board.BoardRenderer;
import td.ui.enemy.TurnLengths;
import td.ui.render.RenderFrame;
import td.util.TickRate;
import td.util.TickSpeed;

import java.util.List;
import java.util.Optional;

/**
 * An engine that runs and is pulsed as the game loop does it, at one speed and on a clock that is made up: it goes on by a
 * pulse whenever the next scene is asked for.
 */
final class PulsedGame {

    static final int PULSES_PER_SECOND = 60;
    /** The one level loaded. */
    private static final int GAME = 1;

    private final GameEngine engine;
    private final RenderPulse<RenderFrame> pulse;
    private final Standstill standstill;
    private final TickSpeed speed;
    private final Runnable beforeTick;
    private int time = HarnessLoadout.LANDED_AT;
    /** Which pulse it is at, the first being 0. */
    private int at = -1;
    /** The ticks that are due and not run yet. */
    private double due;
    /** The board at the pulse it is at. */
    private Optional<RenderFrame> seen = Optional.empty();

    /**
     * @param engine     has its level loaded and has run no tick after {@link HarnessLoadout#LANDED_AT}: the ticks run
     *                   here are numbered from the one after it
     * @param beforeTick is run before each tick
     */
    PulsedGame(GameEngine engine, TickSpeed speed, Runnable beforeTick) {
        this.engine = engine;
        this.pulse = pulseOf(engine);
        this.standstill = new Standstill(engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
        this.speed = speed;
        this.beforeTick = beforeTick;
    }

    /** The game's own render pulse over {@code engine}. */
    static RenderPulse<RenderFrame> pulseOf(GameEngine engine) {
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, Optional::empty, List::of,
                engine::getCurrentWaveIndex);
        return new RenderPulse<>(engine, renderer::buildFrame, RenderFrame::askedMood, TurnLengths::seconds);
    }

    /** {@code scene}, described after tick {@code time}, unless its pulse failed to make one. */
    static SoundScene made(SoundScene scene, int time) {
        if (scene.silent()) {
            throw new IllegalStateException("The scene could not be made after tick " + time + ": the log says why");
        }
        return scene;
    }

    /** Runs the ticks that are due by the next pulse, and describes the moment. */
    SoundScene nextScene() {
        this.at++;
        if (this.at > 0) {
            this.runTicks();
        }
        this.standstill.advance(this.seconds());
        RenderPulse.Described<RenderFrame> moment = this.pulse.run(GAME, this.time, Math.min(this.due, 1), this.seconds(), this.speed.multiplier());
        this.seen = Optional.of(moment.frame());
        return made(moment.scene(), this.time);
    }

    /** As the game loop: none falls due while a boss holds the game still. */
    private void runTicks() {
        if (this.standstill.isOn()) {
            return;
        }
        this.due += this.speed.multiplier() * TickRate.TICKS_PER_SECOND / PULSES_PER_SECOND;
        while (this.due >= 1 && !this.standstill.isOn()) {
            this.due--;
            this.beforeTick.run();
            this.engine.doTick(++this.time);
        }
    }

    /** Called while a tick runs: the next one falls due at once, with no pulse between the two. */
    void hurry() {
        this.due++;
    }

    /** The board as the last scene's moment shows it. */
    Optional<RenderFrame> seen() {
        return this.seen;
    }

    /** The last tick that ran, or runs. */
    int time() {
        return this.time;
    }

    /** When the pulse is that it is at. */
    double seconds() {
        return this.at / (double) PULSES_PER_SECOND;
    }
}
