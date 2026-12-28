package td.ui.place;

import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;

/**
 * The road from the city's gate to the queen's chamber: paved as far as the stone bridge, then a track that runs into the forest,
 * a footpath round the village, and past the river the brood's own trail over the comb.
 */
final class MainRoad {

    private static final Soil TRACK = new Soil(new Soil.Earth(new Color(0x3A, 0x29, 0x16, 105), new Color(0x2B1E11), new Color(0x392918)),
            new Soil.Growth(new Color(0x26231A), new Color(0x33331B)), new Soil.Reach(0.47, 0.37, 0.25));
    private static final Soil FOREST = new Soil(new Soil.Earth(new Color(0x26, 0x1E, 0x10, 130), new Color(0x261B0F), new Color(0x362716)),
            new Soil.Growth(new Color(0x171E11), new Color(0x263218)), new Soil.Reach(0.46, 0.34, 0.235));
    private static final Soil PATH = new Soil(new Soil.Earth(new Color(0x3A, 0x29, 0x16, 68), new Color(0x2B2011), new Color(0x3B2B19)),
            new Soil.Growth(new Color(0x20250C), new Color(0x323716)), new Soil.Reach(0.46, 0.28, 0.18));
    private static final Soil.Growth DRY = new Soil.Growth(new Color(0x25211A), new Color(0x363020));
    private static final Color RUT = new Color(0x18, 0x0E, 0x07, 80);
    private static final Color TRODDEN = new Color(0x40301D);
    /** In cells: how far to a side it strays from where the road is marked. */
    private static final double SWAY = 0.07;
    /** In cells: how far past the bridge the last paving stones lie, and over how far one ground gives way to the next. */
    private static final double LOOSE = 3.4;
    private static final double TURNS = 1.6;

    private final HiveMap map;
    private final Ribbon road;
    private final double paved;
    private final double intoWood;
    private final double outOfWood;
    private final double back;
    private final double river;

    MainRoad(HiveMap map) {
        this.map = map;
        this.road = new Ribbon(map.roads().main().line(), SWAY);
        double bridge = map.all(LandmarkKind.BRIDGE).stream().mapToDouble(at -> at.x()).min().orElse(0);
        double water = map.woodWest();
        this.paved = this.road.until(0, at -> at.x() < bridge - 0.3);
        this.intoWood = this.road.until(this.paved, at -> at.x() < map.woodEast());
        this.outOfWood = this.road.until(this.intoWood, at -> at.x() > map.woodEast());
        this.back = this.road.until(this.outOfWood + 1, at -> at.x() < map.woodEast());
        this.river = this.road.until(this.back, at -> at.x() < water);
    }

    /** The paved ground before the gate: what light out of it falls on. */
    static Shape paved(HiveRoads.Road road) {
        return new Ribbon(road.line()).band(0, 5, 0, 0, (_, _) -> 0.36);
    }

    void lay(RoadLayers layers) {
        TRACK.lay(layers, this.road, 0, this.intoWood + TURNS / 2, 0, TURNS, this::isVerge, 830);
        FOREST.lay(layers, this.road, this.intoWood - TURNS / 2, this.outOfWood + TURNS / 2, TURNS, TURNS, this::isVerge, 831);
        (this.map.swarms() ? PATH.grownWith(DRY) : PATH).lay(layers, this.road, this.outOfWood - TURNS / 2, this.back + TURNS / 2, TURNS, TURNS, this::isVerge, 832);
        FOREST.lay(layers, this.road, this.back - TURNS / 2, this.river + 0.6, TURNS, 0.2, this::isVerge, 833);
        layers.beds().lay(this.road.band(0, this.paved + LOOSE * 0.5, 0, LOOSE * 0.8, (along, side) -> 0.4 + 0.05 * Ribbon.wander(along, 0.8, 834 + side)), Pavement.LAID.mortar());
        Pavement.LAID.lay(layers.wear(), this.road, 0, this.paved + LOOSE, along -> 1.05 - Math.max(0, along - this.paved + 0.5) / LOOSE);
        CombTrail trail = new CombTrail(this.map.swarms());
        trail.begin(layers, this.road, this.river + 0.2, this.river + 0.7);
        trail.lay(layers, this.road, this.river + 0.45, this.road.length(), 840);
        this.wheels(layers.wear());
        RoadThings.trodden(layers.middles(), this.road, this.paved + LOOSE * 0.7, this.river - 0.6, TRODDEN, 842);
        RoadThings.roots(layers.wear(), this.road, this.intoWood + 1, this.outOfWood - 1.2, 843);
        RoadThings.stones(layers.wear(), this.road, this.outOfWood, this.back, 844);
    }

    /** Whether ground lies beside it at {@code at}: neither the water it crosses nor a road that somebody comes by and that joins it. */
    private boolean isVerge(Vec2 at) {
        return at.x() > this.map.woodWest() + 1.15 && this.map.roads().toNextOpen(this.map.roads().main(), at) > 0.75;
    }

    /** What carts have pressed into the track, two wheels at a time, broken off here and there. */
    private void wheels(LaidPieces wear) {
        int i = 0;
        for (double along = this.paved + LOOSE * 0.5; along < this.intoWood + 5; along += 1.7 + 1.4 * Noise.of(i, 835)) {
            i++;
            for (int side = -1; side <= 1; side += 2) {
                double from = along + 0.5 * Noise.of(i, 836 + side);
                wear.lay(this.road.mark(from, from + 1 + 0.9 * Noise.of(i, 838 + side), side * 0.17, 0.055), RUT);
            }
        }
    }
}
