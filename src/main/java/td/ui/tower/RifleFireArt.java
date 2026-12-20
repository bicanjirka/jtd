package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.CasingDraw;
import td.ui.render.EffectLook;
import td.ui.render.MuzzleFlameDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** What a rifle does as it fires, in flat shapes: the fire at its muzzle and the spent case thrown from its breech. */
final class RifleFireArt {

    private static final Beat LEAPS = new Beat(-0.35, 0.3);
    private static final Beat DROPS = new Beat(0.3, 1);

    /** A case: the share of its time it flies, how long and wide it is and how high it is thrown, in cells, and how far it turns. */
    private static final double FLIES = 0.75;
    private static final double LONG = 0.13;
    private static final double WIDE = 0.052;
    private static final double THROWN = 0.24;
    private static final double TURNS = 9;

    private RifleFireArt() {
    }

    /** One long tongue of fire ahead of the muzzle, in three tones, and a short one to either side of a braked one. */
    static void muzzle(Graphics2D g2, MuzzleFlameDraw flame) {
        double f = flame.progress();
        double fire = f < 0 || f >= 1 ? 0 : LEAPS.thrown(f) * DROPS.left(f);
        if (fire <= 0) {
            return;
        }
        BlastPen.round(g2, flame.x(), flame.y(), flame.cellPixels() * flame.size(), pen -> {
            pen.glow(0, 0, 0.34 * fire, EffectLook.BLAST_FIRE_HOT, 0.3);
            pen.g().rotate(flame.headingRadians());
            tone(pen, flame.braked(), fire, 1, EffectLook.BLAST_FIRE_DEEP);
            tone(pen, flame.braked(), fire, 0.74, EffectLook.BLAST_FIRE);
            tone(pen, flame.braked(), fire, 0.42, EffectLook.BLAST_FIRE_CORE);
        });
    }

    private static void tone(BlastPen pen, boolean braked, double fire, double share, EffectLook look) {
        double r = 0.085 * Math.sqrt(fire) * share;
        Path2D.Double flame = new Path2D.Double(Path2D.WIND_NON_ZERO);
        flame.append(BlastShapes.drop(0.06, 0, 0.06 + 0.5 * fire * share, 0, r), false);
        if (braked) {
            double jet = 0.05 + 0.2 * fire * share;
            flame.append(FlatShapes.sliver(-0.05, -jet, -0.05, jet, 0.07 * share), false);
        }
        pen.fill(flame, look, 1);
    }

    /** A case thrown from the breech to the rifle's right, turning over as it falls, lying a moment and shrinking away. */
    static void casing(Graphics2D g2, CasingDraw casing) {
        double p = casing.progress();
        if (p < 0 || p >= 1) {
            return;
        }
        double flown = Math.min(1, p / FLIES);
        double side = casing.headingRadians() + Math.PI / 2;
        double out = 0.14 + 0.36 * Easing.out(flown);
        double back = 0.12 * flown;
        double high = casing.breechCells() * (1 - flown * flown) + THROWN * 4 * flown * (1 - flown);
        double x = Math.cos(side) * out - Math.cos(casing.headingRadians()) * back;
        double y = Math.sin(side) * out - Math.sin(casing.headingRadians()) * back;
        double size = Math.min(1, (1 - p) / (1 - FLIES));
        double turn = casing.headingRadians() + TURNS * Easing.out(flown);
        BlastPen.round(g2, casing.centerX(), casing.centerY(), casing.cellPixels(), pen -> {
            double shade = LONG * 0.4 * size;
            pen.fill(new Ellipse2D.Double(x - shade, y - shade * 0.45, shade * 2, shade * 0.9), EffectLook.LOB_SHADOW, 0.5);
            pen.g().translate(x, y - TowerAnchors.LIFT * high);
            pen.g().rotate(turn);
            pen.g().scale(size, size);
            Color brass = BlastPen.color(EffectLook.CASING_BRASS);
            pen.fill(new Rectangle2D.Double(-LONG / 2, -WIDE / 2, LONG, WIDE), BeingPainter.mix(brass, Color.BLACK, 0.35), 1);
            double lit = FlatLight.toward(-Math.sin(turn), Math.cos(turn)) > 0 ? 0 : -WIDE / 2;
            pen.fill(new Rectangle2D.Double(-LONG / 2, lit, LONG, WIDE / 2), BeingPainter.mix(brass, Color.WHITE, 0.2), 1);
        });
    }
}
