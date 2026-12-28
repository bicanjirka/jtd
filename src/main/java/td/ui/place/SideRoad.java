package td.ui.place;

import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.util.Arrays;

/** One of the roads that join the main one: each is of the ground it comes over, and shows whether anybody comes by. */
final class SideRoad {

    private static final Soil STONY = new Soil(new Soil.Earth(new Color(0x2C, 0x28, 0x22, 150), new Color(0x2A241C), new Color(0x393127)),
            new Soil.Growth(new Color(0x2C2A25), new Color(0x33331F)), new Soil.Reach(0.45, 0.35, 0.23));
    private static final Soil CARTS = new Soil(new Soil.Earth(new Color(0x3A, 0x29, 0x16, 100), new Color(0x2B1E11), new Color(0x3A2A18)),
            new Soil.Growth(new Color(0x20250C), new Color(0x323716)), new Soil.Reach(0.45, 0.37, 0.25));
    private static final Soil WOODLAND = new Soil(new Soil.Earth(new Color(0x24, 0x1D, 0x10, 140), new Color(0x23190D), new Color(0x332515)),
            new Soil.Growth(new Color(0x171F11), new Color(0x263418)), new Soil.Reach(0.42, 0.27, 0.185));
    private static final Soil BANK = new Soil(new Soil.Earth(new Color(0x24, 0x1D, 0x10, 140), new Color(0x281D10), new Color(0x362716)),
            WOODLAND.growth(), new Soil.Reach(0.4, 0.27, 0.22));
    private static final Soil MEADOW = new Soil(new Soil.Earth(new Color(0x3A, 0x2B, 0x16, 100), new Color(0x2F2311), new Color(0x3D2D17)),
            new Soil.Growth(new Color(0x292411), new Color(0x363018)), new Soil.Reach(0.42, 0.29, 0.2));
    private static final Color RUT = new Color(0x18, 0x0E, 0x07, 110);
    private static final Color TUFT = new Color(0x2C3116);

    /** In cells: how far into the road it meets its bed is not laid. */
    private static final double MOUTH = 0.55;
    /** In cells: how near the main road's line its bed begins. */
    private static final double MAIN_BED = 0.36;

    private final HiveMap map;
    private final HiveRoads.Road road;
    private final Ribbon ribbon;
    private final Way way;

    /** Where one leads, told by what bars it while nobody comes by. */
    private enum Way {
        OVER_THE_RIVER(LandmarkKind.WAX),
        THROUGH_THE_FOREST(LandmarkKind.BARRICADE),
        FROM_THE_MOUNTAINS(LandmarkKind.RUBBLE),
        FROM_THE_FARM(LandmarkKind.CART),
        FROM_THE_HIVE(LandmarkKind.HURDLE);

        private final LandmarkKind bar;

        Way(LandmarkKind bar) {
            this.bar = bar;
        }
    }

    SideRoad(HiveMap map, HiveRoads.Road road) {
        this.map = map;
        this.road = road;
        this.ribbon = new Ribbon(road.bed());
        this.way = Arrays.stream(Way.values()).filter(way -> map.all(way.bar).stream().anyMatch(at -> map.roads().runsOver(road, at))).findFirst().orElse(Way.FROM_THE_HIVE);
    }

    /** Lays it as it lies while somebody comes by. */
    void lay(RoadLayers layers) {
        double length = this.ribbon.length();
        switch (this.way) {
            case OVER_THE_RIVER -> this.overTheRiver(layers);
            case THROUGH_THE_FOREST -> {
                // It meets a bend, where a long point would lie across the main road's middle.
                double end = length - 1.15;
                WOODLAND.lay(layers, this.ribbon, MOUTH, end, 0.8, 0, this::isVerge, 850);
                Vec2 last = this.ribbon.at(end, 0);
                layers.beds().lay(SoftShapes.mass(last.x(), last.y(), 0.31, 0.25, 0.1, 859), WOODLAND.earth().bed());
                layers.middles().lay(SoftShapes.mass(last.x(), last.y(), 0.235, 0.19, 0.12, 860), WOODLAND.earth().middle());
                RoadThings.roots(layers.wear(), this.ribbon, 1.2, length - 1.2, 856);
            }
            case FROM_THE_MOUNTAINS -> {
                this.along(layers, STONY, 951);
                RoadThings.gravel(layers.wear(), this.ribbon, 0, length - 0.9, 858);
            }
            case FROM_THE_FARM -> {
                this.along(layers, CARTS, 852);
                this.tracks(layers.wear());
            }
            case FROM_THE_HIVE -> {
                this.along(layers, MEADOW, 853);
                RoadThings.crumbs(layers.wear(), this.ribbon, 0, length, 864);
            }
        }
    }

