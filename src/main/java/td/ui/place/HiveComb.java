package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Hud;
import td.ui.paint.Noise;
import td.ui.paint.Tones;
import td.ui.render.PlaceStage;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The comb the hive is built of: broad cells between raised walls, that close toward the roads. Dead, it is dull and dry;
 * alive, its cells fill with honey round by round.
 */
final class HiveComb {

    /** In cells: how wide a cell of the comb reaches from its middle, how much of that is its hole, and how far the comb stands over the forest floor. */
    static final double REACH = 1.02;
    static final double HOLE = 0.84;
    private static final double ACROSS = REACH * 1.5;
    /** How tall a hexagon that stands on a side is, for each cell it reaches. */
    private static final double TALL = Math.sqrt(3);
    private static final double DOWN = REACH * TALL;
    private static final double RIM = 0.05;
    /** In cells: how far from the forest the middles of the nearest cells lie, how far down those of the first row, and how far a cell runs under the next. */
    private static final double FROM_WOOD = 1.05;
    private static final double FIRST_ROW = 0.3;
    private static final double SEAM = 0.02;
    /** A cell that would open less than this stays wall. */
    private static final double LEAST_OPEN = 0.3;
    /** One that opens this far has room for a state of its own. */
    private static final double ROOMY = 0.75;
    /** The kind of the first cell of the first column. */
    private static final int FIRST_KIND = 5;
    /** The haze the level lays over its ground, strongest at the far edge: what is painted over the ground matches it by itself. */
    private static final Color AIR = new Color(0x8A7450);
    private static final double HAZE = 0.2;
    /** One that opens at least this much shows its full tones. */
    private static final double WIDE_OPEN = 0.85;
    /** In cells: how far a capped cell reaches, and the queen's, which no other comes near. */
    private static final double CAP = 0.31;
    private static final double ROYAL = 1.45;
    private static final double CLEAR_OF_ROYAL = 1.75;

    private final HiveMap map;
    private final Look look;
    private final CombTraces traces;

    /** The tones of a comb: its walls, the shade under a wall, a cell that is full and one that is empty, a wall's lit edge, and the share of its cells that are full. */
    record Look(Color wall, Color shade, Color full, Color empty, Color rim, double filled) {

        static Look dead() {
            return new Look(new Color(0x271E14), new Color(0x17100A), new Color(0x2A2216), new Color(0x20180F), new Color(0x372F21), 0.4);
        }

        /** One that has its honey by the share {@code grown} of what it will ever have. */
        static Look alive(double grown) {
            return new Look(new Color(0x342007), new Color(0x1F0E01), new Color(0x452800), new Color(0x2B1802), new Color(0x523B12), 0.35 + 0.5 * grown);
        }
    }

    /** A cell round {@code middle}, open by the share {@code open}, that lies at {@code spot} of the comb. */
    private record Cell(Vec2 middle, double reach, double open, Spot spot) {
    }

    /** Where among the cells one lies, columns counted from the forest west: it tells when the cell fills and what state it is in. */
    private record Spot(int column, int row) {

        private int number() {
            return this.column * 13 + this.row * 7 + 50;
        }

        /** Its state of all there are, in turn along each of a comb's three ways, so that a cell and the six round it are in seven. */
        private int kind() {
            return Math.floorMod(this.column + 3 * (this.row - Math.floorDiv(this.column + 1, 2)) + FIRST_KIND, CombTraces.KINDS);
        }
    }

    /** An open cell as what lives in the comb finds it: its {@code hole} and the honey in that. */
    record Hollow(Vec2 middle, Shape hole, Honey honey) {

        /** Whether a cell stands full, whether its honey {@code runs}, since nothing in there would drown, and its bottom under honey and without any. */
        record Honey(boolean isFull, boolean runs, Color full, Color empty) {
        }

        /** The honey in it when it is {@code share} full: a pool that widens from the lower wall. */
        Shape pool(double share) {
            double x = this.middle.x();
            double y = this.hole.getBounds2D().getMaxY();
            AffineTransform grown = AffineTransform.getTranslateInstance(x, y);
            grown.scale(Math.sqrt(share), share);
            grown.translate(-x, -y);
            return grown.createTransformedShape(this.hole);
        }
    }

