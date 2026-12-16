package td.enemy;

import td.path.ArcLengthPath;
import td.path.Point;
import td.path.Vec2;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Has its mob wind itself forward, as phase {@code inPhase} of its fight begins, to the first of {@code places} still
 * ahead of it on its lane, and stand there at once, free of whatever stopped it, until a later phase begins; with none
 * ahead it stands where it is. While it stands, a rewind another enemy casts turns its health back too, which no
 * Boss allows otherwise. Until it has stood, its health goes no lower than just above {@code floorShare} of its full
 * health, so the phase that health begins cannot come before it stands.
 *
 * @param places cells its lane runs through
 */
public record StandRule(int inPhase, List<Point> places, float floorShare) implements EnemyMechanic {

    /** How near a place's middle a lane passes, in cells, to run through it. */
    private static final double THROUGH_CELLS = 0.75;

    public StandRule {
        places = List.copyOf(places);
    }

    /** Each place where it lies along the lane, the nearest the lane's start first. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        int scale = level.board().scale();
        List<MobStand.Place> along = level.laneAt(pathIndex).course()
                .map(lane -> this.places.stream().map(place -> placeOn(lane, place, scale))
                        .sorted(Comparator.comparingDouble(MobStand.Place::distance)).toList())
                .orElse(List.of());
        return new MobStand(this, along);
    }

    /** How far along {@code lane} it passes {@code place}, on a board of {@code scale} pixels a cell; empty if it does not run through it. */
    static OptionalDouble passing(ArcLengthPath lane, Point place, int scale) {
        ArcLengthPath.Nearest nearest = nearest(lane, place, scale);
        return nearest.distance() <= THROUGH_CELLS * scale ? OptionalDouble.of(nearest.along()) : OptionalDouble.empty();
    }

    /** The first of its places that {@code lane} does not run through, where its mob would stand beside it. */
    public Optional<Point> placeOff(ArcLengthPath lane, int scale) {
        return this.places.stream().filter(place -> passing(lane, place, scale).isEmpty()).findFirst();
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.STAND, TermText.of("as phase " + (this.inPhase + 1)
                + " of its fight begins, winds itself forward to the next of " + this.places.size() + " places along its lane and"
                + " stands there at once, whatever holds it, until phase " + (this.inPhase + 2) + "; a Rewind of another enemy turns its"
                + " health back too while it stands, and until it has stood its health goes no lower than " + TermNumbers.percent(this.floorShare))));
    }

    private static MobStand.Place placeOn(ArcLengthPath lane, Point place, int scale) {
        return new MobStand.Place(place, nearest(lane, place, scale).along());
    }

    private static ArcLengthPath.Nearest nearest(ArcLengthPath lane, Point place, int scale) {
        Vec2 centre = place.centre(scale);
        return lane.nearest(centre.x(), centre.y());
    }
}
