package td.sound.mix;

import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.sound.scene.WaveStage;

import java.util.List;

/**
 * Says which state the music goes to and when, from the state it is in, where the game stands and how long it has been
 * calm. It keeps nothing and knows no audio.
 */
final class MusicDirector {

    /** How long after a wave the music stays back, in frames: it does not come and go between waves sent one after the other. */
    static final int CALM_AFTER = Sample.framesIn(3);

    private static final Change SILENCE = Change.atOnce(MusicState.SILENT);
    private static final Change CALM = Change.atOnce(MusicState.CALM);

    /** The first that holds is taken; where none does, it is calm. */
    private static final List<Row> ROWS = List.of(
            new Row((last, now, _) -> now.fight().isPresent() && isOfLevel(last), Change.atBar(MusicState.INTRO, 1)),
            new Row((_, now, _) -> now.fight().isPresent(), Change.atOnce(MusicState.INTRO)),
            new Row((_, now, sinceWave) -> now.wave() == WaveStage.RUNNING || sinceWave < CALM_AFTER, Change.atOnce(MusicState.BACK)));

    private final MusicSets sets;

    MusicDirector(MusicSets sets) {
        this.sets = sets;
    }

    /**
     * What the music is to do.
     *
     * @param state the state to go to, or to stay in
     * @param bars  at which bar line from now on, the next being 1; 0 is at once
     */
    record Change(MusicState state, int bars) {

        static Change atOnce(MusicState state) {
            return new Change(state, 0);
        }

        static Change atBar(MusicState state, int bars) {
            return new Change(state, bars);
        }
    }

    /** A line of the table: what is done where {@code when} holds. */
    private record Row(Case when, Change change) {
    }

    @FunctionalInterface
    private interface Case {
        boolean holds(MusicState last, Situation now, int sinceWave);
    }

    /**
     * The change to make, asked anew at every block: one that waits for a bar line is off as soon as the answer is another.
     *
     * @param last      the state the music is in
     * @param sinceWave how many frames ago the last wave ended; {@link #CALM_AFTER} or more where there was none
     *                  since the music was last silent
     */
    Change next(MusicState last, Situation now, int sinceWave) {
        if (now.ending() != Ending.NONE || !this.sets.hasMusic(now.place())) {
            return SILENCE;
        }
        for (int i = 0; i < ROWS.size(); i++) {
            Row row = ROWS.get(i);
            if (row.when().holds(last, now, sinceWave)) {
                return row.change();
            }
        }
        return CALM;
    }

    private static boolean isOfLevel(MusicState state) {
        return state == MusicState.CALM || state == MusicState.BACK;
    }
}
