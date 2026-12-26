package td.sound.mix;

import td.board.GroundMotif;
import td.sound.mix.MusicSet.Stem;
import td.sound.scene.FightVoice;
import td.util.GameStartupException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static td.sound.mix.MusicSet.in;
import static td.sound.mix.MusicSet.stem;

/** The table of which music a place has, by the ground it lies on; the menu lies on none. One without a row has none. */
public final class MusicSets {

    /** How long a level's music takes to come near, and to step back, in seconds. */
    private static final double COMES_NEAR = 4;
    private static final double STEPS_BACK = 1;
    /** How far back it stands in a wave, in decibels. */
    private static final double FAR_BACK = -18;

    /** How long the menu's theme takes to be back where it was about to be left, and to go where nothing follows it, in seconds. */
    private static final double THEME_RETURNS = 1;
    private static final double THEME_FADES = 2;
    /** How long it goes on under its way out, in seconds. */
    private static final double THEME_GIVES_WAY = 0.35;

    /** How long each change of the fight's music takes, in seconds: those within it are all but cuts. */
    private static final double BEGINS = 0.01;
    private static final double FALLS_STILL = 0.15;
    private static final double COUNTS = 0.5;
    private static final double TURNS = 0.05;
    /** As long as the game stands still for his fall. */
    private static final double KEEPER_FADES = 3.6;
    /** How far back the voice of the one that stands is while the time runs, in decibels. */
    private static final double UNDER_THE_COUNT = -12;

    /** How long the Monolith's music leads in, and over to each phase, in beats. */
    private static final int MONOLITH_LEADS = 16;

    private static final String KEEPER = "mus.keeper";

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

        /** How many bars a fight here is led in for; 0 where no set has an intro. */
        int introBars() {
            return this.sets.stream().mapToInt(MusicSet::introBars).max().orElse(0);
        }

        /** How many bars a fight here leads over for as it grows harder; 0 where it goes there at once. */
        int turnBars() {
            return this.sets.stream().mapToInt(MusicSet::turnBars).max().orElse(0);
        }

        /** How many bars the way out of this place lasts; 0 where no set has one. */
        int outBars() {
            return this.sets.stream().mapToInt(MusicSet::outBars).max().orElse(0);
        }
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
                row(GroundMotif.NONE, theme()),
                row(GroundMotif.RAIN,
                        betweenWaves("mus.ridge", 4),
                        twins()),
                row(GroundMotif.DUNES, betweenWaves("mus.hour", 4), keeper(), keepersLast()),
                row(GroundMotif.FISSURES, betweenWaves("mus.rift", 1), monolith()));
    }

    /** The menu's. A bar of it is one beat here, for it is left on the next one whenever a level is chosen. */
    private static MusicSet theme() {
        return MusicSet.of("mus.menu.theme", 105, 1,
                in(MusicState.CALM, THEME_RETURNS, stem("bed", 0)),
                in(MusicState.SILENT, THEME_FADES))
                .withWayOut(4, THEME_GIVES_WAY, Stem.onceIntoTheNext("out.bed").at(0));
    }

    /**
     * A level's own: near while the player builds, and far back in a wave.
     *
     * @param beatsABar on how many beats its boss's fight waits at most to begin
     */
    private static MusicSet betweenWaves(String name, int beatsABar) {
        return MusicSet.of(name, 60, beatsABar,
                in(MusicState.CALM, COMES_NEAR, stem("bed", 0)),
                in(MusicState.BACK, STEPS_BACK, stem("bed", FAR_BACK)));
    }

    private static MusicSet twins() {
        Stem thunder = Stem.partOf(FightVoice.FIRST, "thunder");
        Stem lightning = Stem.partOf(FightVoice.SECOND, "lightning");
        return MusicSet.of("mus.twins", 120, 4,
                in(MusicState.STANDS, BEGINS, stem("base", 0), thunder.at(0), lightning.at(0)),
                in(MusicState.HELD, FALLS_STILL, stem("hold", 0)),
                in(MusicState.COUNTS, COUNTS, stem("hold", 0), thunder.at(UNDER_THE_COUNT), lightning.at(UNDER_THE_COUNT)),
                in(MusicState.HARDER, TURNS, stem("base", 0), stem("fury", 0), thunder.at(0), lightning.at(0)),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withIntro(4, BEGINS, Stem.once("intro").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** Until his glass turns: his walk, and his stand, which goes on where the walk was. */
    private static MusicSet keeper() {
        return MusicSet.of(KEEPER, 80, 4,
                in(MusicState.STANDS, BEGINS, stem("walk", 0)),
                in(MusicState.HARDER, BEGINS, stem("stand", 0)),
                in(MusicState.HARDEST, BEGINS))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** A set of its own, so that it begins at its beginning. */
    private static MusicSet keepersLast() {
        return MusicSet.of(KEEPER, 80, 4,
                in(MusicState.HARDEST, BEGINS, stem("turned", 0)),
                in(MusicState.FIGHT_OVER, KEEPER_FADES))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** A bar of it is one beat here, so that a phase begins on the next one after the blow that opened it. */
    private static MusicSet monolith() {
        return MusicSet.of("mus.monolith", 150, 1,
                in(MusicState.STANDS, BEGINS, stem("whole", 0)),
                in(MusicState.HARDER, BEGINS, stem("broken", 0)),
                in(MusicState.HARDEST, BEGINS, stem("open", 0)),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withIntro(MONOLITH_LEADS, BEGINS, Stem.once("intro").at(0))
                .withTurns(MONOLITH_LEADS, TURNS, Stem.once("breaks").at(0), Stem.once("opens").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** What the files of every stem are named, of all places. */
    public List<String> files() {
        return this.rows.values().stream().flatMap(List::stream).flatMap(set -> set.stems().stream().map(set::fileOf)).toList();
    }

    /** The rows, in the order of the grounds. */
    List<Row> rows() {
        return this.rows.entrySet().stream().map(row -> new Row(row.getKey(), row.getValue())).toList();
    }
}
