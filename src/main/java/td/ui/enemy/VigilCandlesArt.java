package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.render.VigilCandlesDraw;
import td.ui.render.VigilFlame;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/** Paints the Vigil's candles: ivory wax floating in a ring, a wick catching, a flame in its colour, a line of smoke. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class VigilCandlesArt {

    private static final Color WAX = new Color(0xF4EEDD);
    private static final Color WAX_SHADE = new Color(0xB4AA98);
    private static final Color SMOKE = new Color(0xC8C6D4);
    private static final double WIDE = 0.16;
    private static final int SMOKE_BENDS = 8;
    private static final double EMBER = 0.35;
    private static final Color WICK = new Color(0x4A3528);

    private VigilCandlesArt() {
    }

    static void paint(Graphics2D g2, VigilCandlesDraw ring) {
        for (int i = 0; i < ring.flames().size(); i++) {
            double angle = ring.turn() + i * (EnemyEffects.TAU / ring.flames().size());
            if (Math.sin(angle) < 0 == ring.behind()) {
                double bob = 0.06 * ring.size() * Math.sin(ring.seconds() * 1.3 + i * 1.7);
                candle(g2, ring, i, ring.x() + Math.cos(angle) * ring.ring(), ring.y() + Math.sin(angle) * ring.ring() * VigilArt.TILT + bob);
            }
        }
    }

    private static void candle(Graphics2D g2, VigilCandlesDraw ring, int i, double x, double y) {
        VigilFlame flame = ring.flames().get(i);
        double size = ring.size();
        double w = size * WIDE;
        double tall = size * ring.tall();
        double top = y - tall;
        double neck = w * 0.86;
        double foot = w * 1.5;
        // The wax that ran down it has set round its foot.
        double set = y - Math.min(tall * 0.3, w * 0.9);
        Color color = VigilArt.colorOf(flame);
        double burns = Math.max(flame.lit(), EMBER * flame.catching());
        Color wax = BeingPainter.mix(WAX, color, 0.25 * flame.lit());
        Color shade = BeingPainter.mix(WAX_SHADE, color, 0.3 * flame.lit());
        g2.setColor(EnemyEffects.faded(wax, ring.alpha()));
        g2.fill(FlatShapes.polygon(new double[] {x - neck, top}, new double[] {x, top + w * 0.5}, new double[] {x, y + w},
                new double[] {x - foot, y + w * 0.3}, new double[] {x - w, set}));
        g2.setColor(EnemyEffects.faded(shade, ring.alpha()));
        g2.fill(FlatShapes.polygon(new double[] {x + neck, top}, new double[] {x, top + w * 0.5}, new double[] {x, y + w},
                new double[] {x + foot, y + w * 0.3}, new double[] {x + w, set}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(wax, Color.WHITE, 0.4), ring.alpha()));
        g2.fill(FlatShapes.diamond(x, top, neck, w * 0.5));
        g2.setColor(EnemyEffects.faded(WICK, ring.alpha()));
        g2.fill(FlatShapes.polygon(new double[] {x - w * 0.34, top + w * 0.12}, new double[] {x - w * 0.24, top - w * 1.5},
                new double[] {x + w * 0.3, top - w * 1.7}, new double[] {x + w * 0.34, top + w * 0.12}));
        if (burns > 0) {
            double leap = flame.lit() > 0 ? 0.6 + 0.4 * flame.lit() + 0.9 * Math.sin(Math.PI * flame.lit()) : 1;
            double beat = flame.lit() > 0 ? 1 : 0.8 + 0.2 * Math.sin(ring.seconds() * 14);
            Glows.paint(g2, x, top - size * 0.35, size * 1.35 * Math.sqrt(burns), color, 0.7 * burns * beat * ring.alpha());
            flame(g2, x, top, size * 0.95 * leap * (flame.lit() > 0 ? 1 : burns), color, ring.alpha(), ring.seconds() + i);
        }
        if (flame.smoke() < 1f) {
            smoke(g2, ring, x, top, flame.smoke());
        }
    }

    /** A flame {@code h} tall, its point leaning as it flickers. */
    static void flame(Graphics2D g2, double x, double y, double h, Color color, double alpha, double seconds) {
        double w = h * 0.27;
        double lean = h * 0.1 * Math.sin(seconds * 5.3) + h * 0.05 * Math.sin(seconds * 12.1);
        double[] tip = {x + lean, y - h};
        double[] foot = {x, y};
        g2.setColor(EnemyEffects.faded(color, 0.95 * alpha));
        g2.fill(FlatShapes.polygon(foot, new double[] {x - w, y - h * 0.3}, tip, new double[] {x + w, y - h * 0.3}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, 0.8), alpha));
        g2.fill(FlatShapes.polygon(new double[] {x, y - h * 0.04}, new double[] {x - w * 0.55, y - h * 0.28},
                new double[] {x + lean * 0.6, y - h * 0.68}, new double[] {x + w * 0.55, y - h * 0.28}));
    }

    /** The line of smoke off a wick, {@code gone} of the way off. */
    private static void smoke(Graphics2D g2, VigilCandlesDraw ring, double x, double y, double gone) {
        Stroke stroke = g2.getStroke();
        double tall = ring.size() * 2.6;
        Path2D.Double line = new Path2D.Double();
        double from = Easing.inOut(0.3, 1, gone);
        double to = Easing.out(gone * 1.8);
        for (int k = 0; k <= SMOKE_BENDS; k++) {
            double up = from + (to - from) * k / SMOKE_BENDS;
            double bent = x + Math.sin(up * 7 + x) * ring.size() * 0.14 * up;
            FlatShapes.to(line, bent, y - up * tall);
        }
        g2.setStroke(new BasicStroke((float) (ring.size() * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SMOKE, 0.85 * (1 - gone) * ring.alpha()));
        g2.draw(line);
        g2.setStroke(stroke);
    }
}
