package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The state each cell of the comb is in. Dead: cracked, its wall broken in, its lid torn, dust blown into it, the forest
 * growing over the edge. Alive: being capped, dripping over, half drawn, its small cells packed with pollen or with a grub in
 * one, and new wax built out into the forest. Some cells are in no state at all, so that the eye can rest.
 */
final class CombTraces {

    private static final Color GRUB = new Color(0x403014);
    private static final Color GRUB_SHADE = new Color(0x33230D);
    /** What the bees carry home differs with what is in bloom. */
    private static final Color[] POLLEN = {new Color(0x422B0D), new Color(0x3C1E0C), new Color(0x322D0D)};
    private static final Color CRUST = new Color(0x291E0F);
    private static final Color CREEPER = new Color(0x18200F);
    private static final Color CREEPER_LIT = new Color(0x202B16);
    /** How many states a cell may be in, those that show nothing among them. */
    static final int KINDS = 7;
    /** The state that shows outside the cell too: honey run over its wall, or the wall broken in. */
    private static final int OVER_THE_WALL = 2;
    /** In cells: how far a small cell under a lid reaches, and one that holds a grub or pollen. */
    private static final double SMALL = 0.17;
    private static final double NURSERY = 0.24;
    private static final double TALL = Math.sqrt(3);

    private final HiveMap map;
    private final HiveComb.Look look;
    private final boolean lives;

    CombTraces(HiveMap map, HiveComb.Look look, boolean lives) {
        this.map = map;
        this.look = look;
        this.lives = lives;
    }

    /** Lays on the cell round {@code middle}, whose bottom is {@code hole}, its state {@code kind}, as {@code seed} turns it, {@code full} of honey or empty. */
    void lay(LaidPieces relief, Vec2 middle, Shape hole, int seed, int kind, boolean full) {
        LaidPieces state = this.lives ? this.living(kind, seed, full) : this.dead(kind, seed);
        LaidPieces placed = new LaidPieces();
        placed.lay(state, middle.x(), middle.y());
        relief.layWithin(hole, placed);
        if (kind == OVER_THE_WALL && !this.lives) {
            relief.lay(this.breach(seed), middle.x(), middle.y());
        } else if (kind == OVER_THE_WALL && full) {
            relief.lay(this.drip(seed), middle.x(), middle.y());
        }
    }

    private LaidPieces dead(int kind, int seed) {
        return switch (kind) {
            case 0 -> this.cracks(seed);
            case OVER_THE_WALL -> this.dust(seed);
            case 3 -> this.tornLid(seed);
            case 4 -> this.driedHoney(seed);
            case 5 -> this.drift(seed);
            case 6 -> this.crack(seed);
            default -> new LaidPieces();
        };
    }

    private LaidPieces living(int kind, int seed, boolean full) {
        return switch (kind) {
            case 0 -> full ? this.capping(seed, 7 + seed % 4) : this.brood(seed);
            case 3 -> full ? this.halfDrawn(seed) : this.pollen(seed);
            case 4 -> full ? this.capping(seed, 3 + seed % 2) : this.brood(seed);
            case 5 -> full ? new LaidPieces() : this.firstHoney(seed);
            case 6 -> full ? new LaidPieces() : this.pollen(seed);
            default -> new LaidPieces();
        };
    }

    /** Whether a cell of the living comb in the state {@code kind}, {@code full} of honey or empty, holds small cells that honey would drown: with brood or pollen. */
    static boolean isTaken(int kind, boolean full) {
        return !full && switch (kind) {
            case 0, 3, 4, 6 -> true;
            default -> false;
        };
    }

    /** One of the six ways a cell can be turned so that its walls fall on its walls, as {@code seed} has it. */
    private static AffineTransform turned(int seed) {
        return AffineTransform.getRotateInstance(Math.floor(6 * Noise.of(seed, 11)) * Math.PI / 3);
    }

    private static double[] at(AffineTransform turned, double x, double y) {
        double[] point = {x, y};
        turned.transform(point, 0, point, 0, 1);
        return point;
    }

