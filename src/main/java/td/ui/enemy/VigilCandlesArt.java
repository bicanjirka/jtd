package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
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

    private VigilCandlesArt() {
    }

    static void paint(Graphics2D g2, VigilCandlesDraw ring) {
        for (int i = 0; i < ring.flames().size(); i++) {
            double angle = ring.turn() + i * VigilArt.SIXTH;
            if (Math.sin(angle) < 0 == ring.behind()) {
                double bob = 0.06 * ring.size() * Math.sin(ring.seconds() * 1.3 + i * 1.7);
                candle(g2, ring, i, new double[] {ring.x() + Math.cos(angle) * ring.ring(),
                    ring.y() + Math.sin(angle) * ring.ring() * VigilArt.TILT + bob});
            }
        }
    }

    private static void candle(Graphics2D g2, VigilCandlesDraw ring, int i, double[] at) {
        VigilFlame flame = ring.flames().get(i);
        double size = ring.size();
        double w = size * WIDE;
        double top = at[1] - size * ring.tall();
        Color color = VigilArt.colorOf(flame);
        double burns = Math.max(flame.lit(), EMBER * flame.catching());
        Color wax = BeingPainter.mix(WAX, color, 0.25 * flame.lit());
        g2.setColor(EnemyEffects.faded(wax, ring.alpha()));
        g2.fill(BossShapes.polygon(new double[] {at[0] - w, top}, new double[] {at[0], top + w * 0.5}, new double[] {at[0], at[1] + w},
                new double[] {at[0] - w, at[1] + w * 0.4}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(WAX_SHADE, color, 0.3 * flame.lit()), ring.alpha()));
        g2.fill(BossShapes.polygon(new double[] {at[0] + w, top}, new double[] {at[0], top + w * 0.5}, new double[] {at[0], at[1] + w},
                new double[] {at[0] + w, at[1] + w * 0.4}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(wax, Color.WHITE, 0.4), ring.alpha()));
        g2.fill(BossShapes.polygon(new double[] {at[0] - w, top}, new double[] {at[0], top - w * 0.5}, new double[] {at[0] + w, top},
                new double[] {at[0], top + w * 0.5}));
        if (burns > 0) {
            double leap = flame.lit() > 0 ? 0.6 + 0.4 * flame.lit() + 0.9 * Math.sin(Math.PI * flame.lit()) : 1;
            double beat = flame.lit() > 0 ? 1 : 0.8 + 0.2 * Math.sin(ring.seconds() * 14);
            Glows.paint(g2, at[0], top - size * 0.35, size * 1.35 * Math.sqrt(burns), color, 0.7 * burns * beat * ring.alpha());
            flame(g2, new double[] {at[0], top, size * 0.95 * leap * (flame.lit() > 0 ? 1 : burns)}, color, ring.alpha(), ring.seconds() + i);
        }
        if (flame.smoke() < 1f) {
            smoke(g2, ring, new double[] {at[0], top}, flame.smoke());
        }
    }

    /** A flame: {@code at} its foot (x, y) and how tall it burns, its point leaning as it flickers. */
    static void flame(Graphics2D g2, double[] at, Color color, double alpha, double seconds) {
        double h = at[2];
        double w = h * 0.27;
        double lean = h * 0.1 * Math.sin(seconds * 5.3) + h * 0.05 * Math.sin(seconds * 12.1);
        double[] tip = {at[0] + lean, at[1] - h};
        double[] foot = {at[0], at[1]};
        g2.setColor(EnemyEffects.faded(color, 0.95 * alpha));
        g2.fill(BossShapes.polygon(foot, new double[] {at[0] - w, at[1] - h * 0.3}, tip, new double[] {at[0] + w, at[1] - h * 0.3}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, 0.8), alpha));
        g2.fill(BossShapes.polygon(new double[] {at[0], at[1] - h * 0.04}, new double[] {at[0] - w * 0.55, at[1] - h * 0.28},
                new double[] {at[0] + lean * 0.6, at[1] - h * 0.68}, new double[] {at[0] + w * 0.55, at[1] - h * 0.28}));
    }

    /** The line of smoke off a wick, {@code gone} of the way off. */
    private static void smoke(Graphics2D g2, VigilCandlesDraw ring, double[] at, double gone) {
        Stroke stroke = g2.getStroke();
        double tall = ring.size() * 2.6;
        Path2D.Double line = new Path2D.Double();
        double from = Easing.inOut(0.3, 1, gone);
        double to = Easing.out(gone * 1.8);
        for (int k = 0; k <= SMOKE_BENDS; k++) {
            double up = from + (to - from) * k / SMOKE_BENDS;
            double x = at[0] + Math.sin(up * 7 + at[0]) * ring.size() * 0.14 * up;
            if (k == 0) {
                line.moveTo(x, at[1] - up * tall);
            } else {
                line.lineTo(x, at[1] - up * tall);
            }
        }
        g2.setStroke(new BasicStroke((float) (ring.size() * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SMOKE, 0.85 * (1 - gone) * ring.alpha()));
        g2.draw(line);
        g2.setStroke(stroke);
    }
}
