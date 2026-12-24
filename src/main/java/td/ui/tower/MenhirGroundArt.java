package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.MenhirGroundDraw;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * The ground under a Menhir: its shadow gathers as it falls, small and dark by the time it strikes; then the floor is
 * smashed into plates that jump apart, tilt toward the stone and lie so until it is gone. Once they lie still they go as
 * one kept picture.
 */
final class MenhirGroundArt {

    /** The crater's reach and the pit the stone stands in, in cells. */
    private static final double REACH = 0.98;
    private static final double PIT = 0.5;
    /** How ragged its edge is, as a share of its reach. */
    private static final double RAGGED = 0.15;
    private static final int EDGE_POINTS = 14;
    /** How wide its cracks gape as it strikes and once they lie, in cells. */
    private static final double GAPES = 0.15;
    private static final double LIES = 0.075;
    /** How dark the shade lies on each plate, as each tilts its own way, and how lit its edge is and how wide, as a share of a crack. */
    private static final double[] SUNK = {0.5, 0.22, 0.38, 0.14, 0.44};
    private static final double LIT = 0.42;
    private static final double LIP = 0.5;
    /** The share of its landing over which the ground breaks out to its reach, and over which its plates come to lie. */
    private static final double BREAKS = 0.16;
    private static final double SETTLES = 0.6;
    /** The shadow's half width in cells and its strength, from high up to the strike. */
    private static final double SHADOW_HIGH = 1.5;
    private static final double SHADOW_LOW = 0.62;
    private static final double SHADOW_FLAT = 0.62;
    private static final double SHADOW_FAINT = 0.12;
    private static final double SHADOW_DARK = 0.7;

    private MenhirGroundArt() {
    }

    /** One crater as it lies: all its picture shows. */
    private record Lying(int seed, float cell) {
    }

    static void paint(Graphics2D g2, MenhirGroundDraw ground) {
        if (ground.fall() < 1f) {
            double near = ground.fall() * ground.fall();
            double half = SHADOW_HIGH + (SHADOW_LOW - SHADOW_HIGH) * near;
            BlastPen.round(g2, ground.x(), ground.y(), ground.cell(), pen -> pen.fill(
                    new Ellipse2D.Double(-half, -half * SHADOW_FLAT, half * 2, half * 2 * SHADOW_FLAT),
                    EffectLook.CONCUSSION_CRACK, SHADOW_FAINT + (SHADOW_DARK - SHADOW_FAINT) * near));
            return;
        }
        if (ground.settle() < SETTLES) {
            BlastPen.round(g2, ground.x(), ground.y(), ground.cell(), pen -> crater(pen, ground.seed(), ground.settle()));
            return;
        }
        Composite under = g2.getComposite();
        if (ground.left() < 1f) {
            g2.setComposite(AlphaComposite.SrcOver.derive(ground.left()));
        }
        Stamps.paint(g2, new Lying(ground.seed(), ground.cell()), ground.x(), ground.y(), (REACH * (1 + RAGGED) + LIES) * ground.cell(),
                g -> BlastPen.round(g, 0, 0, ground.cell(), pen -> crater(pen, ground.seed(), 1)));
        g2.setComposite(under);
    }

    /**
     * The crater {@code settle} of the way through the landing: the level's own floor, sunk in shade and broken into
     * plates that catch the light on their near edges, dark between them, and the pit under the stone.
     */
    private static void crater(BlastPen pen, int seed, double settle) {
        double broken = Easing.out(settle / BREAKS);
        double gap = LIES + (GAPES - LIES) * (1 - Easing.out(settle / SETTLES));
        double out = REACH * (0.45 + 0.55 * broken);
        ShellBlast ground = new ShellBlast(pen, 0, out, out, seed);
        Area edge = new Area(edge(ground, out));
        Area cracks = new Area(edge);
        List<Path2D.Double> plates = BrokenGround.plates(ground, out * (1 + RAGGED), gap);
        AffineTransform downTheLight = AffineTransform.getTranslateInstance(gap * LIP, gap * LIP);
        for (int i = 0; i < plates.size(); i++) {
            Area plate = new Area(plates.get(i));
            plate.intersect(edge);
            cracks.subtract(plate);
            pen.fill(plate, EffectLook.CONCUSSION_CRACK, SUNK[i % SUNK.length]);
            Area lit = new Area(plate);
            lit.subtract(plate.createTransformedArea(downTheLight));
            pen.fill(lit, EffectLook.TOWER_DUST, LIT);
        }
        pen.fill(cracks, EffectLook.CONCUSSION_CRACK, 0.95);
        pen.fill(BlastShapes.heap(PIT * 0.86, 0.09, 0.62, 7, 0, seed % 9), EffectLook.CONCUSSION_CRACK, 0.85);
    }

    /** The crater's ragged outline, {@code out} at its middle: no point as far out as the next. */
    private static Path2D.Double edge(ShellBlast ground, double out) {
        Path2D.Double edge = new Path2D.Double();
        for (int i = 0; i < EDGE_POINTS; i++) {
            double stands = ground.between(-1, 1, 600 + i);
            double[] at = BlastShapes.at((i + ground.between(-0.3, 0.3, 640 + i)) * Math.PI * 2 / EDGE_POINTS,
                    out * (1 + RAGGED * stands * 0.8));
            if (i == 0) {
                edge.moveTo(at[0], at[1]);
            } else {
                edge.lineTo(at[0], at[1]);
            }
        }
        edge.closePath();
        return edge;
    }
}
