package td.ui.place;

import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The way the brood crawls over its comb: small cells rubbed down to their rims at its sides, and wax worn smooth in the middle. It ends
 * in whole cells, so its edge goes as theirs do. Dead, dust lies in it; alive, honey is trodden about.
 */
final class CombTrail {

    /** In cells: how far a small cell reaches from its middle, and how far to a side cells are rubbed down, more or less and at the most. */
    private static final double SMALL = 0.25;
    private static final double TALL = Math.sqrt(3);
    private static final double RUBBED = 0.4;
    private static final double UNEVEN = 0.7;
    private static final double MOST = 0.5;
    private static final double SMOOTH = 0.225;
    private static final double DUST = 0.21;

    private static final Look DEAD = new Look(new Tones(new Color(0x17110B), new Color(0x231A11), new Color(0x342B1E)), new Color(0x2D2418), new Color(0x35291C),
            new Color(0x211810));
    private static final Look ALIVE = new Look(new Tones(new Color(0x1F0E01), new Color(0x331E05), new Color(0x4F370F)), new Color(0x3B250B), new Color(0x452E11),
            new Color(0x4A2C02));
    private static final Color GLINT = new Color(0x634413);

    private final Look look;
    private final boolean lives;

    /** The tones of the wax: of a small cell under its rim, on its bottom and on its rim, of the way itself, where it is most worn, and of what is spilt on it. */
    private record Look(Tones cell, Color way, Color worn, Color spilt) {
    }

    CombTrail(boolean lives) {
        this.lives = lives;
        this.look = lives ? ALIVE : DEAD;
    }

    /** Lays the dust of a dead comb over the earth that {@code road} brings onto it; the brood treads that into its honey. */
    void begin(RoadLayers layers, Ribbon road, double from, double to) {
        if (!this.lives) {
            layers.middles().lay(road.band(from, to, 0, 0.2, (_, _) -> DUST), this.look.way());
        }
    }

    void lay(RoadLayers layers, Ribbon road, double from, double to, int seed) {
        List<Vec2> cells = cells(road, from, to, seed);
        layers.shoulders().lay(all(cells, SMALL + 0.02, 0.05, 0.1), this.look.cell().shade());
        layers.beds().lay(all(cells, SMALL + 0.015, 0, 0), this.look.cell().highlight());
        for (int i = 0; i < cells.size(); i++) {
            Vec2 at = cells.get(i);
            double deep = 0.86 - 0.1 * Noise.of(i, seed);
            layers.beds().lay(FlatShapes.polygon(FlatShapes.hexagon(at.x() - 0.012, at.y() - 0.016, SMALL * 0.9, 0, 1)), Tones.toward(this.look.cell().highlight(), this.look.cell().shade(), 0.4f));
            layers.beds().lay(FlatShapes.polygon(FlatShapes.hexagon(at.x() + 0.008, at.y() + 0.014, SMALL * deep, 0, 1)), Tones.toward(this.look.cell().body(), this.look.way(), 0.6f * (float) Noise.of(i, seed + 1)));
        }
        layers.middles().lay(road.band(from, to, 0.3, 0.3, (along, side) -> SMOOTH * (0.6 + 0.55 * Ribbon.wander(along, 0.8, seed + 2 + side) + 0.25 * Ribbon.wander(along, 0.3, seed + 4 + side))
                + 0.05 * road.bend(along)), this.look.way());
        this.rubbed(layers.middles(), cells, seed);
        RoadThings.trodden(layers.middles(), road, from, to, this.look.worn(), seed + 6);
        this.spill(layers.wear(), road, cells, seed);
    }

    /** What still shows of the cells under the way itself: the upper sides of some of their rims, worn nearly away. */
    private void rubbed(LaidPieces way, List<Vec2> cells, int seed) {
        Color faint = Tones.toward(this.look.way(), this.look.cell().highlight(), this.lives ? 0.4f : 0.5f);
        for (int i = 0; i < cells.size(); i++) {
            if (Noise.of(i, seed + 80) < 0.6) {
                double[][] corners = FlatShapes.hexagon(cells.get(i).x(), cells.get(i).y(), SMALL * 0.97, 0, 1);
                int first = (int) (6 * Noise.of(i, seed + 81));
                Path2D.Double rim = new Path2D.Double();
                for (int corner = first; corner <= first + 2; corner++) {
                    FlatShapes.to(rim, corners[corner % 6][0], corners[corner % 6][1]);
                }
                way.lay(new BasicStroke(0.022f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND).createStrokedShape(rim), faint);
            }
        }
    }

    /** The middles of the small cells near enough to {@code road}: a lattice of its own, that the big cells' walls run with. */
    private static List<Vec2> cells(Ribbon road, double from, double to, int seed) {
        List<Vec2> cells = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        double across = SMALL * 1.5;
        double down = SMALL * TALL;
        for (double along = from; along <= to; along += 0.1) {
            Vec2 at = road.at(along, 0);
            for (int side = -1; side <= 1; side += 2) {
                double reach = Math.min(MOST, RUBBED + UNEVEN * (Ribbon.wander(along, 0.6, seed + 60 + side) - 0.5) + 0.05 * road.bend(along));
                for (double aside = 0; aside <= reach; aside += 0.08) {
                    Vec2 spot = road.at(along, side * aside);
                    int column = (int) Math.round(spot.x() / across);
                    double shift = Math.floorMod(column, 2) == 0 ? 0 : down / 2;
                    int row = (int) Math.round((spot.y() - shift) / down);
                    if (Math.hypot(column * across - spot.x(), row * down + shift - spot.y()) < 0.1 && seen.add(column * 10_000L + row)) {
                        cells.add(new Vec2(column * across, row * down + shift));
                    }
                }
            }
        }
        return cells;
    }

    private static Shape all(List<Vec2> cells, double reach, double x, double y) {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        cells.forEach(cell -> all.append(FlatShapes.polygon(FlatShapes.hexagon(cell.x() + x, cell.y() + y, reach, 0, 1)), false));
        return all;
    }

    /** Honey run into a cell here and there and over its rim, wet and shining; once it has dried, a dark crust, or dust. */
    private void spill(LaidPieces wear, Ribbon road, List<Vec2> cells, int seed) {
        for (int i = 0; i < cells.size(); i++) {
            Vec2 at = cells.get(i);
            if (Noise.of(i, seed + 70) > 0.13 || road.away(at) < 0.26) {
                continue;
            }
            wear.lay(FlatShapes.polygon(FlatShapes.hexagon(at.x() + 0.008, at.y() + 0.014, SMALL * 0.84, 0, 1)), this.look.spilt());
            wear.lay(SoftShapes.mass(at.x() + 0.05 * (Noise.of(i, seed + 71) - 0.5), at.y() + SMALL * 0.8, 0.09 + 0.05 * Noise.of(i, seed + 72), 0.09, 0.3, seed + i), this.look.spilt());
            if (this.lives) {
                wear.cut(GLINT, at.x() - 0.13, at.y() - 0.06, at.x() - 0.07, at.y() - 0.15, at.x() + 0.06, at.y() - 0.15, at.x() + 0.05, at.y() - 0.12, at.x() - 0.05, at.y() - 0.12, at.x() - 0.1, at.y() - 0.05);
            }
        }
    }
}
