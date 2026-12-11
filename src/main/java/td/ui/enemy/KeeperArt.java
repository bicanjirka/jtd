package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.KeeperBossDraw;
import td.ui.render.SandRiseDraw;
import td.ui.render.TimeTailDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;

/** Paints the Keeper's time: threads of sand along the lanes, and sand drawn back up into what fell. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeeperArt {

    private static final Color SAND = BossLooks.of(EnemyLook.KEEPER).light(false);
    private static final Color GRAIN = BeingPainter.mix(BossLooks.of(EnemyLook.KEEPER).lastLight(), Color.WHITE, 0.35);
    /** The soft band under a thread, as wide as this many threads. */
    private static final float BAND = 3.2f;
    private static final int RISING_GRAINS = 16;
    /** Spreads the grains round the column, so no two climb in line. */
    private static final double GOLDEN = 0.618034;
    /** How wide the sand lies on the ground as it starts to gather, and the column it gathers into, as shares of its reach. */
    private static final double SPREAD = 0.5;
    private static final double COLUMN = 0.16;

    private KeeperArt() {
    }

    static void paintOf(Graphics2D g2, KeeperBossDraw draw, int scale) {
        switch (draw) {
            case TimeTailDraw tail -> paintTail(g2, tail);
            case SandRiseDraw rise -> paintRise(g2, rise, scale);
        }
    }

    /** A soft band and a thin bright thread over it, both thinning to nothing at the far end, and the grain there. */
    private static void paintTail(Graphics2D g2, TimeTailDraw tail) {
        List<Vec2> line = tail.line();
        Stroke stroke = g2.getStroke();
        int segments = line.size() - 1;
        for (int i = 0; i < segments; i++) {
            float thin = 1f - (float) i / segments;
            Line2D.Double piece = new Line2D.Double(line.get(i).x(), line.get(i).y(), line.get(i + 1).x(), line.get(i + 1).y());
            g2.setStroke(new BasicStroke(tail.width() * BAND * thin, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(EnemyEffects.faded(SAND, 0.1 * tail.alpha()));
            g2.draw(piece);
            g2.setStroke(new BasicStroke(Math.max(1f, tail.width() * thin), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(EnemyEffects.faded(SAND, 0.7 * tail.alpha()));
            g2.draw(piece);
        }
        g2.setStroke(stroke);
        Vec2 end = line.getLast();
        float grain = tail.grain() * tail.alpha();
        Glows.paint(g2, end.x(), end.y(), tail.width() * 4, SAND, 0.3 * grain);
        double r = tail.width() * 1.1;
        g2.setColor(EnemyEffects.faded(GRAIN, grain));
        g2.fill(new Ellipse2D.Double(end.x() - r, end.y() - r, 2 * r, 2 * r));
    }

    /**
     * Grains lying round its foot climb into a column as tall as the body, the lowest first, and fade once it stands;
     * a pool of light under them goes out with them.
     */
    private static void paintRise(Graphics2D g2, SandRiseDraw rise, int scale) {
        float fade = 1f - (float) Math.pow(rise.share(), 3);
        Glows.paint(g2, rise.x(), rise.y(), rise.reach() * 0.6, SAND, 0.2 * fade * rise.alpha());
        double grain = Math.max(1.0, scale * 0.035);
        for (int i = 0; i < RISING_GRAINS; i++) {
            double turn = (i * GOLDEN % 1.0) * 2 * Math.PI;
            double height = (double) i / RISING_GRAINS;
            double climbed = Easing.inOut(Math.clamp(rise.share() * 1.6 - height * 0.6, 0.0, 1.0));
            double spread = rise.reach() * (SPREAD + (COLUMN - SPREAD) * climbed);
            double x = rise.x() + Math.cos(turn + rise.seconds() * 0.7) * spread * 0.5;
            double y = rise.y() + Math.sin(turn) * spread * 0.18 - climbed * height * rise.reach();
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? GRAIN : SAND, fade * rise.alpha()));
            g2.fill(new Ellipse2D.Double(x - grain, y - grain, 2 * grain, 2 * grain));
        }
    }
}
