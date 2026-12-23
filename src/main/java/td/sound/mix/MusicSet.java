package td.sound.mix;

import td.util.GameStartupException;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A piece of music made of stems that run in step, and how it is mixed in each {@link MusicState}.
 *
 * @param name  what the names of its stems' files begin with
 * @param mixes the states it is heard in; in any other it is off
 */
record MusicSet(String name, int beatsAMinute, int beatsABar, Map<MusicState, Mix> mixes) {

    private static final int SECONDS_A_MINUTE = 60;
    /** How it goes where a state has no mix of its own. */
    private static final Mix OFF = new Mix(Sample.framesIn(1), List.of());

    MusicSet {
        Map<MusicState, Mix> ordered = new EnumMap<>(MusicState.class);
        ordered.putAll(mixes);
        ordered.forEach((state, mix) -> {
            if (mix.levels().stream().map(Level::stem).distinct().count() < mix.levels().size()) {
                throw new GameStartupException("The mix of " + name + " for " + state + " names a stem twice");
            }
        });
        mixes = Collections.unmodifiableMap(ordered);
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
    record Level(String stem, float gain) {
    }

    /** A mix and the state it is for. */
    record Row(MusicState state, Mix mix) {
    }

    /** The set of {@code rows}, one a state at most. */
    static MusicSet of(String name, int beatsAMinute, int beatsABar, Row... rows) {
        Map<MusicState, Mix> mixes = new EnumMap<>(MusicState.class);
        for (Row row : rows) {
            if (mixes.put(row.state(), row.mix()) != null) {
                throw new GameStartupException("Two mixes of " + name + " for " + row.state());
            }
        }
        return new MusicSet(name, beatsAMinute, beatsABar, mixes);
    }

    /** In {@code state} the stems of {@code levels} are heard, and are there {@code seconds} after the change to it. */
    static Row in(MusicState state, double seconds, Level... levels) {
        return new Row(state, new Mix(Sample.framesIn(seconds), List.of(levels)));
    }

    /** The stem {@code stem}, louder than its file by {@code decibels}. */
    static Level stem(String stem, double decibels) {
        return new Level(stem, CueRule.gain(decibels));
    }

    /** How long a bar is, in frames. */
    int barFrames() {
        return Sample.framesIn((double) SECONDS_A_MINUTE * this.beatsABar / this.beatsAMinute);
    }

    /** Every stem that is heard in any state. */
    List<String> stems() {
        return this.mixes.values().stream().flatMap(mix -> mix.levels().stream()).map(Level::stem).distinct().toList();
    }

    /** What the files of {@code stem} are named. */
    String fileOf(String stem) {
        return this.name + "." + stem;
    }

    boolean isHeardIn(MusicState state) {
        return this.mixes.containsKey(state);
    }

    /** How long the change to {@code state} takes, in frames. */
    int fadeTo(MusicState state) {
        return this.mixOf(state).fade();
    }

    /** How loud {@code stem} is in {@code state}: 0 where it is off. */
    float gainOf(String stem, MusicState state) {
        return this.mixOf(state).levels().stream().filter(level -> level.stem().equals(stem)).map(Level::gain).findFirst().orElse(0f);
    }

    /** The gains of {@code stem} in the order of {@link MusicState}. */
    float[] gainsOf(String stem) {
        float[] gains = new float[MusicState.values().length];
        Arrays.stream(MusicState.values()).forEach(state -> gains[state.ordinal()] = this.gainOf(stem, state));
        return gains;
    }

    private Mix mixOf(MusicState state) {
        return this.mixes.getOrDefault(state, OFF);
    }
}
