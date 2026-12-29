package td.ui.place;

import td.board.GroundStir;
import td.path.Vec2;
import td.ui.paint.RiftFall;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;

import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/** Names what stirs on a place's ground at a moment, by the same times it is painted by. */
final class PlaceStirs {

    /** The worm lies wholly under the sand before and after, in seconds of the hour that has run. */
    private static final double WORM_SHOWS = 0.9;
    /** A strike fainter than this as it begins is not heard, for nobody would see what cracked. */
    private static final double SEEN = 0.6;
    /** In seconds: how long a beginning is told, so that nothing is heard from its middle. */
    private static final double BEGINS = 0.15;

    private PlaceStirs() {
    }

    /**
     * What of {@code place}, one of {@code stages}, stirs now: only the tear, which opens as a rift has {@code taken} its boss for
     * some seconds, unless it is calm between two waves, for {@code calm} seconds since the last.
     */
    static List<GroundStir> of(PlaceDraw place, PlaceStages stages, int past, OptionalDouble taken, OptionalDouble calm) {
        return switch (place.stage().motif()) {
            case RAIN -> calm.isPresent() ? strikes(place, stages.width()) : List.of();
            case DUNES -> calm.isPresent() ? hours(place) : List.of();
            case FISSURES -> tears(place.stage(), taken);
            case COMB -> calm.isPresent() ? HiveStirs.of(place, stages.changeAt(past), calm.getAsDouble(), stages.scale()) : List.of();
            case NONE, PLATES, FLAGSTONES -> List.of();
        };
    }

    private static List<GroundStir> strikes(PlaceDraw place, double width) {
        int stretch = StormTimes.stretch(place.seconds());
        double since = StormTimes.since(stretch, place.seconds());
        if (since < 0 || since > BEGINS || place.loudness() < SEEN || !StormTimes.strikes(stretch, place.stage().grown())) {
            return List.of();
        }
        OptionalInt star = StormTimes.starStruck(stretch, place.stage());
        double x = star.isPresent() ? place.stage().marks().get(star.getAsInt()).x() : width * StormTimes.acrossSky(stretch);
        return List.of(GroundStir.beginsAt(GroundStir.Kind.STRIKE, stretch, x));
    }

    private static List<GroundStir> hours(PlaceDraw place) {
        if (place.life() == 0) {
            return List.of();
        }
        double turned = HourTimes.sinceTurn(place.seconds());
        if (turned >= 0) {
            return HourTimes.turned(place.seconds()) > 0
                    ? List.of(stir(GroundStir.Kind.HOUR_BACK, HourTimes.hour(place.seconds()), turned)) : List.of();
        }
        double ran = HourTimes.ran(place.seconds());
        return ran > WORM_SHOWS && ran < HourTimes.RUNS - WORM_SHOWS
                ? List.of(GroundStir.goesOn(GroundStir.Kind.WORM)) : List.of();
    }

    private static List<GroundStir> tears(PlaceStage stage, OptionalDouble taken) {
        if (taken.isEmpty() || RiftFall.sinceOpening(taken.getAsDouble()) < 0) {
            return List.of();
        }
        Vec2 at = stage.lanes().getFirst().points().getFirst();
        // Told by one number for as long as it opens, whatever stage the ground is in meanwhile.
        return List.of(GroundStir.beginsAt(GroundStir.Kind.TEAR, stage.rounds(), at.x()));
    }

    private static GroundStir stir(GroundStir.Kind kind, long number, double since) {
        return since <= BEGINS ? GroundStir.begins(kind, number) : GroundStir.goesOn(kind);
    }
}
