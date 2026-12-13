package td.enemy;

import td.path.ArcLengthPath;
import td.path.Point;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Has its mob wind itself forward, as phase {@code inPhase} of its fight begins, to the first of {@code places} still
 * ahead of it on its lane, and stand there at once, free of whatever stopped it, until a later phase begins; with none
 * ahead it stands where it is. Until it has stood, its health goes no lower than just above {@code floorShare} of its
 * full health, so the phase that health begins cannot come before it stands.
 *
 * @param places cells on or beside its lane
 */
public record StandRule(int inPhase, List<Point> places, float floorShare) implements EnemyMechanic {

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

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.STAND, TermText.of("as phase " + (this.inPhase + 1)
                + " of its fight begins, winds itself forward to the next of " + this.places.size() + " places along its lane and"
                + " stands there at once, whatever holds it, until phase " + (this.inPhase + 2) + "; until it has stood, its health goes no"
                + " lower than " + TermNumbers.percent(this.floorShare))));
    }

    private static MobStand.Place placeOn(ArcLengthPath lane, Point place, int scale) {
        return new MobStand.Place(place, lane.nearest(place.centre(scale).x(), place.centre(scale).y()).along());
    }
}
