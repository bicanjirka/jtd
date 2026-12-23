package td.sound.mix;

import td.board.GroundMotif;
import td.sound.scene.Situation;
import td.sound.scene.SoundSource;
import td.sound.scene.WaveStage;
import td.util.ThreadConfined;

import java.util.List;

/**
 * Plays the music of the place: keeps each set's clock and has every stem as loud as the state asks. A set's clock starts
 * as its place is first seen and never stops, so a stem that comes late, or comes back, joins where the others are.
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
        private boolean started;
        /** The frame its clock counts from, once it has started. */
        private long start;

        Part(GroundMotif place, MusicSet set) {
            this.place = place;
            this.set = set;
            this.barFrames = set.barFrames();
            this.stems = set.stems().stream().map(stem -> new Stem(set.fileOf(stem), set.gainsOf(stem))).toArray(Stem[]::new);
        }

        void startAt(long frame) {
            if (!this.started) {
                this.started = true;
                this.start = frame;
            }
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

        private final String file;
        /** How loud it is in each state, by the state's ordinal. */
        private final float[] gains;
        private final VoiceHold voice = new VoiceHold();
        /** Whether it was told that no voice is free for it, which is told once and not at every block. */
        private boolean waits;

        Stem(String file, float[] gains) {
            this.file = file;
            this.gains = gains;
        }
    }

    /** Has the music follow {@code now} in the block that begins at {@code frame}. */
    void follow(Situation now, SoundBank bank, long frame) {
        for (Part part : this.parts) {
            if (part.place == now.place()) {
                part.startAt(frame);
                this.wantMissing(part, bank);
            }
        }
        this.move(this.director.next(this.state, now, this.sinceWave), now.place(), frame);
        for (Part part : this.parts) {
            this.sound(part, part.place == now.place() ? this.state : MusicState.SILENT, bank, frame);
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
            this.state = this.asked;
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

    private void sound(Part part, MusicState as, SoundBank bank, long frame) {
        int fade = part.set.fadeTo(as);
        for (Stem stem : part.stems) {
            float gain = stem.gains[as.ordinal()];
            if (gain == 0) {
                this.letGo(stem, fade, frame);
            } else if (stem.voice.state() == Voice.State.OVER) {
                this.join(stem, bank, gain, fade, frame - part.start, frame);
            } else {
                if (stem.voice.state() == Voice.State.FADES) {
                    this.log.tell(frame, stem.file, SoundSource.game(), SoundLog.Outcome.PLAYED);
                }
                stem.voice.moveTo(gain, fade);
            }
        }
    }

    private void letGo(Stem stem, int fade, long frame) {
        stem.waits = false;
        if (stem.voice.state() == Voice.State.SOUNDS) {
            stem.voice.letGo(fade);
            this.log.tell(frame, stem.file, SoundSource.game(), SoundLog.Outcome.ENDED);
        }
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