    /** Cracks that run in from the wall and part. */
    private LaidPieces cracks(int seed) {
        LaidPieces cracks = new LaidPieces();
        AffineTransform turned = AffineTransform.getRotateInstance(seed * 1.1);
        Path2D.Double crack = LaidPieces.outline(0.9, 0.02, 0.62, -0.03, 0.4, 0.09, 0.2, 0.03, 0.02, 0.12, -0.22, 0.05, 0.0, 0.17, 0.16, 0.12, 0.06, 0.38, 0.23, 0.13, 0.41,
                0.16, 0.6, 0.05, 0.9, 0.12);
        cracks.lay(turned.createTransformedShape(crack), this.look.shade());
        cracks.lay(turned.createTransformedShape(LaidPieces.outline(-0.8, -0.35, -0.55, -0.3, -0.42, -0.42, -0.53, -0.24, -0.8, -0.26)), this.look.shade());
        return cracks;
    }

    /** One short crack, and the flake that has come off beside it. */
    private LaidPieces crack(int seed) {
        LaidPieces crack = new LaidPieces();
        AffineTransform turned = AffineTransform.getRotateInstance(seed * 1.7);
        crack.lay(turned.createTransformedShape(LaidPieces.outline(0.9, 0.0, 0.6, -0.05, 0.47, 0.06, 0.24, 0.0, 0.45, 0.13, 0.6, 0.03, 0.9, 0.09)), this.look.shade());
        double[] flake = at(turned, 0.34, 0.22);
        crack.lay(AffineTransform.getTranslateInstance(0.02, 0.035).createTransformedShape(FlatShapes.diamond(flake[0], flake[1], 0.1, 0.06)), this.look.shade());
        crack.lay(FlatShapes.diamond(flake[0], flake[1], 0.1, 0.06), Tones.toward(this.look.wall(), this.look.rim(), 0.4f));
        return crack;
    }

    /** Dust the wind has blown against one wall. */
    private LaidPieces dust(int seed) {
        LaidPieces dust = new LaidPieces();
        double side = Noise.of(seed, 12) < 0.5 ? 1 : -1;
        dust.lay(SoftShapes.mass(side * 0.5, 0.5, 0.62, 0.36, 0.14, seed), Tones.toward(this.look.full(), this.look.wall(), 0.6f));
        dust.lay(SoftShapes.mass(side * 0.62, 0.62, 0.4, 0.24, 0.14, seed + 1), Tones.toward(this.look.wall(), this.look.rim(), 0.35f));
        return dust;
    }

    /** Dust in one corner. */
    private LaidPieces drift(int seed) {
        LaidPieces dust = new LaidPieces();
        dust.lay(turned(seed).createTransformedShape(SoftShapes.mass(-0.5, 0.42, 0.42, 0.26, 0.16, seed)), Tones.toward(this.look.full(), this.look.wall(), 0.6f));
        return dust;
    }

    /** The first honey brought to a cell, in one corner of its bottom. */
    private LaidPieces firstHoney(int seed) {
        LaidPieces honey = new LaidPieces();
        AffineTransform turned = turned(seed);
        Shape pool = turned.createTransformedShape(SoftShapes.mass(-0.42, 0.42, 0.5, 0.3, 0.16, seed));
        honey.lay(AffineTransform.getTranslateInstance(0.02, 0.04).createTransformedShape(pool), this.look.shade());
        honey.lay(pool, Tones.toward(this.look.full(), this.look.shade(), 0.25f));
        return honey;
    }

    /** What is left of a lid of wax: a ragged piece that still holds to two of the walls, the edge of its tear curled up. */
    private LaidPieces tornLid(int seed) {
        LaidPieces lid = new LaidPieces();
        AffineTransform turned = turned(seed);
        Shape left = turned.createTransformedShape(LaidPieces.outline(-1.1, 0.5, -0.66, 0.4, -0.47, 0.47, -0.42, 0.14, -0.2, 0.22, -0.13, -0.08, 0.1, -0.02, 0.14, -0.34,
                0.42, -0.36, 0.5, -1.1, -1.1, -1.1));
        lid.lay(AffineTransform.getTranslateInstance(0.05, 0.09).createTransformedShape(left), this.look.shade());
        lid.lay(left, Tones.toward(this.look.wall(), this.look.rim(), 0.2f));
        Color curled = Tones.toward(this.look.wall(), this.look.rim(), 0.7f);
        lid.lay(turned.createTransformedShape(LaidPieces.outline(-0.47, 0.47, -0.42, 0.14, -0.2, 0.22, -0.4, 0.3)), curled);
        lid.lay(turned.createTransformedShape(LaidPieces.outline(-0.13, -0.08, 0.1, -0.02, 0.14, -0.34, 0.0, -0.17)), curled);
        return lid;
    }

