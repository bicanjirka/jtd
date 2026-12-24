package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.paint.Tones;
import td.ui.render.ScorchDraw;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/**
 * Ground a fire has left: dark plates of crust over the glow in the cracks between them, which narrow and dim as they
 * cool. Each plate is a kept stamp, one a shape and a step, that every such ground on the board shares; a flight's are
 * cut for its heading.
 */
final class ScorchArt {

    /** The glow in the cracks, the crust, and how wide a crack is as a share of a plate: hottest, halfway, at its end. */
    private static final Color[] GLOW = {new Color(0xa8431f), new Color(0x742a1a), new Color(0x42201c)};
    private static final Color[] CRUST = {new Color(0x4a211b), new Color(0x341d1c), new Color(0x261c1f)};
    private static final double[] CRACK = {0.3, 0.17, 0.08};
    private static final Color COLD = new Color(0x241c21);
    private static final int COLD_ALPHA = 120;
    /** How far a corner strays off its place, as a share of a plate, and how far every other one is pulled in, so that no crack runs straight on. */
    private static final double STRAYS = 0.42;
    private static final double PULLED = 0.09;
    /** How much one plate's cracks are wider or narrower than another's, either way. */
    private static final double UNEVEN_CRACK = 0.35;
    /** This share of the cracks is closed, so that plates lie as one in twos and threes and none looks like the next. */
    private static final double CLOSED = 0.36;
    /** How far a plate's stamp reaches under its neighbours, as a share of a plate, so no floor shows between two. */
    private static final double OVERLAP = 0.04;
    private static final int ALONG = 1;
    private static final int ACROSS = 2;
    private static final int CLOSED_BESIDE = 3;
    private static final int CLOSED_BELOW = 4;
    private static final int WIDTH = 5;

    private ScorchArt() {
    }

    /** What a plate's stamp shows. */
    private record Look(int column, int row, int step, Laid laid) {
    }

    /** How the ground a plate is of lies. */
    private record Laid(float heading, float platePixels, boolean edged) {
    }

    static void paint(Graphics2D g2, ScorchDraw scorch) {
        Composite composite = g2.getComposite();
        if (scorch.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, scorch.alpha())));
        }
        Laid laid = new Laid(scorch.heading(), scorch.platePixels(), scorch.edged());
        for (ScorchDraw.Plate plate : scorch.plates()) {
            Look look = new Look(plate.column(), plate.row(), plate.step(), laid);
            Stamps.paint(g2, look, plate.x(), plate.y(), () -> boxOf(look), g -> plate(g, look));
        }
        g2.setComposite(composite);
    }

    /** One plate round its middle, a unit to its side: six corners, three on each side of its row. */
    private static void plate(Graphics2D g2, Look look) {
        g2.rotate(look.laid().heading());
        g2.scale(look.laid().platePixels(), look.laid().platePixels());
        double[][] corners = corners(look);
        boolean burns = look.step() < ScorchDraw.BURNING_STEPS;
        double cooled = (double) look.step() / (ScorchDraw.BURNING_STEPS - 1);
        g2.setColor(burns ? between(GLOW, cooled) : ColorAlpha.withAlpha(COLD, COLD_ALPHA));
        g2.fill(FlatShapes.polygon(sized(corners, 1 + OVERLAP)));
        if (!burns) {
            return;
        }
        double uneven = 1 + UNEVEN_CRACK * (2 * Noise.of(seedOf(look.column() * 2, look.row()), WIDTH) - 1);
        double[][] crust = sized(corners, 1 - between(CRACK, cooled) * uneven);
        // Past the glow under it, or that would show as a thin line along the join.
        double[][] over = sized(corners, 1 + 2 * OVERLAP);
        g2.setColor(between(CRUST, cooled));
        g2.fill(FlatShapes.polygon(crust));
        for (int side = 0; side < corners.length; side++) {
            if (isClosed(look, side)) {
                int next = (side + 1) % corners.length;
                g2.fill(FlatShapes.polygon(crust[side], over[side], over[next], crust[next]));
            }
        }
    }

    private static double[][] corners(Look look) {
        return new double[][] {corner(look, 0, 0), corner(look, 1, 0), corner(look, 2, 0), corner(look, 2, 1),
                corner(look, 1, 1), corner(look, 0, 1)};
    }

    /** What the plate's picture holds and no more: a see-through edge round every plate would cost as much as the plate. */
    private static Rectangle2D boxOf(Look look) {
        AffineTransform laid = AffineTransform.getRotateInstance(look.laid().heading());
        laid.scale(look.laid().platePixels(), look.laid().platePixels());
        return laid.createTransformedShape(FlatShapes.polygon(sized(corners(look), 1 + 2 * OVERLAP))).getBounds2D();
    }

    /**
     * A corner of the plate, {@code halves} of a plate along from where it starts and {@code down} 0 or 1: the plates
     * that meet there find the same place, since every other row starts half a plate further along.
     */
    private static double[] corner(Look look, int halves, int down) {
        int along = look.column() * 2 + Math.floorMod(look.row(), 2) + halves;
        int row = look.row() + down;
        int seed = seedOf(along, row);
        boolean side = look.laid().edged() && row % ScorchDraw.EDGED_ROWS == 0;
        double pulled = Math.floorMod(along - row, 2) == 0 ? PULLED : -PULLED;
        return new double[] {halves / 2d - 0.5 + STRAYS * (Noise.of(seed, ALONG) - 0.5),
                down - 0.5 + (side ? 0 : pulled + STRAYS * (Noise.of(seed, ACROSS) - 0.5))};
    }

    /** Whether the crack along {@code side} of the plate, from that corner to the next, is closed: both plates there agree. */
    private static boolean isClosed(Look look, int side) {
        int along = look.column() * 2 + Math.floorMod(look.row(), 2);
        int row = look.row();
        return switch (side) {
            case 0, 1 -> isClosedAcross(look, along + side, row);
            case 2 -> Noise.of(seedOf(along + 2, row), CLOSED_BESIDE) < CLOSED;
            case 3, 4 -> isClosedAcross(look, along + 4 - side, row + 1);
            default -> Noise.of(seedOf(along, row), CLOSED_BESIDE) < CLOSED;
        };
    }

    /** Whether a crack between two rows is closed; the outer side of ground with straight sides never is, it shows how far it burns. */
    private static boolean isClosedAcross(Look look, int along, int row) {
        return !(look.laid().edged() && row % ScorchDraw.EDGED_ROWS == 0) && Noise.of(seedOf(along, row), CLOSED_BELOW) < CLOSED;
    }

    /** Tells the corners of the shapes apart, {@code halves} of a plate along: past the last shape comes the first. */
    private static int seedOf(int halves, int row) {
        int along = ScorchDraw.SHAPES_ALONG * 2;
        return Math.floorMod(row, ScorchDraw.SHAPES_ACROSS) * along + Math.floorMod(halves, along) + 1;
    }

    private static double[][] sized(double[][] corners, double size) {
        double[][] sized = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            sized[i] = new double[] {corners[i][0] * size, corners[i][1] * size};
        }
        return sized;
    }

    private static Color between(Color[] stops, double cooled) {
        int stop = cooled < 0.5 ? 0 : 1;
        return Tones.toward(stops[stop], stops[stop + 1], (float) (cooled * 2 - stop));
    }

    private static double between(double[] stops, double cooled) {
        int stop = cooled < 0.5 ? 0 : 1;
        return stops[stop] + (stops[stop + 1] - stops[stop]) * (cooled * 2 - stop);
    }
}
