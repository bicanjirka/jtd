package td.sound.mix;

import td.sound.scene.FightTheme;
import td.sound.scene.Rewind;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundSource;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Plays the music of the place: keeps each set's clock and has every stem as loud as the state asks, and as who still
 * fights. A clock that has started runs on whatever is heard, so a stem that comes late, or comes back, joins where the
 * others are; the first of them begins at its beginning. What plays once has its own beginning, and one that is not there
 * then is left out: late, it would be wrong.
 *
 * <p>While time is turned back the music runs backward, counted here and not by the scenes, whose pulses are too coarse
 * for a beat, and no state is changed. Where the turn leads on, it comes to a bar line just as it ends: so what the fight
 * goes on with begins on the beat that led there.
 *
 * <p>A boss's music is its own wherever it is fought: it is heard beside the place's, which is then off, and it belongs to the
 * place until the next fight with music there, or the next place.
 *
 * <p>Where a place has a way out, its music leads over to the next one's: it stays that place's until the way out is over,
 * though the scenes are of the next already.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class MusicPlayer {

    /** What a jump in the music takes from the one place to the other. */
    private static final int JUMP_FRAMES = Sample.framesIn(0.03);
    /** How much sooner than its time a turn may be gone from the scenes, which come by pulses, and still not be cut short. */
    private static final int EARLY_FRAMES = Sample.framesIn(0.1);
    /** What the music takes to be there as it begins at its beginning, which is as soft as it is meant to be. */
    private static final int BEGIN_FRAMES = Sample.framesIn(0.01);
    /** How long a fight that is not loaded yet is waited for beyond its time. */
    private static final int LATEST_FRAMES = Sample.framesIn(3);
    private static final int NO_TURN = -1;

    private final MusicDirector director;
    private final SoundMixer mixer;
    private final SampleSource samples;
    private final SoundLog log;
    /** Every set of every place and then of every fight, those of one in the order they are loaded. */
    private final Part[] parts;

    /** Whose music it is; the scenes may be of the next place already. */
    private SoundPlace place = SoundPlace.MENU;
    /** The last fight there that has music. */
    private Optional<FightTheme> fought = Optional.empty();
    private MusicState state = MusicState.SILENT;
    /** The frame it went over to that state. */
    private long since;
    /** What the director asked for last; until {@link #due} it is waited for. */
    private MusicDirector.Change asked = MusicDirector.Change.atOnce(MusicState.SILENT);
    private long due;
    /** The turn of time that is followed, or was last. */
    private int turn = NO_TURN;
    /** Whether that one leads on. */
    private boolean leadsOn;
    /** The frame the music goes forward again. */
    private long forwardAt;
    /** Whether the fight's end has the music fade to nothing. */
    private boolean leaving;

    MusicPlayer(MusicSets sets, SoundMixer mixer, SampleSource samples, SoundLog log) {
        this.director = new MusicDirector(sets);
        this.mixer = mixer;
        this.samples = samples;
        this.log = log;
        this.parts = Stream.concat(
                sets.places().stream().map(place -> new Part(place.ground(), EnumSet.of(place.ground()), place.own())),
                sets.fights().stream().flatMap(fight -> fight.sets().stream().map(set -> new Part(fight.theme(), groundsOf(fight.theme(), sets), set))))
                .toArray(Part[]::new);
    }

    /** The grounds that have the music of {@code fight} loaded ahead. */
    private static Set<SoundPlace> groundsOf(FightTheme fight, MusicSets sets) {
        return sets.places().stream().filter(place -> place.foughtHere().contains(fight)).map(MusicSets.Place::ground)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(SoundPlace.class)));
    }

    /** One set, and its clock. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Part {

        /** Whose music it is: a {@link SoundPlace} or a {@link FightTheme}. */
        private final Enum<?> owner;
        /** Where it is loaded before it is asked for. */
        private final Set<SoundPlace> loadedAt;
        private final MusicSet set;
        private final int barFrames;
        private final Stem[] stems;
        /** Whether its clock starts anew as a state is left, by the state's ordinal. */
        private final boolean[] startsAnewAfter;
        /** Whether any of it was heard since its place or fight was entered, or still was as it was. */
        private boolean heard;
        private MusicClock clock = MusicClock.from(0);
        /** The frame it went on from another place. */
        private long jumpedAt = -1;

        Part(Enum<?> owner, Set<SoundPlace> loadedAt, MusicSet set) {
            this.owner = owner;
            this.loadedAt = loadedAt;
            this.set = set;
            this.barFrames = set.barFrames();
            this.stems = set.stems().stream().map(stem -> new Stem(stem, set.fileOf(stem), set.gainsOf(stem))).toArray(Stem[]::new);
            this.startsAnewAfter = new boolean[MusicState.values().length];
            for (MusicState state : MusicState.values()) {
                this.startsAnewAfter[state.ordinal()] =
                        set.clock() == MusicSet.Clock.OF_ITS_OWN && (!set.isHeardIn(state) || set.playsOnceIn(state));
            }
        }

        /** Its place or its fight is entered at {@code frame}. What still fades there comes back, so its clock runs on. */
        void enter(long frame) {
            this.heard = this.isLoopLeft();
            if (!this.heard) {
                this.startAnew(frame);
            }
        }

        private boolean isLoopLeft() {
            for (Stem stem : this.stems) {
                if (!stem.plays.playsOnce() && stem.voice.state() != Voice.State.OVER) {
                    return true;
                }
            }
            return false;
        }

        /** The music goes over from {@code before} at {@code frame}. */
        void leave(MusicState before, long frame) {
            if (this.startsAnewAfter[before.ordinal()]) {
                this.startAnew(frame);
            }
        }

        private void startAnew(long frame) {
            this.clock = MusicClock.from(frame);
        }

        void turnBack(long frame, long length, boolean toBar) {
            this.goBy(toBar ? this.clock.turnedBackToBar(frame, length, this.barFrames) : this.clock.turnedBack(frame, length), frame);
        }

        /** Has it go forward before its time: at {@code toBar} from where it would have come to. */
        void turnForward(long frame, boolean toBar) {
            if (this.clock.isBackwardAt(frame)) {
                this.goBy(toBar ? this.clock.arrived(frame) : this.clock.released(frame), frame);
            }
        }

        private void goBy(MusicClock next, long frame) {
            if (next.placeAt(frame) != this.clock.placeAt(frame)) {
                this.jumpedAt = frame;
            }
            this.clock = next;
        }

        /** How many frames after {@code frame} the bar line number {@code bars} comes; one that falls on it is the first. */
        long framesTo(int bars, long frame) {
            long into = Math.floorMod(this.clock.placeAt(frame), this.barFrames);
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
        /** Whether that voice runs backward. */
        private boolean backward;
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

        /** Has its voice run {@code back} or forward. */
        void run(boolean back) {
            if (this.backward != back) {
                this.voice.turnAbout();
                this.backward = back;
            }
        }

        /** Whether it plays on where it is no longer asked for: an ending of its own level leaves it, or the next place does. */
        boolean ringsOutUnder(MusicState state, boolean inItsPlace) {
            return switch (this.plays.play()) {
                case LOOPS, ONCE -> false;
                case ONCE_TO_ITS_END -> inItsPlace && state == MusicState.SILENT;
                case ONCE_INTO_THE_NEXT -> !inItsPlace || state == MusicState.SILENT;
            };
        }
    }

    /** Has the music follow {@code now} in the block that begins at {@code frame}. */
    void follow(Situation now, SoundBank bank, long frame) {
        for (Part part : this.parts) {
            if (part.loadedAt.contains(now.place()) || now.fight().isPresent() && part.owner == now.fight().get().theme()) {
                this.wantMissing(part, bank);
            }
        }
        this.followTurn(now, frame);
        if (frame >= this.forwardAt) {
            this.goOn(now, bank, frame);
        }
        this.leaving = this.isLeavingIn(now);
        for (Part part : this.parts) {
            this.sound(part, now, bank, frame);
        }
    }

    private void goOn(Situation now, SoundBank bank, long frame) {
        if (this.isPlaceHeard() && this.director.leadsOver(this.place, now.place())) {
            MusicState before = this.state;
            this.move(this.director.wayOut(before, this.place), bank, frame);
            if (before == MusicState.LEAVES && this.state != before) {
                this.enter(now.place(), frame);
            }
        } else {
            this.enter(now.place(), frame);
            this.enterFight(now, frame);
            this.move(this.director.next(this.state, now), bank, frame);
        }
    }

    /** Whether any music of the place was heard since it was entered: without that there is nothing to lead out of. */
    private boolean isPlaceHeard() {
        for (Part part : this.parts) {
            if (part.owner == this.place && part.heard) {
                return true;
            }
        }
        return false;
    }

    /** Nothing where its music is heard already. */
    private void enter(SoundPlace next, long frame) {
        if (next == this.place) {
            return;
        }
        this.place = next;
        this.fought = Optional.empty();
        this.enterThoseOf(next, frame);
    }

    /** Nothing where the fight has no music, or that is heard already. */
    private void enterFight(Situation now, long frame) {
        if (now.fight().isEmpty()) {
            return;
        }
        FightTheme theme = now.fight().get().theme();
        if (this.director.hasMusic(theme) && (this.fought.isEmpty() || this.fought.get() != theme)) {
            this.fought = Optional.of(theme);
            this.enterThoseOf(theme, frame);
        }
    }

    private void enterThoseOf(Enum<?> owner, long frame) {
        for (Part part : this.parts) {
            if (part.owner == owner) {
                part.enter(frame);
            }
        }
    }

    /** Whether {@code part} is of the place, or of the last fight there. */
    private boolean isOfHere(Part part) {
        return part.owner == this.place || this.fought.isPresent() && part.owner == this.fought.get();
    }

    /** Whether the music fades to nothing as a fight ends, which must not be heard as a cut: it gives way to no sound then. */
    boolean isLeaving() {
        return this.leaving;
    }

    /** From the fight's end on, and through the silence of the level's, which may come at once. */
    private boolean isLeavingIn(Situation now) {
        return (this.state == MusicState.FIGHT_OVER || this.leaving && this.state == MusicState.SILENT) && !this.isAsked(now);
    }

    /** Whether the state asks for any stem of the place. */
    private boolean isAsked(Situation now) {
        for (Part part : this.parts) {
            for (Stem stem : part.stems) {
                if (this.isOfHere(part) && stem.gainIn(this.state, now) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    // Asked at every block, which makes nothing: what is read here is not mapped.
    private void followTurn(Situation now, long frame) {
        Optional<Rewind> rewind = now.rewind();
        if (rewind.isPresent()) {
            if (rewind.get().turn() != this.turn) {
                this.beginTurn(rewind.get(), frame);
            }
            return;
        }
        this.turn = NO_TURN;
        if (frame < this.forwardAt - EARLY_FRAMES) {
            this.forwardAt = frame;
            for (Part part : this.parts) {
                part.turnForward(frame, this.leadsOn);
            }
        }
    }

    /** In whole blocks, so that what follows it begins with one. */
    private void beginTurn(Rewind rewind, long frame) {
        long length = Math.round(rewind.seconds() * Sample.FRAMES_PER_SECOND / SoundDesk.BLOCK_FRAMES) * SoundDesk.BLOCK_FRAMES;
        this.turn = rewind.turn();
        this.leadsOn = rewind.leadsOn();
        this.forwardAt = frame + length;
        for (Part part : this.parts) {
            if (this.isOfHere(part)) {
                part.turnBack(frame, length, rewind.leadsOn());
            }
        }
    }

    /** The files of every set that neither {@code level} nor the menu loads ahead. */
    List<String> filesOfOthersThan(SoundPlace level) {
        return Arrays.stream(this.parts).filter(part -> !part.loadedAt.contains(level) && !part.loadedAt.contains(SoundPlace.MENU))
                .flatMap(part -> Arrays.stream(part.stems)).map(stem -> stem.file).toList();
    }

    private void wantMissing(Part part, SoundBank bank) {
        for (Stem stem : part.stems) {
            if (bank.takes(stem.file).isEmpty()) {
                this.samples.want(stem.file);
            }
        }
    }

    /** A fight is led in by what sounds once, which would be missed where it comes too late; anything else is never waited for. */
    private boolean canLeadIn(MusicState next, SoundBank bank) {
        if (next != MusicState.INTRO) {
            return true;
        }
        for (Part part : this.parts) {
            for (Stem stem : part.stems) {
                if (this.isOfHere(part) && stem.plays.playsOnce() && stem.gains[next.ordinal()] > 0 && bank.takes(stem.file).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    private void move(MusicDirector.Change change, SoundBank bank, long frame) {
        if (!change.equals(this.asked)) {
            this.asked = change;
            this.due = change.bars() == 0 ? frame : frame + this.framesTo(change.bars(), frame);
        }
        if (change.state() != this.state && frame >= this.due && (frame >= this.due + LATEST_FRAMES || this.canLeadIn(change.state(), bank))) {
            for (Part part : this.parts) {
                part.leave(this.state, frame);
            }
            this.state = change.state();
            this.since = frame;
            this.log.tell(frame, this.state.id(), SoundSource.game(), SoundLog.Outcome.PLAYED);
        }
    }

    /** By the bars of the set that is heard; none where none is, so nothing is waited for. */
    private long framesTo(int bars, long frame) {
        for (Part part : this.parts) {
            if (this.isOfHere(part) && part.set.isHeardIn(this.state)) {
                return part.framesTo(bars, frame);
            }
        }
        return 0;
    }

    private void sound(Part part, Situation now, SoundBank bank, long frame) {
        boolean inItsPlace = this.isOfHere(part);
        MusicState as = inItsPlace ? this.state : MusicState.SILENT;
        int fade = part.set.fadeTo(as);
        for (Stem stem : part.stems) {
            float gain = stem.gainIn(as, now);
            if (gain == 0) {
                this.silence(stem, stem.ringsOutUnder(as, inItsPlace), fade, frame);
            } else if (stem.plays.playsOnce()) {
                this.playAsStateBegins(stem, bank, gain, frame);
            } else {
                this.loop(stem, part, bank, gain, fade, frame);
            }
        }
    }

    private void loop(Stem stem, Part part, SoundBank bank, float gain, int fade, long frame) {
        if (stem.voice.state() == Voice.State.OVER) {
            this.join(stem, part, bank, gain, fade, frame);
            return;
        }
        if (part.jumpedAt == frame) {
            stem.voice.letGo(JUMP_FRAMES);
            this.join(stem, part, bank, gain, JUMP_FRAMES, frame);
            return;
        }
        stem.run(part.clock.isBackwardAt(frame));
        if (stem.voice.state() == Voice.State.FADES) {
            this.log.tell(frame, stem.file, SoundSource.game(), SoundLog.Outcome.PLAYED);
        }
        stem.voice.moveTo(gain, fade);
    }

    private void silence(Stem stem, boolean ringsOut, int fade, long frame) {
        stem.waits = false;
        if (stem.voice.state() == Voice.State.SOUNDS && !ringsOut) {
            if (this.leaving) {
                stem.voice.fadeAway(fade);
            } else {
                stem.voice.letGo(fade);
            }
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

    /**
     * Begins where the clock of {@code part} stands, and runs as it does; the first that is heard of a part starts that
     * clock, however late its sample came. Without a sample or a free voice it is tried again at the next block.
     */
    private void join(Stem stem, Part part, SoundBank bank, float gain, int fade, long frame) {
        List<Sample> loaded = bank.takes(stem.file);
        if (loaded.isEmpty()) {
            return;
        }
        Sample sample = loaded.getFirst();
        if (!part.heard) {
            part.startAnew(frame);
        }
        int from = Math.floorMod(part.clock.placeAt(frame), sample.length());
        boolean joined = this.mixer.loop(stem.voice, sample, SoundBus.MUSIC, gain, Voice.MIDDLE, from, part.heard ? fade : Math.min(fade, BEGIN_FRAMES));
        if (joined || !stem.waits) {
            this.log.tell(frame, stem.file, SoundSource.game(), joined ? SoundLog.Outcome.PLAYED : SoundLog.Outcome.NO_VOICE);
        }
        stem.waits = !joined;
        if (joined) {
            part.heard = true;
            stem.backward = false;
            stem.run(part.clock.isBackwardAt(frame));
        }
    }
}