    /** Honey that has dried down to a crust in one corner, away from the other walls. */
    private LaidPieces driedHoney(int seed) {
        LaidPieces honey = new LaidPieces();
        AffineTransform turned = turned(seed);
        honey.lay(turned.createTransformedShape(SoftShapes.mass(0.3, 0.38, 0.6, 0.42, 0.18, seed)), CRUST);
        honey.lay(turned.createTransformedShape(SoftShapes.mass(-0.46, 0.3, 0.13, 0.08, 0.2, seed + 1)), CRUST);
        Color crack = Tones.toward(CRUST, this.look.shade(), 0.55f);
        honey.lay(turned.createTransformedShape(LaidPieces.outline(-0.1, -0.02, 0.08, 0.2, 0.04, 0.42, 0.2, 0.8, 0.26, 0.8, 0.1, 0.42, 0.14, 0.2)), crack);
        honey.lay(turned.createTransformedShape(LaidPieces.outline(0.1, 0.24, 0.42, 0.33, 0.8, 0.2, 0.8, 0.26, 0.42, 0.38, 0.09, 0.29)), crack);
        return honey;
    }

    /** A gap broken into the near wall, its pieces beside it. */
    private LaidPieces breach(int seed) {
        LaidPieces breach = new LaidPieces();
        double x = seed % 2 == 0 ? -0.2 : 0.12;
        double foot = HiveComb.HOLE * HiveComb.REACH * TALL / 2;
        breach.cut(this.look.empty(), x - 0.24, foot - 0.03, x - 0.15, foot + 0.09, x - 0.03, foot + 0.05, x + 0.07, foot + 0.13, x + 0.2, foot + 0.05, x + 0.27, foot - 0.03);
        breach.cut(this.look.rim(), x - 0.26, foot, x - 0.15, foot + 0.12, x - 0.03, foot + 0.08, x + 0.07, foot + 0.16, x + 0.2, foot + 0.08, x + 0.28, foot, x + 0.2,
                foot + 0.05, x + 0.07, foot + 0.13, x - 0.03, foot + 0.05, x - 0.15, foot + 0.09);
        for (double[] at : new double[][] {{-0.22, -0.2, 0.1}, {0.06, -0.14, 0.075}, {0.24, -0.28, 0.06}}) {
            double px = x + at[0];
            double py = foot + at[1];
            double r = at[2];
            breach.cut(this.look.shade(), px - r, py + 0.03, px, py + r * 0.7 + 0.03, px + r * 1.2, py + 0.05, px + r * 0.5, py - r * 0.5);
            breach.cut(Tones.toward(this.look.wall(), this.look.rim(), 0.6f), px - r, py, px - r * 0.3, py - r * 0.75, px + r * 0.9, py - r * 0.4, px + r, py + r * 0.2, px,
                    py + r * 0.6);
        }
        return breach;
    }

    /** New lids over part of it, {@code many} side by side from one wall on. */
    private LaidPieces capping(int seed, int many) {
        LaidPieces lids = new LaidPieces();
        AffineTransform turned = turned(seed);
        for (int i = 0; i < many; i++) {
            int column = i % 3;
            int row = i / 3;
            double[] at = at(turned, -0.66 + column * SMALL * 1.5, -0.42 + row * SMALL * TALL + (column % 2 == 0 ? SMALL * TALL / 2 : 0));
            this.lid(lids, at[0], at[1], 0.1f * (float) Noise.of(seed, i));
        }
        return lids;
    }

    private void lid(LaidPieces onto, double x, double y, float lit) {
        onto.lay(FlatShapes.polygon(FlatShapes.hexagon(x + 0.015, y + 0.045, SMALL, 0, 1)), this.look.shade());
        onto.lay(FlatShapes.polygon(FlatShapes.hexagon(x, y, SMALL * 0.95, 0, 1)), Tones.toward(this.look.wall(), this.look.rim(), 0.08f + lit));
        onto.lay(FlatShapes.polygon(FlatShapes.hexagon(x - 0.008, y - 0.02, SMALL * 0.62, 0, 0.9)), Tones.toward(this.look.wall(), this.look.rim(), 0.36f + lit));
    }

