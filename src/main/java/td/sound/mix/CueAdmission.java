package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.SoundScene;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.List;

/**
 * Decides which of the starts is heard, by the rule of its cue and by what sounds already. What the player must not miss
 * and what answers the player's own act is never dropped for want of room: it takes a place, or waits for one.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class CueAdmission {

    /** How many voices all cues of the crowd have together. */
    private static final int CROWD_VOICES = 12;
    /** What a voice takes to go whose place is taken: less than a block, so the place is free in the next. */
    private static final int TAKEN_FRAMES = Sample.framesIn(0.005);
    private static final int MOST_WAITING = 2;
    private static final long LONG_AGO = -Integer.MAX_VALUE;

    private final SceneFollower follower;
    private final SoundMixer mixer;
    private final SoundLog log;
    /** By the cue's ordinal. */
    private final CueState[] cues;
    /** What begins in this block. */
    private final Sounding[] admitted;
    private int admittedCount;
    private SoundBank bank = SoundBank.empty();
    private double speed;
    private long frame;
    private long hushUntil;

    CueAdmission(CueRules rules, SceneFollower follower, SoundMixer mixer, SoundLog log) {
        this.follower = follower;
        this.mixer = mixer;
        this.log = log;
        this.cues = Arrays.stream(Cue.values()).map(cue -> new CueState(cue, rules.ruleOf(cue))).toArray(CueState[]::new);
        this.admitted = new Sounding[this.cues.length];
    }

    /** One of the voices a cue may have. It is free unless its hold sounds: one that fades needs nobody any more. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Place {

        private final VoiceHold voice = new VoiceHold();
        private long began;
        private int length;

        boolean isTaken() {
            return this.voice.state() == Voice.State.SOUNDS;
        }
    }

    /** A cue: the voices it has, when it last began, and what of it waits. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class CueState {

        private final Cue cue;
        private final CueRule rule;
        private final Place[] places;
        /**
         * What waits, the oldest first. It leaves as it begins, is refused, or its game is left; where only the newest waits,
         * also as a newer one comes or its cue leaves the scene.
         */
        private final Sounding[] waiting = new Sounding[MOST_WAITING];
        private int waitingCount;
        private long last = LONG_AGO;

        CueState(Cue cue, CueRule rule) {
            this.cue = cue;
            this.rule = rule;
            this.places = new Place[rule.voices()];
            Arrays.setAll(this.places, _ -> new Place());
        }

        boolean waitsOutItsGap() {
            return this.rule.tier().waitsOutItsGap() || this.rule.newestWaits();
        }

        int taken() {
            int count = 0;
            for (Place place : this.places) {
                count += place.isTaken() ? 1 : 0;
            }
            return count;
        }

        /** The place that has sounded longest, where all are taken. */
        Place oldest() {
            Place oldest = this.places[0];
            for (Place place : this.places) {
                oldest = place.began < oldest.began ? place : oldest;
            }
            return oldest;
        }

        Sounding takeFirstWaiting() {
            Sounding first = this.waiting[0];
            this.waitingCount--;
            System.arraycopy(this.waiting, 1, this.waiting, 0, this.waitingCount);
            return first;
        }
    }

    /**
     * Leaves in {@code starts} what begins with the block at {@code frame}, at most one of each cue: of what was in it and
     * of what waited. Each that is not heard is told with its reason, once that is settled. Whoever plays them asks
     * {@link #holdFor} for each.
     */
    void admit(List<Sounding> starts, SoundScene scene, SoundBank loaded, long now) {
        this.bank = loaded;
        this.speed = scene.situation().speed();
        this.frame = now;
        this.admittedCount = 0;
        if (this.follower.isAnotherGame()) {
            this.leaveGame();
        }
        // What silences the block comes first, so that nothing begins beside it and is lost in the silence.
        this.judge(starts, true);
        this.judgeWaiting();
        this.judge(starts, false);
        this.makeRoom();
        starts.clear();
        for (int i = 0; i < this.admittedCount; i++) {
            starts.add(this.admitted[i]);
        }
    }

    /** The hold for {@code cue}, which this block admitted, to play {@code length} frames with. */
    VoiceHold holdFor(Cue cue, int length) {
        CueState state = this.cues[cue.ordinal()];
        int free = 0;
        while (state.places[free].isTaken()) {
            free++;
        }
        Place place = state.places[free];
        place.began = this.frame;
        place.length = length;
        return place.voice;
    }

    /** Lets all that sounds of {@code cue} fade within {@code frames}, and tells whether any did. */
    boolean letGo(Cue cue, int frames) {
        CueState state = this.cues[cue.ordinal()];
        boolean sounded = state.taken() > 0;
        for (Place place : state.places) {
            place.voice.letGo(frames);
        }
        return sounded;
    }

    /** Whether something sounds that music and ambience give way to. */
    boolean isCalling() {
        for (CueState state : this.cues) {
            if (state.rule.tier().isCalling() && state.taken() > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether the whole of this block is silent before something that began. */
    boolean isHushed() {
        return this.frame + SoundDesk.BLOCK_FRAMES <= this.hushUntil;
    }

    /** Whether {@code cue} brings a hush and will have a voice for it at the frame {@code at}. */
    boolean canHushAt(Cue cue, long at) {
        CueState state = this.cues[cue.ordinal()];
        if (state.rule.hush() == 0 || !this.isLoaded(state) || !state.rule.tier().isHeardAt(this.speed)) {
            return false;
        }
        for (Place place : state.places) {
            if (!place.isTaken() || place.began + place.length <= at) {
                return true;
            }
        }
        return false;
    }

    /** Judges those of {@code starts} that bring a hush, or the others. */
    private void judge(List<Sounding> starts, boolean hushing) {
        for (int i = 0; i < starts.size(); i++) {
            Sounding sounding = starts.get(i);
            CueState state = this.cues[sounding.cue().ordinal()];
            if (state.rule.hush() > 0 != hushing) {
                continue;
            }
            if (state.waitingCount > 0 || this.hasToWait(state)) {
                this.leaveWaiting(state, sounding);
            } else {
                this.settle(state, sounding);
            }
        }
    }

    private void judgeWaiting() {
        for (CueState state : this.cues) {
            if (state.waitingCount == 0) {
                continue;
            }
            if (state.rule.newestWaits() && !this.follower.isListed(state.cue)) {
                this.dropWaiting(state, SoundLog.Outcome.LEFT);
            } else if (!this.hasToWait(state)) {
                this.settle(state, state.takeFirstWaiting());
            }
        }
    }

    /** Whether one of {@code state} begins later than now, and not never. */
    private boolean hasToWait(CueState state) {
        if (!this.isLoaded(state)) {
            return false;
        }
        if (this.isHushed()) {
            return state.rule.tier().isNeverDropped();
        }
        if (this.isInGap(state)) {
            return state.waitsOutItsGap();
        }
        return state.rule.tier().isNeverDropped() && !this.hasFreeVoice();
    }

    /** For each cue that waits for nothing but a voice, one of the crowd gives up its own for the next block. */
    private void makeRoom() {
        if (this.isHushed() || this.hasFreeVoice()) {
            return;
        }
        for (CueState state : this.cues) {
            if (state.waitingCount > 0 && !this.isInGap(state)) {
                this.letGoOfOldestInCrowd();
            }
        }
    }

    private void letGoOfOldestInCrowd() {
        long oldest = Long.MAX_VALUE;
        for (CueState state : this.cues) {
            for (Place place : state.places) {
                oldest = state.rule.tier().isCrowd() && place.isTaken() ? Math.min(oldest, place.began) : oldest;
            }
        }
        for (CueState state : this.cues) {
            for (Place place : state.places) {
                if (state.rule.tier().isCrowd() && place.isTaken() && place.began == oldest) {
                    place.voice.letGo(TAKEN_FRAMES);
                    return;
                }
            }
        }
    }

    private void leaveWaiting(CueState state, Sounding sounding) {
        if (state.rule.newestWaits() && state.waitingCount > 0) {
            this.tell(state.waiting[0], SoundLog.Outcome.REPLACED);
            state.waiting[0] = sounding;
        } else if (state.waitingCount < MOST_WAITING) {
            state.waiting[state.waitingCount] = sounding;
            state.waitingCount++;
        } else {
            this.tell(sounding, SoundLog.Outcome.JOINED);
        }
    }

    private void settle(CueState state, Sounding sounding) {
        SoundLog.Outcome outcome = this.outcomeOf(state);
        if (outcome != SoundLog.Outcome.PLAYED) {
            this.tell(sounding, outcome);
            return;
        }
        this.admitted[this.admittedCount] = sounding;
        this.admittedCount++;
        state.last = this.frame;
        if (state.rule.hush() > 0) {
            this.hushUntil = this.frame + state.rule.hush();
        }
    }

    /** What comes of one of {@code state} that does not wait. */
    private SoundLog.Outcome outcomeOf(CueState state) {
        if (!this.isLoaded(state)) {
            return SoundLog.Outcome.NOT_LOADED;
        }
        if (!state.rule.tier().isHeardAt(this.speed)) {
            return SoundLog.Outcome.TOO_FAST;
        }
        if (this.isHushed()) {
            return SoundLog.Outcome.HUSHED;
        }
        if (this.isInGap(state)) {
            return state.rule.tier().isNeverDropped() ? SoundLog.Outcome.ANSWERED : SoundLog.Outcome.TOO_SOON;
        }
        return this.hasFreeVoice() ? this.findPlace(state) : SoundLog.Outcome.NO_VOICE;
    }

    /** At the cap of its cue the oldest gives way, once it may. */
    private SoundLog.Outcome findPlace(CueState state) {
        if (state.taken() == state.places.length) {
            Place oldest = state.oldest();
            if (!state.rule.tier().givesWayAfter(this.frame - oldest.began, oldest.length)) {
                return SoundLog.Outcome.AT_CAP;
            }
            oldest.voice.letGo(TAKEN_FRAMES);
            return SoundLog.Outcome.PLAYED;
        }
        boolean crowded = state.rule.tier().isCrowd() && this.crowd() >= CROWD_VOICES;
        return crowded ? SoundLog.Outcome.CROWD_FULL : SoundLog.Outcome.PLAYED;
    }

    /** How many of the crowd sound, with those that begin in this block. */
    private int crowd() {
        int count = 0;
        for (CueState state : this.cues) {
            if (state.rule.tier().isCrowd()) {
                count += state.taken() + (state.last == this.frame ? 1 : 0);
            }
        }
        return count;
    }

    private boolean hasFreeVoice() {
        return this.mixer.freeVoices() > this.admittedCount;
    }

    /** Whether the last of {@code state} began too short a time ago: in this very block at least. */
    private boolean isInGap(CueState state) {
        return this.frame - state.last < Math.max(state.rule.gapAt(this.speed), 1);
    }

    private boolean isLoaded(CueState state) {
        return !this.bank.takes(state.cue.id()).isEmpty();
    }

    /** What waited is dropped, and a silence is over with the game whose sound it was before. */
    private void leaveGame() {
        this.hushUntil = this.frame;
        for (CueState state : this.cues) {
            this.dropWaiting(state, SoundLog.Outcome.OTHER_GAME);
        }
    }

    private void dropWaiting(CueState state, SoundLog.Outcome outcome) {
        while (state.waitingCount > 0) {
            this.tell(state.takeFirstWaiting(), outcome);
        }
    }

    private void tell(Sounding sounding, SoundLog.Outcome outcome) {
        this.log.tell(this.frame, sounding.cue().id(), sounding.source(), outcome);
    }
}
