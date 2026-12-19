package td;

import td.util.ThreadConfined;
import td.util.TickSpeed;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The game's pace: what the speed controls, pause and a single step do to it, and the speed pause resumes at.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TransportControl {

    /** Sets the loop's speed and shows it. */
    private final Consumer<TickSpeed> pace;
    private final Runnable step;
    private final BooleanSupplier waveReady;
    private final Runnable sendWave;
    private final BooleanSupplier skipStandstill;
    private final BooleanSupplier skipToResults;

    private TickSpeed speed = TickSpeed.NORMAL;
    /** What pause resumes at: the last speed the game ran at, normal when a level starts. */
    private TickSpeed lastPlaySpeed = TickSpeed.NORMAL;

    /**
     * @param pace sets the loop's speed and shows it
     * @param step has the loop run exactly one tick
     * @param waveReady whether a wave waits to be sent
     * @param sendWave asks for the waiting wave
     * @param skipStandstill ends the standstill a boss's fight makes of the game, if there is one, and says whether
     * @param skipToResults ends all that the results of a level that is over wait for, if they are still to come, and
     *                      says whether
     */
    TransportControl(Consumer<TickSpeed> pace, Runnable step, BooleanSupplier waveReady, Runnable sendWave,
            BooleanSupplier skipStandstill, BooleanSupplier skipToResults) {
        this.pace = pace;
        this.step = step;
        this.waveReady = waveReady;
        this.sendWave = sendWave;
        this.skipStandstill = skipStandstill;
        this.skipToResults = skipToResults;
    }

    TickSpeed speed() {
        return this.speed;
    }

    /** The speed play resumes at. */
    TickSpeed playSpeed() {
        return this.lastPlaySpeed;
    }

    void setSpeed(TickSpeed speed) {
        if (!speed.isPaused()) {
            this.lastPlaySpeed = speed;
        }
        this.run(speed);
    }

    /** Runs the ending of a won level at normal speed, as long at every speed; play still resumes at its own. */
    void runEnding() {
        this.run(TickSpeed.NORMAL);
    }

    /** The single place tick speed changes. */
    private void run(TickSpeed speed) {
        this.speed = speed;
        this.pace.accept(speed);
    }

    /** Runs at {@code speed} and sends the next wave if one is ready, whether or not the game was paused. */
    void playAt(TickSpeed speed) {
        this.setSpeed(speed);
        if (this.waveReady.getAsBoolean()) {
            this.sendWave.run();
        }
    }

    /**
     * Pauses, unless the game is already paused or a wave waits: then it plays on at the last speed and sends the
     * wave, since between waves there is nothing to pause. A game a boss holds still is let go instead,
     * and so, though it paused itself, is a lost one whose results still wait for that.
     */
    void pausePressed() {
        if (this.skipToResults.getAsBoolean()) {
            return;
        }
        if (!this.speed.isPaused() && this.skipStandstill.getAsBoolean()) {
            return;
        }
        if (this.speed.isPaused() || this.waveReady.getAsBoolean()) {
            this.playAt(this.lastPlaySpeed);
        } else {
            this.setSpeed(TickSpeed.PAUSED);
        }
    }

    /** Plays on at {@code speed}, or at the last speed played if that is paused. */
    void resumeAt(TickSpeed speed) {
        this.setSpeed(speed.isPaused() ? this.lastPlaySpeed : speed);
    }

    /** Pauses if needed, then has the loop run exactly one tick; a game a boss holds still is let go instead. */
    void stepOneTick() {
        if (!this.speed.isPaused()) {
            this.setSpeed(TickSpeed.PAUSED);
        }
        if (!this.skipStandstill.getAsBoolean()) {
            this.step.run();
        }
    }

    /** One speed step faster or slower than the speed now. */
    void nudge(int delta) {
        this.setSpeed(this.speed.nudged(delta));
    }
}