    /** Honey drawn down below the brim, lowest at one wall: a second, deeper edge within the first. */
    private LaidPieces halfDrawn(int seed) {
        LaidPieces drawn = new LaidPieces();
        double reach = HiveComb.HOLE * HiveComb.REACH;
        double[] low = at(turned(seed), 0.12, 0);
        Area left = new Area(FlatShapes.polygon(FlatShapes.hexagon(low[0], low[1] + 0.07, reach * 0.76, 0, 0.96)));
        Area bared = new Area(FlatShapes.polygon(FlatShapes.hexagon(0, 0, reach * 1.2, 0, 1)));
        bared.subtract(left);
        drawn.lay(bared, Tones.toward(this.look.empty(), this.look.wall(), 0.1f));
        Area under = new Area(left);
        under.subtract(new Area(FlatShapes.polygon(FlatShapes.hexagon(low[0] + 0.03, low[1] + 0.15, reach * 0.76, 0, 0.96))));
        drawn.lay(under, this.look.shade());
        return drawn;
    }

    /** Honey that has run over the near wall. */
    private LaidPieces drip(int seed) {
        LaidPieces drip = new LaidPieces();
        double x = 0.5 * Noise.of(seed, 13) - 0.25;
        double down = 0.7 + 0.6 * Noise.of(seed, 14);
        double brim = HiveComb.HOLE * HiveComb.REACH * TALL / 2 - 0.05;
        double[][] run = {{x - 0.17, brim}, {x - 0.11, brim + 0.1 * down}, {x - 0.06, brim + 0.25 * down}, {x + 0.01, brim + 0.3 * down}, {x + 0.07, brim + 0.24 * down}, {x + 0.1, brim + 0.11 * down},
                {x + 0.2, brim}};
        Shape wet = FlatShapes.smooth(run);
        drip.lay(AffineTransform.getTranslateInstance(0.02, 0.035).createTransformedShape(wet), this.look.shade());
        drip.lay(wet, this.look.full());
        return drip;
    }

    /** Small cells built into the bottom of a large one: one with a grub in it, one under its lid, the others still empty. */
    private LaidPieces brood(int seed) {
        LaidPieces brood = new LaidPieces();
        AffineTransform turned = turned(seed);
        double[][] cells = {at(turned, -0.24, 0.08), at(turned, 0.12, 0.29), at(turned, 0.12, -0.13), at(turned, -0.24, 0.5)};
        for (double[] cell : cells) {
            this.smallCell(brood, cell, this.look.shade());
        }
        brood.lay(FlatShapes.polygon(FlatShapes.hexagon(cells[1][0], cells[1][1] - 0.01, NURSERY * 0.76, 0, 0.96)), Tones.toward(this.look.wall(), this.look.rim(), 0.45f));
        double x = cells[0][0];
        double y = cells[0][1] + 0.03;
        double side = Noise.of(seed, 12) < 0.5 ? 1 : -1;
        brood.lay(FlatShapes.smooth(new double[][] {{x - side * 0.14, y + 0.05}, {x - side * 0.12, y - 0.07}, {x, y - 0.12}, {x + side * 0.11, y - 0.06}, {x + side * 0.14, y + 0.05},
                {x + side * 0.08, y + 0.075}, {x + side * 0.02, y}, {x - side * 0.05, y + 0.07}}), GRUB_SHADE);
        brood.lay(FlatShapes.smooth(new double[][] {{x - side * 0.12, y + 0.02}, {x - side * 0.09, y - 0.07}, {x, y - 0.11}, {x + side * 0.08, y - 0.06}, {x, y - 0.045},
                {x - side * 0.07, y + 0.02}}), GRUB);
        return brood;
    }

    /** Small cells along one wall, each packed with the pollen of one harvest to a height of its own. */
    private LaidPieces pollen(int seed) {
        LaidPieces pollen = new LaidPieces();
        AffineTransform turned = turned(seed);
        double[][] cells = {{-0.42, 0.42}, {-0.06, 0.63}, {-0.06, 0.21}, {0.3, 0.42}, {-0.42, 0.0}};
        for (int i = 0; i < cells.length; i++) {
            double[] at = at(turned, cells[i][0], cells[i][1]);
            this.smallCell(pollen, at, this.look.shade());
            Color packed = POLLEN[(i + seed) % POLLEN.length];
            double high = i == 4 ? 0.36 : 0.52 + 0.2 * Noise.of(seed, i);
            pollen.lay(FlatShapes.polygon(FlatShapes.hexagon(at[0] + 0.01, at[1] + 0.03, NURSERY * high, 0, 0.94)), Tones.toward(packed, this.look.shade(), 0.45f));
            pollen.lay(FlatShapes.polygon(FlatShapes.hexagon(at[0], at[1], NURSERY * high * 0.8, 0, 0.94)), packed);
        }
        return pollen;
    }

