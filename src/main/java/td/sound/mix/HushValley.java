package td.sound.mix;

import td.sound.scene.Approach;
import td.sound.scene.Situation;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Optional;

/**
 * How much is left of the mix around a hush. All of it sinks as the hush comes nearer. After it what the player is to notice
 * is there at once, and the rest rises slowly, with no edge on either side. A hush nobody saw coming has no way down.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class HushValley {

    private static final int DOWN_FRAMES = Sample.framesIn(0.8);
    private static final int UP_FRAMES = Sample.framesIn(1.6);
    /** How long after its time a hush that has not come is still waited for. */
    private static final int LATE_FRAMES = Sample.framesIn(0.3);

    private final CueAdmission admission;
    /** Where on the slope it is: 1 above it, 0 at the bottom. */
    private float height = 1;
    /** What is left of what the player is to notice. */
    private float ofNotices = 1;
    private int hushed;
    private Optional<Approach> approach = Optional.empty();
    private double speed;
    /** The frame at which what approaches is there. */
    private long due;

    HushValley(CueAdmission admission) {
        this.admission = admission;
    }

    /** Goes on by the block that begins at {@code frame}. */
    void follow(Situation situation, long frame) {
        this.look(situation, frame);
        this.hushed = this.admission.isHushed() ? this.hushed + SoundDesk.BLOCK_FRAMES : 0;
        if (this.hushed > 0) {
            this.height = 0;
            // Not before the master has closed, or it would be heard once more.
            this.ofNotices = this.hushed > BusLevels.HUSH_FRAMES ? 1 : this.ofNotices;
        } else if (this.isComing(situation, frame)) {
            this.sink(Math.max(this.due - frame, SoundDesk.BLOCK_FRAMES));
            this.ofNotices = this.slope();
        } else {
            this.height = this.risen();
            this.ofNotices = 1;
        }
    }

    /** The share of {@code bus} that is left. */
    float gainOf(SoundBus bus) {
        return switch (bus) {
            case MUSIC, AMBIENCE, EFFECTS -> this.slope();
            case SIGNALS, OWN -> this.ofNotices;
        };
    }

    /** Level at the top and at the bottom. */
    private float slope() {
        return (float) ((1 - StrictMath.cos(Math.PI * this.height)) / 2);
    }

    /** Between two ticks the game says the same, and time goes on. */
    private void look(Situation situation, long frame) {
        if (situation.approach().equals(this.approach) && situation.speed() == this.speed) {
            return;
        }
        this.approach = situation.approach();
        this.speed = situation.speed();
        if (this.approach.isPresent() && !situation.isPaused()) {
            double seconds = this.approach.get().ticks() / (TickRate.TICKS_PER_SECOND * this.speed);
            this.due = frame + Sample.framesIn(seconds);
        }
    }

    private boolean isComing(Situation situation, long frame) {
        return this.approach.isPresent() && !situation.isPaused() && !situation.standstill() && frame < this.due + LATE_FRAMES
                && this.admission.canHushAt(this.approach.get().cue(), this.due);
    }

    /** One seen late takes the whole way in what time is left. */
    private void sink(long left) {
        float slope = (float) left / DOWN_FRAMES;
        this.height = this.height > slope ? this.height - this.height * SoundDesk.BLOCK_FRAMES / left : Math.min(slope, this.risen());
    }

    private float risen() {
        return Math.min(1, this.height + (float) SoundDesk.BLOCK_FRAMES / UP_FRAMES);
    }
}
