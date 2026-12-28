package td.ui.place;

import java.awt.Shape;

/** The ground the roads run on: worn bare and firm where somebody comes by, broken up and half grown over where nobody does. */
final class HiveStrips {

    private final HiveMap map;

    HiveStrips(HiveMap map) {
        this.map = map;
    }

    /** The ground along the open {@code road} that light out of a gate lies on. */
    static Shape worn(HiveRoads.Road road) {
        return MainRoad.paved(road);
    }

    /** Lays all of them over what lies beside them, the closed ones first: an open one runs on over their ends. */
    void lay(LaidPieces relief) {
        HiveRoads roads = this.map.roads();
        roads.that(false).forEach(road -> new SideRoad(this.map, road).layClosed(relief));
        RoadLayers open = RoadLayers.empty();
        new MainRoad(this.map).lay(open);
        roads.that(true).stream().filter(road -> road != roads.main()).forEach(road -> new SideRoad(this.map, road).lay(open));
        open.onto(relief);
    }
}
