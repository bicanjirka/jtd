package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.util.List;

/** What the work, the war and the flight have left on the open land round the village, on the meadow and on the city's road. */
final class LandTraces {

    private static final Color[] BLOOMS = {new Color(0x3C3512), new Color(0x382C2A), new Color(0x36321F)};

    private final HiveMap map;
    private final boolean lives;

    LandTraces(HiveMap map, boolean swarms) {
        this.map = map;
        this.lives = !swarms;
    }

    void lay(LaidPieces relief) {
        List<Landmark> peaks = this.map.all(LandmarkKind.PEAK).stream().filter(peak -> peak.y() >= 0).toList();
        for (int i = 0; i < peaks.size(); i++) {
            this.belowThePeak(relief, i, HiveMap.foot(peaks.get(i)));
        }
        new Fields(this.map, this.lives).lay(relief);
        if (!this.lives) {
            this.flight(relief);
        }
        this.map.all(LandmarkKind.VILLAGE_HIVE).forEach(hive -> this.meadow(relief, HiveMap.foot(hive)));
    }

    private void belowThePeak(LaidPieces relief, int peak, Vec2 foot) {
        if (peak == 0) {
            relief.lay(FieldThings.slab(0.34, 88), foot.x() + 2.15, foot.y() + 1.3);
            relief.lay(FieldThings.scree(5, 80), foot.x() + 1.45, foot.y() - 0.5);
            relief.lay(FieldThings.campsite(this.lives), foot.x() - 0.05, foot.y() + 1.55);
            relief.lay(WoodThings.boulder(0.2, false, 85), foot.x() + 1.25, foot.y() + 1.05);
            relief.lay(WoodThings.boulder(0.11, false, 86), foot.x() + 1.55, foot.y() + 1.13);
        } else {
            relief.lay(FieldThings.slab(0.4, 89), foot.x() - 0.2, foot.y() + 1.12);
            relief.lay(FieldThings.slab(0.22, 90), foot.x() + 0.42, foot.y() + 1.3);
            relief.lay(FieldThings.scree(3, 90), foot.x() - 1.45, foot.y() - 0.42);
            relief.lay(FieldThings.scree(4, 93), foot.x() - 0.35, foot.y() + 1.3);
        }
    }

    /** What was dropped along the city's road, the heaviest where people had come farthest with it: almost at the gate. */
    private void flight(LaidPieces relief) {
        relief.lay(FieldThings.bundle(true), this.beside(0.75, 0.72));
        relief.lay(FieldThings.wheel(), this.beside(1.25, 0.95));
        relief.lay(FieldThings.handcart(), this.beside(2.05, 0.92));
        relief.lay(YardThings.basket(false), this.beside(4.75, 0.75));
        relief.lay(FieldThings.bundle(true), this.beside(5.45, -0.6));
        relief.lay(FieldThings.bundle(false), this.beside(9.9, -0.62));
    }

    /** The place {@code along} cells from the gate on the main road and {@code aside} of its middle, to the left of who leaves the city. */
    private AffineTransform beside(double along, double aside) {
        List<Vec2> road = this.map.roads().main().line();
        int step = Math.min(road.size() - 2, (int) Math.round(along / HiveRoads.STEP));
        Vec2 at = road.get(step);
        Vec2 next = road.get(step + 1);
        double length = Math.max(1e-6, Math.hypot(next.x() - at.x(), next.y() - at.y()));
        return AffineTransform.getTranslateInstance(at.x() + (next.y() - at.y()) / length * aside, at.y() - (next.x() - at.x()) / length * aside);
    }

    private void meadow(LaidPieces relief, Vec2 hive) {
        relief.lay(FieldThings.smallHive(this.lives), hive.x() - 1.62, hive.y() + 0.52);
        double[][] beds = {{-1.05, 0.72, 0.2}, {-0.35, 0.42, 0.24}, {0.12, 0.6, 0.17}, {0.72, 0.4, 0.22}, {0.85, -1.98, 0.17}};
        for (int i = 0; i < beds.length; i++) {
            relief.lay(FieldThings.flowers(beds[i][2], BLOOMS[i % BLOOMS.length], this.lives, 101 + i), hive.x() + beds[i][0], hive.y() + beds[i][1]);
        }
    }
}
