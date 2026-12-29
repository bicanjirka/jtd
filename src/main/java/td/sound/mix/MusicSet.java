package td.sound.mix;

import td.sound.scene.Fight;
import td.sound.scene.FightVoice;
import td.util.GameStartupException;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A piece of music made of stems that run in step, and how it is mixed in each {@link MusicState}.
 *
 * @param name      what the names of its stems' files begin with
 * @param introBars how many bars its intro lasts, which are over before the fight's own music comes; 0 where it has none
 * @param turnBars how many bars it leads over for as the fight grows harder, each time; 0 where it goes there at once
 * @param outBars  how many bars after the start of its way out the music of the next place begins; 0 where it has none
 * @param clock     from when the stems that go on and on are counted
 * @param mixes     the states it is heard in; in any other it is off
 */
record MusicSet(String name, int beatsAMinute, int beatsABar, int introBars, int turnBars, int outBars, Clock clock,
                Map<MusicState, Mix> mixes) {

    private static final int SECONDS_A_MINUTE = 60;
    /** How it goes where a state has no mix of its own. */
    private static final Mix OFF = new Mix(Sample.framesIn(1), List.of());

    MusicSet {
        Map<MusicState, Mix> ordered = new EnumMap<>(MusicState.class);
        ordered.putAll(mixes);
        requireBars(name, ordered, MusicState.INTRO, introBars);
        requireBars(name, ordered, MusicState.TURNS_HARDER, turnBars);
        // One that grows harder only once has no second turn.
        if (ordered.containsKey(MusicState.TURNS_HARDEST) || ordered.containsKey(MusicState.HARDEST)) {
            requireBars(name, ordered, MusicState.TURNS_HARDEST, turnBars);
        }
        requireBars(name, ordered, MusicState.LEAVES, outBars);
        ordered.forEach((state, mix) -> {
            if (mix.levels().stream().map(Level::stem).distinct().count() < mix.levels().size()) {
                throw new GameStartupException("The mix of " + name + " for " + state + " names a stem twice");
            }
        });
        List<Stem> stems = stemsOf(ordered);
        if (stems.stream().map(Stem::name).distinct().count() < stems.size()) {
            throw new GameStartupException("The mixes of " + name + " do not agree on how a stem plays");
        }
        mixes = Collections.unmodifiableMap(ordered);
    }

    private static void requireBars(String name, Map<MusicState, Mix> mixes, MusicState state, int bars) {
        if (mixes.getOrDefault(state, OFF).levels().isEmpty() == bars > 0) {
            throw new GameStartupException("The mix of " + name + " for " + state + " and how many bars it lasts do not come together");
        }
    }

    /** From when a set's clock counts. */
    enum Clock {
        /** From when it is first heard in its place. It goes on through every state there, so the music is where it would be. */
        OF_THE_PLACE,
        /** From when it begins to be heard, and anew as a state is left whose stems play once: what follows has its own beginning. */
        OF_ITS_OWN
    }

    /** How a stem plays. */
    enum Play {
        /** On and on, by the set's clock. */
        LOOPS,
        /** Once, from its own beginning as a state begins that has it. */
        ONCE,
        /** The same, and the silence of its level's ending does not cut it. */
        ONCE_TO_ITS_END,
        /** The same, and the music of the next place does not cut it either: it sounds out under that. */
        ONCE_INTO_THE_NEXT
    }

    /**
     * One stem.
     *
     * @param voice which part of the fight's it is: it is heard only while that one sounds. Empty for one that always does
     */
    record Stem(String name, Play play, Optional<FightVoice> voice) {

        static Stem looped(String name) {
            return new Stem(name, Play.LOOPS, Optional.empty());
        }

        static Stem once(String name) {
            return new Stem(name, Play.ONCE, Optional.empty());
        }

        static Stem onceToItsEnd(String name) {
            return new Stem(name, Play.ONCE_TO_ITS_END, Optional.empty());
        }

        static Stem onceIntoTheNext(String name) {
            return new Stem(name, Play.ONCE_INTO_THE_NEXT, Optional.empty());
        }

        static Stem partOf(FightVoice voice, String name) {
            return new Stem(name, Play.LOOPS, Optional.of(voice));
        }

        boolean playsOnce() {
            return this.play != Play.LOOPS;
        }

        /** Whether its part sounds in {@code fight}; always where it is no part. */
        boolean isHeardIn(Optional<Fight> fight) {
            // Asked at every block, which makes nothing: a filter here would need a predicate made at each call.
            return this.voice.isEmpty() || fight.isPresent() && fight.get().voices().contains(this.voice.get());
        }

        /** This stem, louder than its file by {@code decibels}. */
        Level at(double decibels) {
            return new Level(this, CueRule.gain(decibels));
        }
    }

    /**
     * How loud the stems are in a state.
     *
     * @param fade   how long the change to it takes, in frames
     * @param levels the stems that are heard; any other is off
     */
    record Mix(int fade, List<Level> levels) {

        Mix {
            levels = List.copyOf(levels);
        }
    }

    /** How loud one stem is, 1 being as its file is. */
    record Level(Stem stem, float gain) {
    }

    /** A mix and the state it is for. */
    record Row(MusicState state, Mix mix) {
    }

    /** The set of {@code rows}, one a state at most, on the clock of its place, without an intro, a turn or a way out. */
    static MusicSet of(String name, int beatsAMinute, int beatsABar, Row... rows) {
        Map<MusicState, Mix> mixes = new EnumMap<>(MusicState.class);
        for (Row row : rows) {
            if (mixes.put(row.state(), row.mix()) != null) {
                throw new GameStartupException("Two mixes of " + name + " for " + row.state());
            }
        }
        return new MusicSet(name, beatsAMinute, beatsABar, 0, 0, 0, Clock.OF_THE_PLACE, mixes);
    }

    /** This set on {@code next}. */
    MusicSet withClock(Clock next) {
        return new MusicSet(this.name, this.beatsAMinute, this.beatsABar, this.introBars, this.turnBars, this.outBars, next, this.mixes);
    }

    /** This set, led in for {@code bars} bars by {@code levels}, which are there {@code seconds} after the intro begins. */
    MusicSet withIntro(int bars, double seconds, Level... levels) {
        return new MusicSet(this.name, this.beatsAMinute, this.beatsABar, bars, this.turnBars, this.outBars, this.clock,
                this.mixesWith(in(MusicState.INTRO, seconds, levels)));
    }

    /**
     * This set, which leads over for {@code bars} bars by {@code harder} as the fight grows harder, which it does once. That
     * begins on a bar line, and what else is heard is gone {@code seconds} later.
     */
    MusicSet withTurn(int bars, double seconds, Level harder) {
        return new MusicSet(this.name, this.beatsAMinute, this.beatsABar, this.introBars, bars, this.outBars, this.clock,
                this.mixesWith(in(MusicState.TURNS_HARDER, seconds, harder)));
    }

    /** The same for a fight that grows harder once more, by {@code hardest}. */
    MusicSet withTurns(int bars, double seconds, Level harder, Level hardest) {
        return new MusicSet(this.name, this.beatsAMinute, this.beatsABar, this.introBars, bars, this.outBars, this.clock,
                this.mixesWith(in(MusicState.TURNS_HARDER, seconds, harder), in(MusicState.TURNS_HARDEST, seconds, hardest)));
    }

    /**
     * This set, which leads over to the music of the next place by {@code levels}: they begin on a bar line, what else is
     * heard is gone {@code seconds} later, and the next music begins {@code bars} bars after them.
     */
    MusicSet withWayOut(int bars, double seconds, Level... levels) {
        return new MusicSet(this.name, this.beatsAMinute, this.beatsABar, this.introBars, this.turnBars, bars, this.clock,
                this.mixesWith(in(MusicState.LEAVES, seconds, levels)));
    }

    private Map<MusicState, Mix> mixesWith(Row... rows) {
        Map<MusicState, Mix> all = new EnumMap<>(MusicState.class);
        all.putAll(this.mixes);
        for (Row row : rows) {
            all.put(row.state(), row.mix());
        }
        return all;
    }

    /** In {@code state} the stems of {@code levels} are heard, and are there {@code seconds} after the change to it. */
    static Row in(MusicState state, double seconds, Level... levels) {
        return new Row(state, new Mix(Sample.framesIn(seconds), List.of(levels)));
    }

    /** The stem {@code stem}, which goes on and on and hangs on nobody, louder than its file by {@code decibels}. */
    static Level stem(String stem, double decibels) {
        return Stem.looped(stem).at(decibels);
    }

    /** How long a bar is, in frames. */
    int barFrames() {
        return Sample.framesIn((double) SECONDS_A_MINUTE * this.beatsABar / this.beatsAMinute);
    }

    /** Every stem that is heard in any state. */
    List<Stem> stems() {
        return stemsOf(this.mixes);
    }

    private static List<Stem> stemsOf(Map<MusicState, Mix> mixes) {
        return mixes.values().stream().flatMap(mix -> mix.levels().stream()).map(Level::stem).distinct().toList();
    }

    /** What the files of {@code stem} are named. */
    String fileOf(Stem stem) {
        return this.name + "." + stem.name();
    }

    /** Whether any stem sounds in {@code state}: one may have a mix without any, only to say how fast it is gone. */
    boolean isHeardIn(MusicState state) {
        return !this.mixOf(state).levels().isEmpty();
    }

    /** Whether what is heard in {@code state} plays once. */
    boolean playsOnceIn(MusicState state) {
        return this.mixOf(state).levels().stream().anyMatch(level -> level.stem().playsOnce());
    }

    /** How long the change to {@code state} takes, in frames. */
    int fadeTo(MusicState state) {
        return this.mixOf(state).fade();
    }

    /** How loud {@code stem} is in {@code state}: 0 where it is off. */
    float gainOf(Stem stem, MusicState state) {
        return this.mixOf(state).levels().stream().filter(level -> level.stem().equals(stem)).map(Level::gain).findFirst().orElse(0f);
    }

    /** The gains of {@code stem} in the order of {@link MusicState}. */
    float[] gainsOf(Stem stem) {
        float[] gains = new float[MusicState.values().length];
        Arrays.stream(MusicState.values()).forEach(state -> gains[state.ordinal()] = this.gainOf(stem, state));
        return gains;
    }

    private Mix mixOf(MusicState state) {
        return this.mixes.getOrDefault(state, OFF);
    }
}
