package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/**
 * A ridge of rock from above: ridges cut in planes, lit from the north-west, that sink to the lanes as to valleys, and water
 * where the rock lies low, more with every round.
 */
final class RockRelief {

    /** From the side in shade to the one in light. */
    private static final Color[] ROCK = {new Color(0x0D1320), new Color(0x121928), new Color(0x161D2B), new Color(0x1D273A), new Color(0x263249)};
    private static final int LEVEL_TONE = 2;
    private static final Color WATER = new Color(0x131C2E);
    private static final Color SKY = new Color(0x1C2944);
    /** In cells: how far apart the rock's corners lie, and how much farther down the board. */
    private static final double STEP = 1.12;
    private static final double LONGER = 1.25;
    /** The way the storm drives, which the ridges lean along: cells across for each row down. */
    private static final double LEAN = 0.34;
    /** Wide enough to close the hairline between two planes. */
    private static final BasicStroke JOIN = new BasicStroke(0.02f);
    private static final int MOST_POOLS = 9;
    private static final int TRIES = 400;
    private static final int POOL_CORNERS = 7;

    private final LaneGaps lanes;
    private final List<Piece> pieces = new ArrayList<>();

    /** A flat piece of it; {@code joined} to those round it. */
    private record Piece(Shape shape, Color tone, boolean joined) {
    }

    /** A corner of the rock and how high it stands. */
    private record Corner(double x, double y, double high) {
    }

    private record Spot(double x, double y) {
    }

    RockRelief(Place.Site site) {
        this.lanes = new LaneGaps(site);
        this.cut(site.wide(), site.tall());
        this.flood(site);
    }

    void paint(Graphics2D g) {
        g.setStroke(JOIN);
        for (Piece piece : this.pieces) {
            g.setColor(piece.tone());
            g.fill(piece.shape());
            if (piece.joined()) {
                g.draw(piece.shape());
            }
        }
    }

    private void cut(double wide, double tall) {
        int across = (int) Math.ceil(wide / STEP + LEAN * tall / STEP) + 5;
        int down = (int) Math.ceil(tall / STEP / LONGER) + 3;
        Corner[][] rock = new Corner[across + 1][down + 1];
        for (int i = 0; i <= across; i++) {
            for (int j = 0; j <= down; j++) {
                rock[i][j] = this.cornerAt(i, j);
            }
        }
        for (int j = 0; j < down; j++) {
            for (int i = 0; i < across; i++) {
                Corner a = rock[i][j];
                Corner b = rock[i + 1][j];
                Corner c = rock[i][j + 1];
                Corner d = rock[i + 1][j + 1];
                boolean falls = j % 2 == 0;
                this.pieces.add(this.plane(a, b, falls ? c : d));
                this.pieces.add(falls ? this.plane(b, d, c) : this.plane(a, d, c));
            }
        }
    }

    private Corner cornerAt(int i, int j) {
        double x = (i + (Noise.of(i + 50, j + 11) - 0.5) * 0.55 - LEAN * j + 3) * STEP;
        double y = (j * LONGER + (Noise.of(i + 90, j + 37) - 0.5) * 0.6 - 1) * STEP;
        double free = Easing.inOut((this.lanes.at(x, y) - 0.3) / 0.95);
        double height = Noise.of(i + 7, j + 71);
        boolean isCrest = i % 2 == 0;
        return new Corner(x, y, free * (isCrest ? 0.55 + 0.45 * height : 0.12 * height));
    }

    private Piece plane(Corner a, Corner b, Corner c) {
        double ux = b.x() - a.x();
        double uy = b.y() - a.y();
        double uz = (b.high() - a.high()) * 0.9;
        double vx = c.x() - a.x();
        double vy = c.y() - a.y();
        double vz = (c.high() - a.high()) * 0.9;
        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;
        double lit = (nx * -0.62 + ny * -0.5) / (Math.signum(nz) * Math.sqrt(nx * nx + ny * ny + nz * nz));
        int tone = (int) Math.clamp(Math.round(LEVEL_TONE + lit * 3.6), 0, ROCK.length - 1);
        boolean onLane = this.lanes.at((a.x() + b.x() + c.x()) / 3, (a.y() + b.y() + c.y()) / 3) < 0.6;
        return new Piece(FlatShapes.polygon(new double[] {a.x(), a.y()}, new double[] {b.x(), b.y()}, new double[] {c.x(), c.y()}),
                ROCK[onLane ? Math.min(tone, LEVEL_TONE) : tone], true);
    }

    private void flood(Place.Site site) {
        int pools = Math.min(MOST_POOLS, 1 + site.stage().past() * 2 / 3);
        double full = 0.7 + 0.5 * site.stage().grown();
        List<Spot> laid = new ArrayList<>();
        for (int k = 0; laid.size() < pools && k < TRIES; k++) {
            Spot at = new Spot(Noise.of(k, 201) * site.wide(), Noise.of(k, 202) * site.tall());
            double off = this.lanes.at(at.x(), at.y());
            if (off > 0.5 && off < 0.95 && isApart(laid, at)) {
                laid.add(at);
                this.pool(at, (0.375 + 0.375 * Noise.of(k, 203)) * full, k);
            }
        }
    }

    private static boolean isApart(List<Spot> laid, Spot at) {
        return laid.stream().allMatch(one -> Math.hypot(one.x() - at.x(), (one.y() - at.y()) * 1.6) > 2.2);
    }

    private void pool(Spot at, double reach, int seed) {
        double[][] rim = new double[POOL_CORNERS][];
        double[][] sky = new double[POOL_CORNERS][];
        for (int i = 0; i < POOL_CORNERS; i++) {
            double angle = 2 * Math.PI * i / POOL_CORNERS + Noise.of(seed, i) * 0.5;
            double out = reach * (0.75 + 0.5 * Noise.of(seed + 9, i));
            rim[i] = new double[] {at.x() + Math.cos(angle) * out * 1.5, at.y() + Math.sin(angle) * out * 0.72};
            sky[i] = new double[] {at.x() + reach * 0.08 + Math.cos(angle) * out * 1.2, at.y() + reach * 0.1 + Math.sin(angle) * out * 0.5};
        }
        this.pieces.add(new Piece(FlatShapes.polygon(rim), WATER, false));
        this.pieces.add(new Piece(FlatShapes.polygon(sky), SKY, false));
    }
}
