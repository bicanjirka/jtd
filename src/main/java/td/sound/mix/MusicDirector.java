package td.sound.mix;

import td.sound.scene.Ending;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.WaveStage;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Says which state the music goes to and when, from the state it is in and where the game stands. It keeps nothing and
 * knows no audio.
 */
final class MusicDirector {

    private static final Predicate<Fight> IS_OVER = fight -> fight.stage() == FightStage.OVER;
    private static final Change SILENCE = Change.atOnce(MusicState.SILENT);
    private static final Change FIGHT_OVER = Change.atOnce(MusicState.FIGHT_OVER);
    private static final List<Row> NO_MUSIC = List.of(new Row((_, _) -> true, SILENCE));
    private static final Change CALM = Change.atOnce(MusicState.CALM);
    private static final Change LEAVE = Change.atBar(MusicState.LEAVES, 1);

    /** What is done where no fight has music of its own. */
    private static final List<Row> OF_A_PLACE = List.of(new Row((_, now) -> now.ending() != Ending.NONE, SILENCE),
            new Row((_, now) -> now.wave() == WaveStage.RUNNING, Change.atOnce(MusicState.BACK)));

    /** The grounds that have music; at any other it is silent. */
    private final Set<SoundPlace> places = EnumSet.noneOf(SoundPlace.class);
    /** What is done in each fight that has music. Made once, for a block makes nothing. */
    private final Map<FightTheme, List<Row>> fights = new EnumMap<>(FightTheme.class);
    /** How the way out ends, of each place that has one. */
    private final Map<SoundPlace, Change> arrivals = new EnumMap<>(SoundPlace.class);

    MusicDirector(MusicSets sets) {
        for (MusicSets.Place place : sets.places()) {
            this.places.add(place.ground());
            if (place.own().outBars() > 0) {
                this.arrivals.put(place.ground(), Change.atBar(MusicState.CALM, place.own().outBars()));
            }
        }
        for (MusicSets.Battle fight : sets.fights()) {
            this.fights.put(fight.theme(), table(fight.introBars(), fight.turnBars()));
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
        boolean holds(MusicState last, Situation now);
    }

    /**
     * The change to make, asked anew at every block: one that waits for a bar line is off as soon as the answer is another.
     *
     * @param last the state the music is in
     */
    Change next(MusicState last, Situation now) {
        List<Row> table = this.tableFor(now);
        for (int i = 0; i < table.size(); i++) {
            Row row = table.get(i);
            if (row.when().holds(last, now)) {
                return row.change();
            }
        }
        return CALM;
    }

    private List<Row> tableFor(Situation now) {
        if (now.fight().isPresent() && this.fights.containsKey(now.fight().get().theme())) {
            return this.fights.get(now.fight().get().theme());
        }
        return this.places.contains(now.place()) ? OF_A_PLACE : NO_MUSIC;
    }

    /** Whether {@code fight} has music of its own; the place's goes on through one that has none. */
    boolean hasMusic(FightTheme fight) {
        return this.fights.containsKey(fight);
    }

    /** Whether the music of {@code from} leads over to that of {@code to}: it has a way out, and there is some to come to. */
    boolean leadsOver(SoundPlace from, SoundPlace to) {
        return from != to && this.arrivals.containsKey(from) && this.places.contains(to);
    }

    /**
     * The change to make instead while the music is still that of {@code from}, which the game has left for a place it
     * {@link #leadsOver} to. The first is into the way out, the second is the arrival.
     */
    Change wayOut(MusicState last, SoundPlace from) {
        return last == MusicState.LEAVES ? this.arrivals.get(from) : LEAVE;
    }

    /**
     * The table of a fight that is led in for {@code introBars}, and leads over for {@code turnBars} as it grows harder. The first
     * that holds is taken. Where a fight stands decides, and not what it came by: only one that has just begun is led in.
     */
    private static List<Row> table(int introBars, int turnBars) {
        return Stream.of(
                List.of(new Row((last, now) -> isWonByFight(last, now), FIGHT_OVER),
                        new Row((_, now) -> now.ending() != Ending.NONE, SILENCE),
                        inFight(IS_OVER, FIGHT_OVER),
                        inFight(fight -> fight.stage() == FightStage.HELD, Change.atOnce(MusicState.HELD)),
                        inFight(fight -> fight.stage() == FightStage.COUNTS, Change.atOnce(MusicState.COUNTS)),
                        inFight(fight -> fight.stage() == FightStage.WITHDRAWN, Change.atBar(MusicState.WITHDRAWN, 1))),
                harder(fight -> fight.force() > 1, turnBars, MusicState.TURNS_HARDEST, MusicState.HARDEST),
                harder(fight -> fight.force() > 0, turnBars, MusicState.TURNS_HARDER, MusicState.HARDER),
                List.of(intoFight(MusicDirector::isOfLevel, Change.atBar(MusicState.INTRO, 1)),
                        intoFight(last -> last == MusicState.SILENT, Change.atOnce(MusicState.INTRO)),
                        intoFight(last -> last == MusicState.INTRO, Change.atBar(MusicState.STANDS, introBars)),
                        intoFight(last -> last == MusicState.WITHDRAWN, Change.atBar(MusicState.STANDS, 1)),
                        inFight(_ -> true, Change.atOnce(MusicState.STANDS))))
                .flatMap(List::stream).toList();
    }

    /** The rows for a fight that is as hard as {@code as} asks: to {@code there}, by {@code turns} where the fight leads over. */
    private static List<Row> harder(Predicate<Fight> as, int turnBars, MusicState turns, MusicState there) {
        if (turnBars == 0) {
            return List.of(inFight(as, Change.atOnce(there)));
        }
        return List.of(
                inFight(last -> last == there, as, Change.atOnce(there)),
                inFight(last -> last == turns, as, Change.atBar(there, turnBars)),
                inFight(last -> isOfLevel(last) || last == MusicState.SILENT, as, Change.atOnce(turns)),
                inFight(as, Change.atBar(turns, 1)));
    }

    /** The row for a fight that is as {@code as} asks. */
    private static Row inFight(Predicate<Fight> as, Change change) {
        return inFight(_ -> true, as, change);
    }

    /** The same, while the music is in a state that is as {@code from} asks. */
    private static Row inFight(Predicate<MusicState> from, Predicate<Fight> as, Change change) {
        return new Row((last, now) -> from.test(last) && now.fight().filter(as).isPresent(), change);
    }

    /** The row for any fight, while the music is in a state that is as {@code from} asks. */
    private static Row intoFight(Predicate<MusicState> from, Change change) {
        return inFight(from, _ -> true, change);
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
