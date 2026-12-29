package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.SoundPlace;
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

    private static final int OTHER_GAME_FRAMES = Sample.framesIn(0.1);
    /** More than one scene lists, so that the list of the starts never grows in a block. */
    private static final int STARTS_AT_MOST = 128;

    private final SampleSource samples;
    private final SoundLog log;
    private final CueRules rules = CueRules.inGame();
    private final TakePicker takes = new TakePicker(this.rules);
    private final SceneFollower follower = new SceneFollower(this.rules);
    private final SoundMixer mixer = new SoundMixer(BLOCK_FRAMES);
    private final CueAdmission admission;
    private final ScatterClock scatter;
    private final LoopPlayer loops;
    private final MusicPlayer music;
    private final BusLevels buses;
    private final HushValley valley;
    /** What is to start with the next block. */
    private final List<Sounding> starts = new ArrayList<>(STARTS_AT_MOST);
    /** The last level's. */
    private SoundPlace place = SoundPlace.MENU;
    private long frame;
    private boolean effectsWanted;

    public SoundDesk(SampleSource samples, SoundLog log) {
        this.samples = samples;
        this.log = log;
        this.admission = new CueAdmission(this.rules, this.follower, this.mixer, log);
        this.valley = new HushValley(this.admission);
        this.scatter = new ScatterClock(this.rules, this.follower, this.admission, samples, log);
        this.loops = new LoopPlayer(this.rules, this.follower, this.takes, this.mixer, samples, log);
        this.music = new MusicPlayer(MusicSets.inGame(), this.mixer, samples, log);
        this.buses = new BusLevels(this.mixer, this.music);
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
     * is let go, but for the music and for what the menu left; as another level begins, the long sounds of the last are forgotten; what is scattered falls; those that are to be heard are left; they start; the loops
     * follow; the music follows, which lets go of its own, and ends where no scene comes any more; with the first scene
     * that is not silent the effects are asked for, behind the music; the gains are set; the voices are summed.
     *
     * @param scene the newest scene, the same object while there is no newer one
     */
    public void next(SoundScene scene, SoundLevels levels, byte[] block) {
        SoundBank bank = this.samples.bank();
        boolean inMenu = this.follower.isInMenu();
        this.follower.follow(scene, BLOCK_FRAMES, this.starts);
        this.leaveOtherGame(inMenu);
        this.leaveOtherPlace(scene.situation().place());
        this.scatter.follow(this.starts, scene, bank, this.frame);
        this.admission.admit(this.starts, scene, bank, this.frame);
        this.start(bank);
        this.loops.follow(bank, BusLevels.Stand.of(scene.situation(), this.admission.isHushed()), this.frame);
        this.music.follow(this.follower.stands(), bank, this.frame);
        this.wantEffects(scene);
        this.valley.follow(scene.situation(), this.frame);
        this.buses.follow(scene.situation(), levels, this.admission.isCalling(), this.admission.isHushed(), this.valley);
        this.mixer.mix(block);
        this.endBlock();
    }

    /** How many samples were too loud so far, and bent. */
    public long bentSamples() {
        return this.mixer.bent();
    }

    /**
     * As the first scene comes that is not silent: all that sounds once, and the loops but the ambience's; what sounds once of
     * the ambience comes last, being long and rare. Before that the program is still starting, and only the music is worth
     * what loading takes from it. A level chosen meanwhile has its music loaded before what is left of them.
     */
    private void wantEffects(SoundScene scene) {
        if (this.effectsWanted || scene.silent()) {
            return;
        }
        this.effectsWanted = true;
        this.wantStarted(false);
        this.loops.wantAllButAmbience();
        this.wantStarted(true);
    }

    /** All that sounds once, of the {@code ambience} or of the rest. */
    private void wantStarted(boolean ambience) {
        for (Cue cue : Cue.values()) {
            if (cue.kind().isStarted() && ambience == (this.rules.ruleOf(cue).bus() == SoundBus.AMBIENCE)) {
                this.samples.wantAhead(cue.id());
            }
        }
    }

    /** What the menu's place rang out with goes on as the level opens. */
    private void leaveOtherGame(boolean fromMenu) {
        if (this.follower.isAnotherGame() && !fromMenu) {
            this.mixer.letGoOfOnce(OTHER_GAME_FRAMES);
        }
    }

    /** A level's music and ambience are long, so only one level's are kept; the menu leaves them for a return, and its own are always kept. */
    private void leaveOtherPlace(SoundPlace next) {
        if (next == SoundPlace.MENU || next == this.place) {
            return;
        }
        this.place = next;
        this.samples.forget(this.music.filesOfOthersThan(next));
        this.samples.forget(this.loops.filesOfAmbienceElsewhere());
    }

    private void start(SoundBank bank) {
        for (int i = 0; i < this.starts.size(); i++) {
            Sounding sounding = this.starts.get(i);
            SoundLog.Outcome outcome = this.startOnce(sounding, bank.takes(sounding.cue().id()));
            this.log.tell(this.frame, sounding.cue().id(), sounding.source(), outcome);
        }
        this.starts.clear();
    }

    private SoundLog.Outcome startOnce(Sounding sounding, List<Sample> loaded) {
        CueRule rule = this.rules.ruleOf(sounding.cue());
        int take = this.takes.takeOf(sounding, loaded.size());
        Sample sample = loaded.get(take);
        VoiceHold hold = this.admission.holdFor(sounding.cue(), sample.length());
        if (!this.mixer.playOnce(hold, sample, rule.bus(), rule.gainOf(sounding), sounding.across().orElse(Voice.MIDDLE),
                rule.rateOf(sounding))) {
            return SoundLog.Outcome.NO_VOICE;
        }
        this.takes.played(sounding.cue(), take);
        return SoundLog.Outcome.PLAYED;
    }

    private void endBlock() {
        this.log.publish();
        this.frame += BLOCK_FRAMES;
    }
}
