package td.sound.mix;

import td.sound.mix.MusicSet.Stem;
import td.sound.scene.FightTheme;
import td.sound.scene.FightVoice;
import td.sound.scene.SoundPlace;
import td.util.GameStartupException;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static td.sound.mix.MusicSet.in;
import static td.sound.mix.MusicSet.stem;

/**
 * The tables of which music is played: a place's own by the ground it lies on, the menu lying on none, and a boss's by whose
 * fight it is, wherever that is fought. What is in neither has none.
 */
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
    /** How much louder than it was made it leads over, alone while the game stands still, in decibels. */
    private static final double LEADS_OVER = 3;

    /** How long the Haunting's music leads in, and over to each phase, in beats. */
    private static final int HAUNTING_LEADS = 16;
    private static final int HAUNTING_TURNS = 8;
    private static final String KEEPER = "mus.keeper";

    /** How long the Grandmaster's music leads in, and over to each phase, in quarters of a beat: the latter as long as the game stands still. */
    private static final int GRANDMASTER_LEADS = 64;
    private static final int GRANDMASTER_TURNS = 16;
    /** How much louder than it was made the last of the Knights is that he sends, whose track lies among those of the others, in decibels. */
    private static final double OVER_THE_CROWD = 3;

    /** How long the Caldera's music leads in, and over as it erupts, in beats. */
    private static final int CALDERA_LEADS = 16;
    private static final int CALDERA_TURNS = 8;
    /** How long its one layer takes to come out into the open, or to be shut in again. */
    private static final double CRUST_MOVES = 0.05;
    /** Long enough for the kick on the beat it leaves to ring out, which would be a bare tick else. */
    private static final double LAST_KICK_RINGS = 0.15;
    private static final String CALDERA = "mus.caldera";

    /** How long the Warden's music leads in, and over to her frenzy, in beats: the latter ends as the game goes on. */
    private static final int WARDEN_LEADS = 16;
    private static final int WARDEN_TURNS = 6;
    /** A kick lies on the first sample of each of her walks and of her frenzy, which a longer one would dull. */
    private static final double ON_A_KICK = 0.001;
    private static final String WARDEN = "mus.warden";

    private final List<Place> places;
    private final List<Battle> fights;

    private MusicSets(List<Place> places, List<Battle> fights) {
        this.places = List.copyOf(places);
        this.fights = List.copyOf(fights);
    }

    /**
     * The music of one place.
     *
     * @param foughtHere whose fights are loaded as the place is entered, not first as they begin
     */
    record Place(SoundPlace ground, MusicSet own, List<FightTheme> foughtHere) {
    }

    /**
     * The music of one boss's fight.
     *
     * @param sets in the order they are loaded
     */
    record Battle(FightTheme theme, List<MusicSet> sets) {

        /** How many bars it is led in for; 0 where no set has an intro. */
        int introBars() {
            return this.sets.stream().mapToInt(MusicSet::introBars).max().orElse(0);
        }

        /** How many bars it leads over for as it grows harder; 0 where it goes there at once. */
        int turnBars() {
            return this.sets.stream().mapToInt(MusicSet::turnBars).max().orElse(0);
        }
    }

    /** The tables of {@code places} and {@code fights}: a ground and a theme at most once, and no place names a fight without music. */
    static MusicSets of(List<Place> places, List<Battle> fights) {
        List<FightTheme> themes = fights.stream().map(Battle::theme).toList();
        if (places.stream().map(Place::ground).distinct().count() < places.size() || Set.copyOf(themes).size() < themes.size()) {
            throw new GameStartupException("Two rows of music for one ground or one fight");
        }
        places.stream().filter(place -> !themes.containsAll(place.foughtHere())).findFirst().ifPresent(place -> {
            throw new GameStartupException("No music for a fight of the ground " + place.ground());
        });
        return new MusicSets(places, fights);
    }

    static Place place(SoundPlace ground, MusicSet own, FightTheme... foughtHere) {
        return new Place(ground, own, List.of(foughtHere));
    }

    static Battle fight(FightTheme theme, MusicSet... sets) {
        return new Battle(theme, List.of(sets));
    }

    /** What the game plays. */
    public static MusicSets inGame() {
        return of(
                List.of(place(SoundPlace.MENU, theme()),
                        place(SoundPlace.STORM, betweenWaves("mus.ridge", 4), FightTheme.TWINS),
                        place(SoundPlace.HOUR, betweenWaves("mus.hour", 4), FightTheme.KEEPER),
                        place(SoundPlace.RIFT, betweenWaves("mus.rift", 1), FightTheme.MONOLITH, FightTheme.HAUNTING),
                        place(SoundPlace.SIEGE, betweenWaves("mus.siege", 1), FightTheme.GRANDMASTER),
                        place(SoundPlace.SWARM, betweenWaves("mus.swarm", 4), FightTheme.WARDEN)),
                List.of(fight(FightTheme.TWINS, twins()),
                        fight(FightTheme.KEEPER, keeper(), keepersLast()),
                        fight(FightTheme.MONOLITH, monolith()),
                        fight(FightTheme.HAUNTING, haunting()),
                        fight(FightTheme.GRANDMASTER, grandmaster()),
                        fight(FightTheme.CALDERA, caldera(), calderasLast()),
                        fight(FightTheme.WARDEN, warden(), wardensSeal())));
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
                .withTurns(MONOLITH_LEADS, TURNS, Stem.once("breaks").at(LEADS_OVER), Stem.once("opens").at(LEADS_OVER))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** A bar of it is one beat here too. It has nothing for its unseen stretches: the mix takes it far off then. */
    private static MusicSet haunting() {
        return MusicSet.of("mus.haunting", 100, 1,
                in(MusicState.STANDS, BEGINS, stem("veil", 0)),
                in(MusicState.HARDER, BEGINS, stem("many", 0)),
                in(MusicState.HARDEST, BEGINS, stem("hood", 0)),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withIntro(HAUNTING_LEADS, BEGINS, Stem.once("intro").at(0))
                .withTurns(HAUNTING_TURNS, TURNS, Stem.once("graves").at(0), Stem.once("wakes").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /**
     * A bar of it is a quarter of a beat here, so that he breaks out in it as he does on the board. A Knight is a track, heard
     * while he lives, and each goes round in a length of its own; the Grandmaster is not heard while he is off the board, and
     * has another tune once he was, as in his last phase.
     */
    private static MusicSet grandmaster() {
        Stem last = Stem.partOf(FightVoice.FIRST, "run1");
        Stem second = Stem.partOf(FightVoice.SECOND, "run2");
        Stem third = Stem.partOf(FightVoice.THIRD, "run3");
        return MusicSet.of("mus.grandmaster", 400, 1,
                in(MusicState.STANDS, BEGINS, stem("guarded", 0),
                        Stem.partOf(FightVoice.FIRST, "guard1").at(0), Stem.partOf(FightVoice.SECOND, "guard2").at(0),
                        Stem.partOf(FightVoice.THIRD, "guard3").at(0), Stem.partOf(FightVoice.FOURTH, "guard4").at(0)),
                in(MusicState.HARDER, BEGINS, stem("hunted", 0), Stem.partOf(FightVoice.FIRST, "hunt").at(0),
                        Stem.partOf(FightVoice.LEADER, "bare").at(0), Stem.partOf(FightVoice.LEADER_CHANGED, "learned").at(0),
                        last.at(0), second.at(0), third.at(0)),
                in(MusicState.HARDEST, BEGINS, stem("last", 0), Stem.partOf(FightVoice.LEADER_CHANGED, "king").at(0),
                        last.at(0), second.at(0), third.at(0),
                        Stem.partOf(FightVoice.FOURTH, "run4").at(0), Stem.partOf(FightVoice.FIFTH, "run5").at(OVER_THE_CROWD)),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withIntro(GRANDMASTER_LEADS, BEGINS, Stem.once("intro").at(0))
                .withTurns(GRANDMASTER_TURNS, TURNS, Stem.once("breaks").at(0), Stem.once("gathers").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** Until it erupts. A bar of it is one beat here too, so that the eruption begins on one. */
    private static MusicSet caldera() {
        return MusicSet.of(CALDERA, 135, 1, crusted(MusicState.STANDS, "walks"))
                .withIntro(CALDERA_LEADS, BEGINS, Stem.once("intro").at(0))
                .withTurn(CALDERA_TURNS, LAST_KICK_RINGS, Stem.once("erupts").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** A set of its own, so that its first beat is as hard as the rest, while what erupted still rings out. */
    private static MusicSet calderasLast() {
        return MusicSet.of(CALDERA, 135, 1, crusted(MusicState.HARDER, "rages"),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** The mix of a phase: all of it, and its one layer that sounds from behind the crust or in the open. */
    private static MusicSet.Row crusted(MusicState state, String phase) {
        return in(state, CRUST_MOVES, stem(phase + ".base", 0), Stem.partOf(FightVoice.SHUT, phase + ".shut").at(0),
                Stem.partOf(FightVoice.OPEN, phase + ".open").at(0));
    }

    /** A bar of it is one beat here too, so that a seal begins and ends on one. Between her seals she walks to other music than before the first. */
    private static MusicSet warden() {
        return MusicSet.of(WARDEN, 168, 1,
                in(MusicState.STANDS, ON_A_KICK, Stem.partOf(FightVoice.LEADER, "walks").at(0), Stem.partOf(FightVoice.LEADER_CHANGED, "again").at(0)),
                in(MusicState.WITHDRAWN, TURNS),
                in(MusicState.HARDER, ON_A_KICK, stem("runs", 0)),
                in(MusicState.FIGHT_OVER, TURNS, Stem.onceToItsEnd("end").at(0)))
                .withIntro(WARDEN_LEADS, BEGINS, Stem.once("intro").at(0))
                .withTurn(WARDEN_TURNS, TURNS, Stem.once("breaks").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** A set of its own, so that each seal begins at its beginning. */
    private static MusicSet wardensSeal() {
        return MusicSet.of(WARDEN, 168, 1, in(MusicState.STANDS, TURNS), in(MusicState.TURNS_HARDER, TURNS), in(MusicState.FIGHT_OVER, TURNS),
                in(MusicState.WITHDRAWN, TURNS, stem("sealed", 0)))
                .withClock(MusicSet.Clock.OF_ITS_OWN);
    }

    /** What the files of every stem are named, of all places and fights. */
    public List<String> files() {
        return Stream.concat(this.places.stream().map(Place::own), this.fights.stream().flatMap(fight -> fight.sets().stream()))
                .flatMap(set -> set.stems().stream().map(set::fileOf)).toList();
    }

    List<Place> places() {
        return this.places;
    }

    List<Battle> fights() {
        return this.fights;
    }
}
