package td.sound.mix;

import td.board.GroundMotif;
import td.util.GameStartupException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static td.sound.mix.MusicSet.in;
import static td.sound.mix.MusicSet.stem;

/** The table of which music a place has, by the ground it lies on. One without a row has none. */
public final class MusicSets {

    /** How long a level's music takes to come near, and to step back, in seconds. */
    private static final double COMES_NEAR = 4;
    private static final double STEPS_BACK = 1;
    /** How far back it stands in a wave, in decibels. */
    private static final double FAR_BACK = -18;

    private final Map<GroundMotif, List<MusicSet>> rows;

    private MusicSets(Map<GroundMotif, List<MusicSet>> rows) {
        this.rows = rows;
    }

    /**
     * One line of the table.
     *
     * @param sets the level's own, then its boss's where that has one: they are loaded in this order
     */
    record Row(GroundMotif place, List<MusicSet> sets) {
    }

    /** The table of {@code rows}, one a place at most. */
    static MusicSets of(Row... rows) {
        Map<GroundMotif, List<MusicSet>> table = new EnumMap<>(GroundMotif.class);
        for (Row row : rows) {
            if (table.put(row.place(), row.sets()) != null) {
                throw new GameStartupException("Two rows of music for the ground " + row.place());
            }
        }
        return new MusicSets(table);
    }

    static Row row(GroundMotif place, MusicSet... sets) {
        return new Row(place, List.of(sets));
    }

    /** What the game plays. */
    public static MusicSets inGame() {
        return of(
                row(GroundMotif.RAIN,
                        MusicSet.of("mus.ridge", 60, 4,
                                in(MusicState.CALM, COMES_NEAR, stem("bed", 0)),
                                in(MusicState.BACK, STEPS_BACK, stem("bed", FAR_BACK)))));
    }

    /** What the files of every stem are named, of all places. */
    public List<String> files() {
        return this.rows.values().stream().flatMap(List::stream).flatMap(set -> set.stems().stream().map(set::fileOf)).toList();
    }

    /** The rows, in the order of the grounds. */
    List<Row> rows() {
        return this.rows.entrySet().stream().map(row -> new Row(row.getKey(), row.getValue())).toList();
    }

    boolean hasMusic(GroundMotif place) {
        return this.rows.containsKey(place);
    }
}
