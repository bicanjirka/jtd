package td.ui.place;

import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.util.List;

/** The strips feet have worn along the roads: broad and trodden where somebody comes by, thin and half grown over where nobody does. */
final class HiveStrips {

    private static final Color WORN = new Color(0x5C, 0x41, 0x25, 92);
    private static final Color CLOSED = new Color(0x55, 0x3D, 0x24, 60);
    private static final Color TUFT = new Color(0x34371D);
    private static final double WORN_WIDE = 0.68;
    private static final double CLOSED_WIDE = 0.6;
    /** In cells: how far apart grass grows along a closed road. */
    private static final double GROWTH = 0.5;

    private final HiveMap map;

    HiveStrips(HiveMap map) {
        this.map = map;
    }

    /** The strip along the open {@code road}, in cells. */
    static Shape worn(HiveRoads.Road road) {
        return SoftShapes.strip(List.of(road.bed()), WORN_WIDE);
    }

    void lay(LaidPieces relief) {
        HiveRoads roads = this.map.roads();
        Area worn = new Area(SoftShapes.strip(beds(roads.that(true)), WORN_WIDE));
        relief.lay(worn, WORN);
        List<HiveRoads.Road> closed = roads.that(false).stream().filter(road -> !this.isTakenBack(road)).toList();
        Area faint = new Area(SoftShapes.strip(beds(closed), CLOSED_WIDE));
        faint.subtract(worn);
        relief.lay(faint, CLOSED);
        closed.forEach(road -> growOver(relief, road));
        this.map.all(LandmarkKind.BARRICADE).stream().filter(roads::isClosedAt).forEach(track -> HiveWood.overgrow(relief, track));
    }

    /** Whether the forest has taken {@code road} back: it bears no strip. */
    private boolean isTakenBack(HiveRoads.Road road) {
        return this.map.all(LandmarkKind.BARRICADE).stream().anyMatch(road::runsOver);
    }

    /** Tufts of grass on {@code road}, on one side and the other of its middle in turn. */
    private static void growOver(LaidPieces relief, HiveRoads.Road road) {
        List<Vec2> line = road.line();
        int step = (int) Math.round(GROWTH / HiveRoads.STEP);
        for (int i = step / 2; i < line.size() - step / 2; i += step) {
            Vec2 at = line.get(i);
            double aside = (i / step % 2 == 0 ? 0.16 : -0.16) + 0.12 * (Noise.of(i, 691) - 0.5);
            boolean isAcross = Math.abs(line.get(i + 1).x() - at.x()) > Math.abs(line.get(i + 1).y() - at.y());
            SoftShapes.tuft(at.x() + (isAcross ? 0 : aside), at.y() + 0.1 + (isAcross ? aside : 0), 0.24 + 0.1 * Noise.of(i, 692))
                    .forEach(blade -> relief.lay(blade, TUFT));
        }
    }

    private static List<List<Vec2>> beds(List<HiveRoads.Road> roads) {
        return roads.stream().map(HiveRoads.Road::bed).toList();
    }
}
