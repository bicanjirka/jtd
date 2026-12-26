package td.sound.mix;

import td.board.GroundMotif;
import td.sound.scene.Ending;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.Situation;
import td.sound.scene.WaveStage;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Says which state the music goes to and when, from the state it is in, where the game stands and how long it has been
 * calm. It keeps nothing and knows no audio.
 */
final class MusicDirector {

    /** How long after a wave the music stays back, in frames: it does not come and go between waves sent one after the other. */
    static final int CALM_AFTER = Sample.framesIn(3);

    private static final Predicate<Fight> IS_OVER = fight -> fight.stage() == FightStage.OVER;
    private static final Change SILENCE = Change.atOnce(MusicState.SILENT);
    private static final Change FIGHT_OVER = Change.atOnce(MusicState.FIGHT_OVER);
    private static final List<Row> NO_MUSIC = List.of(new Row((_, _, _) -> true, SILENCE));
    private static final Change CALM = Change.atOnce(MusicState.CALM);

    /** What is done at each place that has music; at any other it is silent. Made once, for a block makes nothing. */
    private final Map<GroundMotif, List<Row>> tables = new EnumMap<>(GroundMotif.class);

    MusicDirector(MusicSets sets) {
        for (MusicSets.Row place : sets.rows()) {
            this.tables.put(place.place(), table(place.introBars()));
        }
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
        List<Row> table = this.tables.getOrDefault(now.place(), NO_MUSIC);
        for (int i = 0; i < table.size(); i++) {
            Row row = table.get(i);
            if (row.when().holds(last, now, sinceWave)) {
                return row.change();
            }
        }
        return CALM;
    }

    /**
     * The table where a fight is led in for {@code introBars}. The first that holds is taken; where none does, it is calm.
     * Where a fight stands decides, and not what it came by: only one that has just begun is led in.
     */
    private static List<Row> table(int introBars) {
        return List.of(
                new Row((last, now, _) -> isWonByFight(last, now), FIGHT_OVER),
                new Row((_, now, _) -> now.ending() != Ending.NONE, SILENCE),
                inFight(IS_OVER, FIGHT_OVER),
                inFight(fight -> fight.stage() == FightStage.HELD, Change.atOnce(MusicState.HELD)),
                inFight(fight -> fight.stage() == FightStage.COUNTS, Change.atOnce(MusicState.COUNTS)),
                inFight(fight -> fight.force() > 1, Change.atOnce(MusicState.HARDEST)),
                inFight(fight -> fight.force() > 0, Change.atOnce(MusicState.HARDER)),
                intoFight(MusicDirector::isOfLevel, Change.atBar(MusicState.INTRO, 1)),
                intoFight(last -> last == MusicState.SILENT, Change.atOnce(MusicState.INTRO)),
                intoFight(last -> last == MusicState.INTRO, Change.atBar(MusicState.STANDS, introBars)),
                inFight(_ -> true, Change.atOnce(MusicState.STANDS)),
                new Row((_, now, sinceWave) -> now.wave() == WaveStage.RUNNING || sinceWave < CALM_AFTER, Change.atOnce(MusicState.BACK)));
    }

    /** The row for a fight that is as {@code as} asks. */
    private static Row inFight(Predicate<Fight> as, Change change) {
        return new Row((_, now, _) -> now.fight().filter(as).isPresent(), change);
    }

    /** The row for any fight, while the music is in a state that is as {@code from} asks. */
    private static Row intoFight(Predicate<MusicState> from, Change change) {
        return new Row((last, now, _) -> now.fight().isPresent() && from.test(last), change);
    }

    /** Whether the fight's end, not told yet, is what won: both can come in one scene, and the fight's is told first. */
    private static boolean isWonByFight(MusicState last, Situation now) {
        return now.ending() == Ending.WON && last != MusicState.FIGHT_OVER && last != MusicState.SILENT
                && now.fight().filter(IS_OVER).isPresent();
    }

    private static boolean isOfLevel(MusicState state) {
        return state == MusicState.CALM || state == MusicState.BACK;
    }
}