    HiveComb(HiveMap map, boolean swarms) {
        this.map = map;
        this.look = swarms ? Look.alive(grown(map.stage())) : Look.dead();
        this.traces = new CombTraces(map, this.look, swarms);
    }

    /** How much of what it will ever have the comb has built, from 0 as its act begins to 1. */
    private static double grown(PlaceStage stage) {
        return (double) (stage.past() - stage.began()) / (stage.rounds() - stage.began());
    }

    /** Lays it, new wax hanging down over {@code cliff}, which it ends in. */
    void lay(LaidPieces relief, Shape cliff) {
        List<Cell> cells = this.cells();
        Path2D.Double walls = new Path2D.Double(Path2D.WIND_NON_ZERO);
        cells.forEach(cell -> walls.append(hexagon(cell, REACH + SEAM), false));
        relief.lay(walls, this.look.wall());
        this.opened(cells).forEach(cell -> this.open(relief, cell, this.isFull(cell)));
        this.map.all(LandmarkKind.CHAMBER).forEach(chamber -> this.royal(relief, chamber));
        this.traces.overTheEdge(relief, cliff, grown(this.map.stage()));
    }

    private List<Cell> opened(List<Cell> cells) {
        List<Landmark> chambers = this.map.all(LandmarkKind.CHAMBER);
        return cells.stream().filter(cell -> cell.open() > LEAST_OPEN && chambers.stream().allMatch(chamber -> isClearOf(chamber, cell))).toList();
    }

    private boolean isFull(Cell cell) {
        return Noise.of(cell.spot().number(), 3) < this.look.filled();
    }

    /** {@code tone} at the bottom of {@code cell} as the board shows it, on whose ground the haze lies too. */
    private Color hazed(Color tone, Cell cell) {
        return Hud.mix(tone, AIR, (float) (HAZE * Math.clamp(1 - cell.middle().y() / this.map.tall(), 0, 1)));
    }

    /** Its open cells, but for those a road closes in on. */
    List<Hollow> hollows() {
        return this.opened(this.cells()).stream().filter(cell -> cell.open() > WIDE_OPEN).map(cell -> {
            Shape hole = FlatShapes.polygon(FlatShapes.hexagon(cell.middle().x(), cell.middle().y(), cell.reach() * HOLE, 0, 1));
            Area bottom = new Area(moved(hole, 0.05 * cell.open(), 0.13 * cell.open()));
            bottom.intersect(new Area(hole));
            boolean isFull = this.isFull(cell);
            return new Hollow(cell.middle(), bottom, new Hollow.Honey(isFull, !CombTraces.isTaken(cell.spot().kind(), isFull),
                    this.hazed(this.look.full(), cell), this.hazed(this.look.empty(), cell)));
        }).toList();
    }

    /** Its outline toward the forest from the far edge down: out to the corner of a cell and back between two cells, in turn. */
    List<Vec2> edge() {
        double tip = this.map.woodWest() - FROM_WOOD + REACH + SEAM;
        List<Vec2> edge = new ArrayList<>();
        for (int j = -1; (j - 1) * DOWN < this.map.tall(); j++) {
            double y = FIRST_ROW + j * DOWN + DOWN / 2;
            edge.add(new Vec2(tip, y));
            edge.add(new Vec2(tip - (REACH + SEAM) / 2, y + DOWN / 2));
        }
        return edge;
    }

    /** Lays wax over the openings of roads that are closed. */
    void seal(LaidPieces relief) {
        this.map.all(LandmarkKind.WAX).stream().filter(this.map.roads()::isClosedAt).forEach(wax -> this.cap(relief, wax));
    }