    private void smallCell(LaidPieces onto, double[] at, Color bottom) {
        onto.lay(FlatShapes.polygon(FlatShapes.hexagon(at[0], at[1], NURSERY, 0, 1)), Tones.toward(this.look.wall(), this.look.shade(), 0.3f));
        onto.lay(FlatShapes.polygon(FlatShapes.hexagon(at[0], at[1], NURSERY * 0.8, 0, 1)), bottom);
    }

    /** What crosses the line between the comb and the forest: green over the dead comb, new wax down over {@code cliff}, the more the more it has {@code grown}. */
    void overTheEdge(LaidPieces relief, Shape cliff, double grown) {
        double edge = this.map.woodWest();
        double[][] places = {{-0.12, 0.72, 1}, {0.04, 6.75, 0.7}, {-0.12, 8.95, 1.1}};
        for (int i = 0; i < places.length && !this.lives; i++) {
            this.creeper(relief, edge + places[i][0], places[i][1], places[i][2], 2 * i);
        }
        double[][] combs = {{-0.02, 1.3, 1}, {-0.02, 6.6, 0.7}, {-0.02, 8.37, 0.9}};
        for (int i = 0; i < combs.length && this.lives; i++) {
            this.newWax(relief, cliff, new Vec2(edge + combs[i][0], combs[i][1]), (int) Math.round(combs[i][2] * (4 + 6 * grown)), i);
        }
        if (!this.lives) {
            for (Landmark wax : this.map.all(LandmarkKind.WAX)) {
                relief.lay(WoodThings.fern(0.2, 141), wax.x() + wax.wide() - 0.55, wax.y() - 0.42);
            }
        }
    }

    /** Ivy that has come up over the edge and along the walls, thinner the further it has got. */
    private void creeper(LaidPieces relief, double x, double y, double size, int seed) {
        double rises = Noise.of(seed, 160) < 0.5 ? 0.13 : -0.13;
        for (int i = 3; i >= 0; i--) {
            double wide = size * (0.3 - 0.065 * i);
            double px = x - 0.12 - 0.3 * i * size;
            double py = y + rises * i + 0.08 * Noise.of(seed, i + 161);
            relief.lay(SoftShapes.thicket(px, py, wide, wide * 0.75, 121 + 7 * seed + i), CREEPER);
            if (i % 2 == 0) {
                relief.lay(SoftShapes.thicket(px - 0.03, py - 0.05, wide * 0.5, wide * 0.32, 131 + 7 * seed + i), CREEPER_LIT);
            }
        }
    }

    /** Up to {@code cells} small cells hung down the face of {@code cliff} from {@code top}, the nearest first, none past its foot. */
    private void newWax(LaidPieces relief, Shape cliff, Vec2 top, int cells, int seed) {
        List<Vec2> hung = new ArrayList<>();
        for (int column = -3; column <= 1; column++) {
            for (int row = -1; row <= 5; row++) {
                Vec2 at = new Vec2(top.x() + column * SMALL * 1.5, top.y() + (row + (column % 2 == 0 ? 0 : 0.5)) * SMALL * TALL);
                if (cliff.contains(at.x(), at.y())) {
                    hung.add(at);
                }
            }
        }
        hung.sort(Comparator.comparingDouble(at -> Math.hypot(at.x() - top.x(), at.y() - top.y())));
        for (int i = 0; i < Math.min(cells, hung.size()); i++) {
            double x = hung.get(i).x();
            double y = hung.get(i).y();
            if (Noise.of(seed, i + 150) < 0.6) {
                this.lid(relief, x, y, 0);
            } else {
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x + 0.015, y + 0.045, SMALL, 0, 1)), this.look.shade());
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x, y, SMALL * 0.97, 0, 1)), Tones.toward(this.look.wall(), this.look.rim(), 0.2f));
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x, y, SMALL * 0.72, 0, 1)), this.look.shade());
                relief.lay(FlatShapes.polygon(FlatShapes.hexagon(x + 0.01, y + 0.025, SMALL * 0.6, 0, 0.95)), this.look.full());
            }
        }
    }
}
