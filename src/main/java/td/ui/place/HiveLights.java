package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.List;

/** The light that lies still on the ground: before the city's open gate, or round the queen's amber once it is open. */
final class HiveLights {

    /** Over so many rounds before the last one the amber lights more ground each round, and none once she has gone out. */
    private static final int NEARING = 3;
    private static final Color GATE = new Color(0xC58A3A);
    /** In cells: how far the gate's light falls. */
    private static final double FAN = 2.6;

    private final HiveMap map;

    HiveLights(HiveMap map) {
        this.map = map;
    }

    void paint(Graphics2D g) {
        int left = this.map.stage().rounds() - this.map.stage().past();
        if (this.map.swarms() && left > 1) {
            int nearing = Math.max(0, NEARING + 1 - left);
            for (Landmark chamber : this.map.all(LandmarkKind.CHAMBER)) {
                Vec2 at = HiveMap.middle(chamber);
                glow(g, at.x(), at.y(), 2.1 + 0.45 * nearing, new Color(0xB87418), 0.2 + 0.045 * nearing);
            }
        }
        if (this.map.stage().act() == 0) {
            fan(g, this.map.roads().main().line());
        }
    }

    /** Light that falls out of the gate {@code road} begins in and widens along it. */
    private static void fan(Graphics2D g, List<Vec2> road) {
        Vec2 gate = road.getFirst();
        Vec2 on = road.get(1);
        double length = Math.hypot(on.x() - gate.x(), on.y() - gate.y());
        double wayX = (on.x() - gate.x()) / length;
        double wayY = (on.y() - gate.y()) / length;
        g.setPaint(new LinearGradientPaint(new Point2D.Double(gate.x(), gate.y()),
                new Point2D.Double(gate.x() + wayX * FAN, gate.y() + wayY * FAN), new float[] {0, 1},
                new Color[] {faded(GATE, 0.2), faded(GATE, 0)}));
        g.fill(FlatShapes.polygon(new double[] {gate.x() - wayY * 0.3, gate.y() + wayX * 0.3}, new double[] {gate.x() + wayY * 0.3, gate.y() - wayX * 0.3},
                new double[] {gate.x() + wayX * FAN + wayY * 0.8, gate.y() + wayY * FAN - wayX * 0.8},
                new double[] {gate.x() + wayX * FAN - wayY * 0.8, gate.y() + wayY * FAN + wayX * 0.8}));
    }

    private static void glow(Graphics2D g, double x, double y, double reach, Color color, double strength) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) reach, new float[] {0, 0.45f, 1},
                new Color[] {faded(color, strength), faded(color, strength * 0.45), faded(color, 0)}));
        g.fill(new Ellipse2D.Double(x - reach, y - reach, 2 * reach, 2 * reach));
    }

    private static Color faded(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(alpha * 255));
    }
}