    /** All of it: it runs out in the roads it meets, and is whole where it comes from beyond the board or out of the hive the village keeps. */
    private void along(RoadLayers layers, Soil soil, int seed) {
        double length = this.ribbon.length();
        boolean joins = this.isOnMain(0);
        boolean ends = this.isOnMain(length);
        soil.lay(layers, this.ribbon, joins ? MOUTH : 0, ends ? length - MOUTH : length, joins ? 0.8 : 0, ends ? 0.8 : 0, this::isVerge, seed);
    }

    private boolean isOnMain(double along) {
        return this.map.roads().main().away(this.ribbon.at(along, 0)) < 0.4;
    }

    private boolean isVerge(Vec2 at) {
        return this.map.roads().toNextOpen(this.road, at) > 0.6;
    }

    /** Over the comb as the brood goes, and past the ford up the bank. */
    private void overTheRiver(RoadLayers layers) {
        double edge = this.ribbon.until(0, at -> at.x() > this.map.woodWest() - 0.35);
        double bank = this.ribbon.until(edge, at -> at.x() > this.map.woodWest() + 0.7);
        new CombTrail(this.map.swarms()).lay(layers, this.ribbon, 0, edge, 854);
        BANK.lay(layers, this.ribbon, bank, this.ribbon.length(), 0.2, 1, _ -> false, 855);
    }

    /** Two wheel tracks as far as the main road's bed, and grass left standing between them. */
    private void tracks(LaidPieces wear) {
        double length = this.ribbon.length();
        for (int side = -1; side <= 1; side += 2) {
            double aside = side * 0.185;
            double end = this.toMain(aside);
            for (double from = MOUTH; from < end - 0.3; from += 1.35 + 0.5 * Noise.of((int) (from * 10), 863 + side)) {
                wear.lay(this.ribbon.mark(from, Math.min(end, from + 1.45), aside, 0.085), RUT);
            }
        }
        for (double from = 0.9; from < length - 1.4; from += 1.1) {
            wear.lay(this.ribbon.mark(from, from + 0.55 + 0.3 * Noise.of((int) (from * 10), 868), 0, 0.1), CARTS.growth().low());
        }
    }

    /** How far along it what lies {@code aside} runs onto the main road's bed. */
    private double toMain(double aside) {
        double along = 0;
        while (along < this.ribbon.length() && this.map.roads().main().away(this.ribbon.at(along, aside)) > MAIN_BED) {
            along += HiveRoads.STEP / 2;
        }
        return along;
    }

    /** Lays it as it lies while nobody comes by: what is left of its bed in patches, and grass on it; in the forest, a thicket. */
    void layClosed(LaidPieces relief) {
        if (this.way == Way.THROUGH_THE_FOREST) {
            this.map.all(this.way.bar).forEach(track -> HiveWood.overgrow(relief, track));
            return;
        }
        double from = this.way == Way.OVER_THE_RIVER ? this.ribbon.until(0, at -> at.x() > this.map.woodWest() + 0.8) : 0;
        Soil soil = this.way == Way.FROM_THE_MOUNTAINS ? STONY : CARTS;
        double length = this.ribbon.length();
        relief.lay(this.ribbon.band(from, length, 0.5, 1, (along, side) -> 0.38 + 0.1 * Ribbon.wander(along, 0.6, 870 + side)), soil.earth().shoulder());
        for (double at = from; at < length - 0.6; at += 0.9 + 0.5 * Noise.of((int) (at * 10), 871)) {
            double to = Math.min(length, at + 1.1);
            relief.lay(this.ribbon.band(at, to, 0.6, 0.6, (along, side) -> 0.16 + 0.14 * Ribbon.wander(along, 0.5, 872 + side)), soil.earth().bed());
        }
        for (double at = from + 0.4; at < length - 0.8; at += 0.45) {
            int i = (int) (at * 10);
            Vec2 spot = this.ribbon.at(at, 0.6 * (Noise.of(i, 873) - 0.5));
            SoftShapes.tuft(spot.x(), spot.y() + 0.08, 0.2 + 0.12 * Noise.of(i, 874)).forEach(blade -> relief.lay(blade, TUFT));
        }
        if (this.way == Way.FROM_THE_MOUNTAINS) {
            RoadThings.gravel(relief, this.ribbon, 0, length - 0.9, 858);
            if (this.ribbon.at(0, 0).y() < 0) {
                Vec2 firstCell = this.ribbon.at(this.ribbon.until(0, at -> at.y() > 0.5), 0);
                RoadThings.fallenRock(relief, firstCell.x(), firstCell.y());
            }
        }
    }
}
