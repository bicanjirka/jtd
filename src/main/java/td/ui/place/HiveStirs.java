package td.ui.place;

import td.board.GroundStir;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;
import td.ui.render.PlaceStage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Names what stirs on the hive's place between waves, and what its ground changes as a round is over. */
final class HiveStirs {

    /** In seconds of the wall clock: how long a beginning is told. */
    private static final double BEGINS = 0.15;
    /** The same on the game's own clock, of which a fast game lets much go by from frame to frame. */
    private static final double TOLD = 1;
    /** What stirs fainter than this as it begins is not heard. */
    private static final double SEEN = 0.6;
    /** In seconds after a round: when the ground that opens a road has come to most of the board, and the round's own signal is past. */
    private static final double ROAD_OPENS = 1.6;
    /** In how many stretches the mill creaks once, and how far into one. */
    private static final int CREAKS_EVERY = 3;
    private static final double CREAKS = 2.6;

    private HiveStirs() {
    }

    /**
     * What stirs in {@code place}, {@code sinceOver} seconds after the last round, on a board of cells {@code scale} pixels wide;
     * {@code change} is what the ground's stage changed, if a sound tells it.
     */
    static List<GroundStir> of(PlaceDraw place, Optional<GroundStir> change, double sinceOver, int scale) {
        if (place.scene().isPresent() && place.scene().get().turnsRoads(place.stage()) && place.scene().get().seconds() < TurnTimes.AMBER_OPENS + TOLD) {
            return turning(place.scene().get(), place.stage(), scale);
        }
        List<GroundStir> stirs = new ArrayList<>(1);
        if (change.isPresent() && isTold(sinceOver - ROAD_OPENS)) {
            stirs.add(change.get());
        }
        if (place.loudness() >= SEEN) {
            living(stirs, place, scale);
        }
        return stirs;
    }

    private static List<GroundStir> turning(PlaceScene scene, PlaceStage stage, int scale) {
        double seconds = scene.seconds();
        List<GroundStir> stirs = new ArrayList<>(3);
        if (seconds < TurnTimes.AMBER_OPENS) {
            stirs.add(GroundStir.goesOn(GroundStir.Kind.TURN));
        } else {
            stirs.add(at(GroundStir.Kind.AMBER_OPENS, stage.past(), stage, LandmarkKind.CHAMBER, scale));
        }
        if (isTold(seconds - TurnTimes.GATE_SHUTS)) {
            stirs.add(at(GroundStir.Kind.GATE_SHUTS, stage.past(), stage, LandmarkKind.CITY, scale));
        }
        if (isTold(seconds - TurnTimes.BARS_BREAK)) {
            stirs.add(at(GroundStir.Kind.BARS_BREAK, stage.past(), stage, LandmarkKind.BARRICADE, scale));
        }
        return stirs;
    }

    private static void living(List<GroundStir> stirs, PlaceDraw place, int scale) {
        PlaceStage stage = place.stage();
        int stretch = HiveTimes.stretch(place.seconds());
        boolean begins = begins(HiveTimes.since(place.seconds()));
        if (HiveMap.swarms(stage)) {
            if (begins && HiveTimes.isGust(stretch)) {
                stirs.add(GroundStir.begins(GroundStir.Kind.GUST, stretch));
            }
        } else if (begins && HiveTimes.isFish(stretch)) {
            stirs.add(at(GroundStir.Kind.FISH, stretch, stage, LandmarkKind.POND, scale));
        } else if (begins) {
            List<Landmark> houses = all(stage, LandmarkKind.HOUSE);
            if (!houses.isEmpty()) {
                stirs.add(at(GroundStir.Kind.DOOR, stretch, houses.get(HiveTimes.chosen(stretch, houses.size())), scale));
            }
        } else if (Math.floorMod(stretch, CREAKS_EVERY) == 1 && begins(HiveTimes.into(place.seconds()) - CREAKS)) {
            stirs.add(at(GroundStir.Kind.MILL, stretch, stage, LandmarkKind.MILL, scale));
        }
    }

    /**
     * What the ground of {@code now} changes of that of {@code before}, the round before it: which way in it opens, or that the
     * village's hive begins to stir; empty where it is neither, and where the place turns over.
     */
    static Optional<GroundStir> changeTo(PlaceStage now, PlaceStage before, int scale) {
        if (now.act() != before.act()) {
            return Optional.empty();
        }
        if (now.open() == before.open()) {
            return HiveMap.swarms(now) && now.rounds() - now.past() == BroodLife.NEARING + 1
                    ? Optional.of(at(GroundStir.Kind.HIVE_STIRS, now.past(), now, LandmarkKind.VILLAGE_HIVE, scale)) : Optional.empty();
        }
        HiveRoads was = new HiveRoads(before, scale);
        HiveRoads is = new HiveRoads(now, scale);
        for (Landmark bar : now.landmarks()) {
            Optional<GroundStir.Kind> kind = opening(bar.kind());
            if (kind.isPresent() && was.isClosedAt(bar) && !is.isClosedAt(bar)) {
                return Optional.of(at(kind.get(), now.past(), bar, scale));
            }
        }
        return Optional.empty();
    }

    /** What is told as a road opens that {@code bar} barred; empty for what bars none, and for what the turn breaks. */
    private static Optional<GroundStir.Kind> opening(LandmarkKind bar) {
        return switch (bar) {
            case CART, RUBBLE -> Optional.of(GroundStir.Kind.ROAD_OPENS);
            case WAX -> Optional.of(GroundStir.Kind.WAX_BREAKS);
            case HURDLE -> Optional.of(GroundStir.Kind.HIVE_TEARS);
            case CITY, CHAMBER, POND, RIVER, VILLAGE_HIVE, HOUSE, MILL, PEAK, TREE, BRIDGE, BARRICADE -> Optional.empty();
        };
    }

    private static boolean begins(double since) {
        return since >= 0 && since <= BEGINS;
    }

    private static boolean isTold(double since) {
        return since >= 0 && since <= TOLD;
    }

    /** At the first {@code kind} the place has, or everywhere on one that has none. */
    private static GroundStir at(GroundStir.Kind stir, long number, PlaceStage stage, LandmarkKind kind, int scale) {
        List<Landmark> all = all(stage, kind);
        return all.isEmpty() ? GroundStir.begins(stir, number) : at(stir, number, all.getFirst(), scale);
    }

    private static GroundStir at(GroundStir.Kind stir, long number, Landmark at, int scale) {
        Vec2 middle = HiveMap.middle(at);
        return GroundStir.beginsAt(stir, number, middle.x() * scale);
    }

    private static List<Landmark> all(PlaceStage stage, LandmarkKind kind) {
        List<Landmark> all = new ArrayList<>();
        for (Landmark at : stage.landmarks()) {
            if (at.kind() == kind) {
                all.add(at);
            }
        }
        return all;
    }
}