    /** Every cell of it, from the board's west edge to the forest. */
    private List<Cell> cells() {
        List<Cell> cells = new ArrayList<>();
        int last = (int) Math.ceil(this.map.woodWest() / ACROSS);
        for (int i = 0; i <= last; i++) {
            double x = this.map.woodWest() - FROM_WOOD - i * ACROSS;
            for (int j = -1; (j - 1) * DOWN < this.map.tall(); j++) {
                double y = FIRST_ROW + j * DOWN + (i % 2 == 0 ? DOWN / 2 : 0);
                cells.add(new Cell(new Vec2(x, y), REACH, Easing.inOut((this.map.gap(x, y) - 0.15) / 1.1), new Spot(i, j)));
            }
        }
        return cells;
    }

    private void open(LaidPieces relief, Cell cell, boolean isFull) {
        double[][] corners = FlatShapes.hexagon(cell.middle().x(), cell.middle().y(), cell.reach() * HOLE, 0, 1);
        Shape hole = FlatShapes.polygon(corners);
        float open = (float) cell.open();
        Color bottom = isFull ? this.look.full() : this.look.empty();
        relief.lay(hole, Tones.toward(this.look.wall(), this.look.shade(), open));
        Shape floor = moved(hole, 0.05 * open, 0.13 * open);
        relief.layWithin(hole, floor, Tones.toward(this.look.wall(), bottom, open));
        relief.lay(edge(corners, 0, RIM * open + 0.004), Tones.toward(this.look.wall(), this.look.rim(), open));
        if (cell.open() > ROOMY && cell.reach() < ROYAL) {
            Area bed = new Area(hole);
            bed.intersect(new Area(floor));
            this.traces.lay(relief, cell.middle(), bed, cell.spot().number(), cell.spot().kind(), isFull);
        }
    }

    /** The two sides of a hexagon that follow its corner {@code from}, as a line {@code wide}. */
    private static Shape edge(double[][] corners, int from, double wide) {
        Path2D.Double line = new Path2D.Double();
        for (int i = from; i <= from + 2; i++) {
            FlatShapes.to(line, corners[i][0], corners[i][1]);
        }
        return new BasicStroke((float) wide, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND).createStrokedShape(line);
    }

    /** Small cells under lids of wax over those of {@code wax}, side by side as in any comb: they stand up where an open cell sinks. */
    private void cap(LaidPieces relief, Landmark wax) {
        double down = CAP * TALL;
        for (int i = 0; i * CAP * 1.5 < wax.wide(); i++) {
            for (int j = 0; j < 2; j++) {
                double x = wax.x() + 0.1 + i * CAP * 1.5;
                double y = wax.y() + 0.5 + (j - 0.5) * down + (i % 2 == 0 ? 0 : down / 2) - down / 4;
                float lit = 0.1f * (float) Noise.of(i * 7 + j, 71);
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x + 0.02, y + 0.06, CAP, 0, 1)), this.look.shade());
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x, y, CAP * 0.95, 0, 1)), Tones.toward(this.look.wall(), this.look.rim(), 0.2f + lit));
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x - 0.01, y - 0.04, CAP * 0.66, 0, 0.9)), Tones.toward(this.look.wall(), this.look.rim(), 0.6f + lit));
                relief.lay(edge(FlatShapes.hexagon(x, y, CAP * 0.92, 0, 1), 3, 0.025), this.look.rim());
            }
        }
    }

    /** The queen's own cell under {@code chamber}: one large hollow where the others are many. */
    private void royal(LaidPieces relief, Landmark chamber) {
        Vec2 middle = HiveMap.middle(chamber);
        this.open(relief, new Cell(new Vec2(middle.x(), middle.y() + 0.1), ROYAL, 1, new Spot(0, 0)), false);
    }

    private static boolean isClearOf(Landmark chamber, Cell cell) {
        return Math.hypot(HiveMap.middle(chamber).x() - cell.middle().x(), HiveMap.middle(chamber).y() - cell.middle().y()) > CLEAR_OF_ROYAL;
    }

    private static Shape hexagon(Cell cell, double reach) {
        return FlatShapes.polygon(FlatShapes.hexagon(cell.middle().x(), cell.middle().y(), reach, 0, 1));
    }

    private static Shape moved(Shape shape, double x, double y) {
        return AffineTransform.getTranslateInstance(x, y).createTransformedShape(shape);
    }
}
