package td.sound.mix;

import td.board.GroundMotif;
import td.sound.scene.Situation;
import td.sound.scene.SoundSource;
import td.sound.scene.WaveStage;
import td.util.ThreadConfined;

import java.util.List;

/**
 * Plays the music of the place: keeps each set's clock and has every stem as loud as the state asks, and as who still
 * fights. A clock that has started runs on whatever is heard, so a stem that comes late, or comes back, joins where the
 * others are. What plays once has its own beginning, and one that is not there then is left out: late, it would be wrong.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class MusicPlayer {

    private final MusicDirector director;
    private final SoundMixer mixer;
    private final SampleSource samples;
    private final SoundLog log;
    /** Every set of every place, those of one place in the order they are loaded. */
    private final Part[] parts;

    private MusicState state = MusicState.SILENT;
    /** The frame it went over to that state. */
    private long since;
    /** What the director asked for last; until {@link #due} it is waited for. */
    private MusicState asked = MusicState.SILENT;
    private long due;
    /**
     * How many frames ago the last wave ended, counted no further than anyone asks. While the music is silent it counts as
     * long ago, a wave that runs too: silence ends what the wave began.
     */
    private int sinceWave = MusicDirector.CALM_AFTER;

    MusicPlayer(MusicSets sets, SoundMixer mixer, SampleSource samples, SoundLog log) {
        this.director = new MusicDirector(sets);
        this.mixer = mixer;
        this.samples = samples;
        this.log = log;
        this.parts = sets.rows().stream().flatMap(row -> row.sets().stream().map(set -> new Part(row.place(), set))).toArray(Part[]::new);
    }

    /** One set, and its clock. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Part {

        private final GroundMotif place;
        private final MusicSet set;
        private final int barFrames;
        private final Stem[] stems;
        /** Whether its clock starts anew as a state is left, by the state's ordinal. */
        private final boolean[] startsAnewAfter;
        private boolean started;
        /** The frame its clock counts from, once it has started. */
        private long start;

        Part(GroundMotif place, MusicSet set) {
            this.place = place;
            this.set = set;
            this.barFrames = set.barFrames();
            this.stems = set.stems().stream().map(stem -> new Stem(stem, set.fileOf(stem), set.gainsOf(stem))).toArray(Stem[]::new);
            this.startsAnewAfter = new boolean[MusicState.values().length];
            for (MusicState state : MusicState.values()) {
                this.startsAnewAfter[state.ordinal()] =
                        set.clock() == MusicSet.Clock.OF_ITS_OWN && (!set.isHeardIn(state) || set.playsOnceIn(state));
            }
        }

        /** Its place is seen at {@code frame}. */
        void seePlace(long frame) {
            if (!this.started) {
                this.startAnew(frame);
            }
        }

        /** The music goes over from {@code before} at {@code frame}. */
        void leave(MusicState before, long frame) {
            if (this.startsAnewAfter[before.ordinal()]) {
                this.startAnew(frame);
            }
        }

        private void startAnew(long frame) {
            this.started = true;
            this.start = frame;
        }

        /** How many frames after {@code frame} the bar line number {@code bars} comes; one that falls on it is the first. */
        long framesTo(int bars, long frame) {
            long into = (frame - this.start) % this.barFrames;
            return (bars - 1L) * this.barFrames + (into == 0 ? 0 : this.barFrames - into);
        }
    }

    /** One stem, and the voice it has while it is heard. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Stem {

        private final MusicSet.Stem plays;
        private final String file;
        /** How loud it is in each state, by the state's ordinal. */
        private final float[] gains;
        private final VoiceHold voice = new VoiceHold();
        /** Whether it was told that no voice is free for it, which is told once and not at every block. */
        private boolean waits;

        Stem(MusicSet.Stem plays, String file, float[] gains) {
            this.plays = plays;
            this.file = file;
            this.gains = gains;
        }

        /** How loud it is in {@code state}: 0 where it is off, and where the one whose part it is has none any more. */
        float gainIn(MusicState state, Situation now) {
            return this.plays.isHeardIn(now.fight()) ? this.gains[state.ordinal()] : 0;
        }

        /** Whether it plays on where it is no longer asked for: an ending of its own level leaves it, and nothing else does. */
        boolean ringsOutUnder(MusicState state, boolean inItsPlace) {
            return inItsPlace && state == MusicState.SILENT && this.plays.play() == MusicSet.Play.ONCE_TO_ITS_END;
        }
    }

    /** Has the music follow {@code now} in the block that begins at {@code frame}. */
    void follow(Situation now, SoundBank bank, long frame) {
        for (Part part : this.parts) {
            if (part.place == now.place()) {
                part.seePlace(frame);
                this.wantMissing(part, bank);
            }
        }
        this.move(this.director.next(this.state, now, this.sinceWave), now.place(), frame);
        for (Part part : this.parts) {
            this.sound(part, now, bank, frame);
        }
        this.sinceWave = this.sinceWaveAfter(now);
    }

    private int sinceWaveAfter(Situation now) {
        if (this.state == MusicState.SILENT) {
            return MusicDirector.CALM_AFTER;
        }
        return now.wave() == WaveStage.RUNNING ? 0 : Math.min(this.sinceWave + SoundDesk.BLOCK_FRAMES, MusicDirector.CALM_AFTER);
    }

    private void wantMissing(Part part, SoundBank bank) {
        for (Stem stem : part.stems) {
            if (bank.takes(stem.file).isEmpty()) {
                this.samples.want(stem.file);
            }
        }
    }

    private void move(MusicDirector.Change change, GroundMotif place, long frame) {
        if (change.state() != this.asked) {
            this.asked = change.state();
            this.due = change.bars() == 0 ? frame : frame + this.framesTo(change.bars(), place, frame);
        }
        if (this.asked != this.state && frame >= this.due) {
            for (Part part : this.parts) {
                part.leave(this.state, frame);
            }
            this.state = this.asked;
            this.since = frame;
            this.log.tell(frame, this.state.id(), SoundSource.game(), SoundLog.Outcome.PLAYED);
        }
    }

    /** By the bars of the set that is heard; none where none is, so nothing is waited for. */
    private long framesTo(int bars, GroundMotif place, long frame) {
        for (Part part : this.parts) {
            if (part.place == place && part.set.isHeardIn(this.state)) {
                return part.framesTo(bars, frame);
            }
        }
        return 0;
    }

    private void sound(Part part, Situation now, SoundBank bank, long frame) {
        boolean inItsPlace = part.place == now.place();
        MusicState as = inItsPlace ? this.state : MusicState.SILENT;
        int fade = part.set.fadeTo(as);
        for (Stem stem : part.stems) {
            float gain = stem.gainIn(as, now);
            if (gain == 0) {
                this.silence(stem, stem.ringsOutUnder(as, inItsPlace), fade, frame);
            } else if (stem.plays.playsOnce()) {
                this.playAsStateBegins(stem, bank, gain, frame);
            } else {
                this.loop(stem, bank, gain, fade, frame - part.start, frame);
            }
        }
    }

    private void loop(Stem stem, SoundBank bank, float gain, int fade, long clock, long frame) {
        if (stem.voice.state() == Voice.State.OVER) {
            this.join(stem, bank, gain, fade, clock, frame);
            return;
        }
        if (stem.voice.state() == Voice.State.FADES) {
            this.log.tell(frame, stem.file, SoundSource.game(), SoundLog.Outcome.PLAYED);
        }
        stem.voice.moveTo(gain, fade);
    }

    private void silence(Stem stem, boolean ringsOut, int fade, long frame) {
        stem.waits = false;
        if (stem.voice.state() == Voice.State.SOUNDS && !ringsOut) {
            stem.voice.letGo(fade);
            this.log.tell(frame, stem.file, SoundSource.game(), SoundLog.Outcome.ENDED);
        }
    }

    private void playAsStateBegins(Stem stem, SoundBank bank, float gain, long frame) {
        if (this.since != frame) {
            return;
        }
        List<Sample> loaded = bank.takes(stem.file);
        SoundLog.Outcome outcome = SoundLog.Outcome.NOT_LOADED;
        if (!loaded.isEmpty()) {
            boolean played = this.mixer.playOnce(stem.voice, loaded.getFirst(), SoundBus.MUSIC, gain, Voice.MIDDLE, 1);
            outcome = played ? SoundLog.Outcome.PLAYED : SoundLog.Outcome.NO_VOICE;
        }
        this.log.tell(frame, stem.file, SoundSource.game(), outcome);
    }

    /** Begins where the set's clock stands. Without a sample or a free voice it is tried again at the next block. */
    private void join(Stem stem, SoundBank bank, float gain, int fade, long clock, long frame) {
        List<Sample> loaded = bank.takes(stem.file);
        if (loaded.isEmpty()) {
            return;
        }
        Sample sample = loaded.getFirst();
        int from = (int) (clock % sample.length());
        boolean joined = this.mixer.loop(stem.voice, sample, SoundBus.MUSIC, gain, Voice.MIDDLE, from, fade);
        if (joined || !stem.waits) {
            this.log.tell(frame, stem.file, SoundSource.game(), joined ? SoundLog.Outcome.PLAYED : SoundLog.Outcome.NO_VOICE);
        }
        stem.waits = !joined;
    }
}
