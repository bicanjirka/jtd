package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns scenes into sound, a block at a time. Every decision on what is heard is taken here and by its parts, on the
 * count of the frames made so far and on no clock, so whoever feeds it the same scenes gets the same sound.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
public final class SoundDesk {

    /** How many frames a block has: whatever is asked for or changes is heard from the next one on. */
    public static final int BLOCK_FRAMES = Sample.FRAMES_PER_SECOND / 100;
    /** What a block is in bytes: 16-bit stereo, little-endian. */
    public static final int BLOCK_BYTES = BLOCK_FRAMES * 2 * Short.BYTES;

    /** What the whole mix is lowered by, to leave a crowd some room. */
    private static final float MASTER = CueRule.gain(-6);
    private static final int LEVEL_FRAMES = Sample.framesIn(0.1);
    private static final int OTHER_GAME_FRAMES = Sample.framesIn(0.1);
    private static final SoundBus[] BUSES = SoundBus.values();

    private final SampleSource samples;
    private final SoundLog log;
    private final CueRules rules = CueRules.inGame();
    private final TakePicker takes = new TakePicker(this.rules);
    private final SceneFollower follower = new SceneFollower(this.rules);
    private final SoundMixer mixer = new SoundMixer(BLOCK_FRAMES);
    private final LoopPlayer loops;
    /** What is to start with the next block. */
    private final List<Sounding> starts = new ArrayList<>();
    private long frame;

    public SoundDesk(SampleSource samples, SoundLog log) {
        this.samples = samples;
        this.log = log;
        this.loops = new LoopPlayer(this.rules, this.follower, this.takes, this.mixer, samples, log);
    }

    /** Takes in a request, for the next block. */
    public void take(SoundRequest request) {
        switch (request) {
            case SoundRequest.Refused _ -> this.starts.add(Sounding.stands(Cue.UI_REFUSE, SoundSource.game()));
            case SoundRequest.Play(Cue cue) -> {
                this.samples.want(cue.id());
                this.starts.add(Sounding.stands(cue, SoundSource.game()));
            }
            case SoundRequest.Reload _ -> this.samples.reload();
        }
    }

    /**
     * Makes the next block, of {@link #BLOCK_BYTES}. In this order, each step a statement of its own: what was asked for
     * since the last block is in the starts already; the scene adds to them; as another game begins, what still plays once
     * is let go; they start; the loops follow; the gains are set; the voices are summed.
     *
     * @param scene the newest scene, the same object while there is no newer one
     */
    public void next(SoundScene scene, SoundLevels levels, byte[] block) {
        this.wantAtFirst();
        SoundBank bank = this.samples.bank();
        this.follower.follow(scene, BLOCK_FRAMES, this.starts);
        this.leaveOtherGame();
        this.start(bank);
        this.loops.follow(bank, this.frame);
        this.setGains(levels);
        this.mixer.mix(block);
        this.endBlock();
    }

    /** How many samples were too loud so far, and bent. */
    public long bentSamples() {
        return this.mixer.bent();
    }

    /** As the first block begins: all that sounds once, and the loops but the ambience's. */
    private void wantAtFirst() {
        if (this.frame > 0) {
            return;
        }
        for (Cue cue : Cue.values()) {
            if (cue.kind() == CueKind.ONCE) {
                this.samples.want(cue.id());
            }
        }
        this.loops.wantAllButAmbience();
    }

    private void leaveOtherGame() {
        if (this.follower.isAnotherGame()) {
            this.mixer.letGoOfOnce(OTHER_GAME_FRAMES);
        }
    }

    private void start(SoundBank bank) {
        for (int i = 0; i < this.starts.size(); i++) {
            Sounding sounding = this.starts.get(i);
            SoundLog.Outcome outcome = this.startOnce(sounding, bank.takes(sounding.cue().id()));
            this.log.tell(this.frame, sounding.cue().id(), sounding.source(), outcome);
        }
        this.starts.clear();
    }

    /** A sound whose sample is not there is not made up for later: it would come at the wrong moment. */
    private SoundLog.Outcome startOnce(Sounding sounding, List<Sample> loaded) {
        if (loaded.isEmpty()) {
            return SoundLog.Outcome.NOT_LOADED;
        }
        CueRule rule = this.rules.ruleOf(sounding.cue());
        int take = this.takes.takeOf(sounding, loaded.size());
        if (!this.mixer.playOnce(loaded.get(take), rule.bus(), rule.gainOf(sounding), sounding.across().orElse(Voice.MIDDLE),
                rule.rateOf(sounding))) {
            return SoundLog.Outcome.NO_VOICE;
        }
        this.takes.played(sounding.cue(), take);
        return SoundLog.Outcome.PLAYED;
    }

    /** At once as the first block begins, else gently. */
    private void setGains(SoundLevels levels) {
        int frames = this.frame == 0 ? 0 : LEVEL_FRAMES;
        for (SoundBus bus : BUSES) {
            this.mixer.setBus(bus, levels.gainOf(bus), frames);
        }
        this.mixer.setMaster(levels.silent() ? 0 : MASTER, frames);
    }

    private void endBlock() {
        this.log.publish();
        this.frame += BLOCK_FRAMES;
    }
}
