package td.enemy;

import td.effect.EffectKind;
import td.path.ArcLengthPath;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Stops its enemy where another lane crosses its own, as its {@code stops} say, and holds it there with its door open
 * for the whole stand: it comes with the place, not as a cast, so nothing that holds or silences it ends the stand,
 * spends the crossing or keeps away the squad the crossing brings. While it stands open, what hurts it is carried off
 * the body that takes its place, as a share of full health for a share, and each enemy that comes near the crossing
 * gains a shield, once a stop, as its {@code plating} says, but none while a Silence is on it.
 * <p>
 * Once its fight comes to phase {@code emptiedIn} it is emptied: it stops no more, and falls at the next crossing it
 * reaches, or at once past the last, a kill as any other, since the towers emptied it.
 *
 * @param floorShare the least share of its health the body taking its place keeps, whatever was carried
 */
public record CrossingStopRule(Stops stops, int emptiedIn, Plating plating, float floorShare) implements EnemyMechanic {

    public CrossingStopRule {
        if (emptiedIn < 1 || floorShare <= 0f || floorShare > 1f) {
            throw new IllegalArgumentException("A stop is emptied in a phase after the first and leaves its heir some health: "
                    + emptiedIn + ", " + floorShare);
        }
    }

    /**
     * It stops from crossing {@code first} on, the first being 0, for {@code standTicks} at each; the n-th stop it makes
     * brings the n-th of {@code squads}, if there is one.
     */
    public record Stops(int first, int standTicks, List<StopSquad> squads) {

        public Stops {
            if (first < 0 || standTicks < 1) {
                throw new IllegalArgumentException("A stop begins at a crossing and lasts: " + first + ", " + standTicks);
            }
            squads = List.copyOf(squads);
        }

        /** Stops that bring no squad. */
        public Stops(int first, int standTicks) {
            this(first, standTicks, List.of());
        }

        /** What the stop at crossing {@code station} brings; empty for one before the first stop or past the plan. */
        public Optional<StopSquad> planAt(int station) {
            int stop = station - this.first;
            return stop >= 0 && stop < this.squads.size() ? Optional.of(this.squads.get(stop)) : Optional.empty();
        }
    }

    /** The squad a stop brings onto the lane that crosses there, and where on that lane it comes from. */
    public record StopSquad(SquadAction squad, From from) {
    }

    /** Where on the crossing lane a stop's squad comes from. */
    public enum From {
        /** From where the lane begins, running with it down through the crossing. */
        START("from where that lane begins"),
        /** Out of the open door, in turn with the lane and against it. */
        DOOR("out of its door, both ways along that lane"),
        /** From where the lane ends, running against it up through the crossing. */
        END("from where that lane ends, against it");

        private final String told;

        From(String told) {
            this.told = told;
        }
    }

    /** Each enemy that comes within {@code reachCells} of an open stop gains a shield of {@code shieldShare} of its own full health. */
    public record Plating(float reachCells, float shieldShare) {

        public Plating {
            if (reachCells <= 0f || shieldShare <= 0f) {
                throw new IllegalArgumentException("A stop plates within a reach, with something: " + reachCells + ", " + shieldShare);
            }
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        List<CrossingStation> stations = CrossingStation.along(level, pathIndex);
        List<ArcLengthPath> crossing = stations.stream()
                .map(station -> level.laneAt(station.lane()).course().orElseThrow()).toList();
        return new MobCrossingStops(this, stations, crossing);
    }

    @Override
    public List<String> brings() {
        return this.stops.squads().stream().map(squad -> squad.squad().definitionId()).distinct().toList();
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.OPEN_FURNACE, TermText.of("stands open for "
                + TermNumbers.seconds((float) this.stops.standTicks() / TickRate.TICKS_PER_SECOND) + " where another lane crosses its own, from crossing "
                + (this.stops.first() + 1) + " on, and nothing holds it shut or keeps its squads away" + this.squadsTold()
                + "; what hurts it then is carried into what it holds, which keeps at least " + TermNumbers.percent(this.floorShare)
                + " of its health, and each enemy that runs past gains a ").plus(EffectKind.SHIELD).plus(" of "
                + TermNumbers.percent(this.plating.shieldShare()) + " of its own full health, until broken, but none while a ")
                .plus(EffectKind.SILENCED).plus(" is on it; from phase " + (this.emptiedIn + 1)
                + " on it stops no more, and falls at the next crossing it comes to")));
    }

    /** Each stop's squad in turn, as {@code ": at stop 1, 5 Soldiers from where that lane begins, ..."}. */
    private String squadsTold() {
        List<StopSquad> squads = this.stops.squads();
        return squads.isEmpty() ? "" : ": " + IntStream.range(0, squads.size())
                .mapToObj(i -> "at stop " + (i + 1) + ", " + squads.get(i).squad().members() + " "
                        + squads.get(i).squad().rank().title() + "s " + squads.get(i).from().told)
                .collect(Collectors.joining(", "));
    }
}
