package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/** The light that lies still on the ground: before the city's open gate, or round the queen's amber once it is open. */
final class HiveLights {

    /** Over so many rounds before the last one the amber lights more ground each round, and none once she has gone out. */
    private static final int NEARING = 3;
    private static final Color GATE = new Color(0xC58A3A);
    /** In cells: how far the gate's light falls along the road, and how far to its sides. */
    private static final double SPILL_LONG = 3.4;
    private static final double SPILL_WIDE = 0.46;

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
            spill(g, this.map.roads().main());
        }
    }

    /** Light out of the gate {@code road} begins in: it lies along the road, on its strip alone, and is gone before it bends. */
    private static void spill(Graphics2D g, HiveRoads.Road road) {
        Vec2 gate = road.line().getFirst();
        Vec2 on = road.line().get(1);
        AffineTransform along = AffineTransform.getTranslateInstance(gate.x(), gate.y());
        along.rotate(on.x() - gate.x(), on.y() - gate.y());
        along.scale(SPILL_LONG, SPILL_WIDE);
        Area lit = new Area(along.createTransformedShape(new Ellipse2D.Double(-1, -1, 2, 2)));
        lit.intersect(new Area(HiveStrips.worn(road)));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(), 1, new Point2D.Double(), new float[] {0, 0.25f, 0.5f, 0.75f, 1},
                new Color[] {faded(GATE, 0.2), faded(GATE, 0.165), faded(GATE, 0.095), faded(GATE, 0.03), faded(GATE, 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE, MultipleGradientPaint.ColorSpaceType.SRGB, along));
        g.fill(lit);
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
