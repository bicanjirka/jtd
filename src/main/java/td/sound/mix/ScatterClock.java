package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.util.SeedScrambler;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.List;

/**
 * Tells when what is scattered falls while its cue is listed. As a cue that is scattered or held leaves the scene, what
 * plays of it goes with it.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class ScatterClock {

    /** A cue falls once in each of these stretches of time at most. */
    private static final int SLOT_FRAMES = Sample.framesIn(40);
    /** One in so many slots stays empty. */
    private static final int SLOTS_AN_EMPTY_ONE = 3;

    private final SceneFollower follower;
    private final CueAdmission admission;
    private final SampleSource samples;
    private final SoundLog log;
    private final Passing[] passing;

    ScatterClock(CueRules rules, SceneFollower follower, CueAdmission admission, SampleSource samples, SoundLog log) {
        this.follower = follower;
        this.admission = admission;
        this.samples = samples;
        this.log = log;
        this.passing = Arrays.stream(Cue.values()).filter(cue -> cue.kind() == CueKind.SCATTERED || cue.kind() == CueKind.HELD)
                .map(cue -> new Passing(cue, rules.ruleOf(cue).bus())).toArray(Passing[]::new);
    }

    /** A cue that goes as it leaves the scene, and how the block before had it. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Passing {

        private final Cue cue;
        private final SoundBus bus;
        private boolean listed;
        /** As it was listed last. */
        private Sounding sounding;

        Passing(Cue cue, SoundBus bus) {
            this.cue = cue;
            this.bus = bus;
            this.sounding = Sounding.stands(cue, SoundSource.game());
        }
    }

    /** Adds to {@code starts} what falls into the block at {@code frame}, and lets go of what the scene lists no more. */
    void follow(List<Sounding> starts, SoundScene scene, SoundBank bank, long frame) {
        for (Passing each : this.passing) {
            boolean before = each.listed;
            each.listed = this.follower.isListed(each.cue);
            if (each.listed) {
                each.sounding = this.follower.firstOf(each.cue);
                if (bank.takes(each.cue.id()).isEmpty()) {
                    this.samples.want(each.cue.id());
                }
                if (each.cue.kind() == CueKind.SCATTERED && falls(each.cue, scene.game(), frame)) {
                    starts.add(each.sounding);
                }
            } else if (before) {
                this.end(each, BusLevels.Course.of(scene.situation()).fadeOut(each.bus), frame);
            }
        }
    }

    /** By a hash of the cue, the game and the frames since the first block, and no chance: a render gives the same times twice. */
    private static boolean falls(Cue cue, int game, long frame) {
        long ofGame = SeedScrambler.scrambled(SeedScrambler.scrambled(cue.id().hashCode()) ^ game);
        long ofSlot = SeedScrambler.scrambled(ofGame ^ frame / SLOT_FRAMES);
        long into = frame % SLOT_FRAMES - Long.remainderUnsigned(SeedScrambler.scrambled(ofSlot), SLOT_FRAMES);
        return Long.remainderUnsigned(ofSlot, SLOTS_AN_EMPTY_ONE) != 0 && into <= 0 && into > -SoundDesk.BLOCK_FRAMES;
    }

    private void end(Passing gone, int fadeOut, long frame) {
        if (this.admission.letGo(gone.cue, fadeOut)) {
            this.log.tell(frame, gone.cue.id(), gone.sounding.source(), SoundLog.Outcome.ENDED);
        }
    }
}
