package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.render.PlaceDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.function.ToDoubleFunction;

/**
 * The light that lies still on the ground: before the city's open gate, or round the queen's amber once it is open. In the stage
 * before the last round that of the amber is not in the relief, for it goes with her, in play.
 */
final class HiveLights {

    /** Over so many rounds up to the last one the amber lights more ground each round. */
    private static final int NEARING = 3;
    private static final Color GATE = new Color(0xC58A3A);
    /** In cells: how far the gate's light falls along the road, and how far to its sides. */
    private static final double SPILL_LONG = 3.4;
    private static final double SPILL_WIDE = 0.46;

    /** In cells, and of its full strength: how far the light swells as the amber opens, and how much. */
    private static final double SWELL_REACH = 3;
    private static final double SWELL = 0.3;

    private final HiveMap map;

    HiveLights(HiveMap map) {
        this.map = map;
    }

    void paint(Graphics2D g) {
        if (this.map.swarms() && !this.map.stage().isBeforeLast()) {
            this.map.all(LandmarkKind.CHAMBER).forEach(chamber -> this.amber(g, chamber, 1));
        }
        if (this.map.stage().act() == 0) {
            spill(g, this.map.roads().main());
        }
    }

    /**
     * Paints the amber's light as far as the one who waits in it has not left it in {@code place}, and how it swells as the amber
     * opens, as strongly as is {@code shown} there.
     */
    void paintChanging(Graphics2D g, PlaceDraw place, ToDoubleFunction<Landmark> shown) {
        double stays = this.map.stage().isBeforeLast() ? 1 - this.map.left(place) : 0;
        if (stays > 0) {
            this.map.all(LandmarkKind.CHAMBER).forEach(chamber -> this.amber(g, chamber, stays * shown.applyAsDouble(chamber)));
        }
        double swell = TurnTimes.turnsRoads(place) ? TurnTimes.amberSwell(place.scene().orElseThrow().seconds()) : 0;
        if (swell > 0) {
            for (Landmark chamber : this.map.all(LandmarkKind.CHAMBER)) {
                Vec2 at = HiveMap.middle(chamber);
                glow(g, at.x(), at.y(), SWELL_REACH, new Color(0xD08A28), swell * SWELL * shown.applyAsDouble(chamber));
            }
        }
    }

    private void amber(Graphics2D g, Landmark chamber, double shown) {
        int nearing = Math.max(0, NEARING + 1 + this.map.stage().past() - this.map.stage().rounds());
        Vec2 at = HiveMap.middle(chamber);
        glow(g, at.x(), at.y(), 2.1 + 0.45 * nearing, new Color(0xB87418), shown * (0.2 + 0.045 * nearing));
    }

    /** Light out of the gate {@code road} begins in: it lies along the road, on its strip alone, and is gone before it bends. */
    static void spill(Graphics2D g, HiveRoads.Road road) {
        Vec2 gate = road.line().getFirst();
        Vec2 on = road.line().get(1);
        AffineTransform along = AffineTransform.getTranslateInstance(gate.x(), gate.y());
        along.rotate(on.x() - gate.x(), on.y() - gate.y());
        along.scale(SPILL_LONG, SPILL_WIDE);
        Area lit = new Area(along.createTransformedShape(new Ellipse2D.Double(-1, -1, 2, 2)));
        lit.intersect(new Area(HiveStrips.worn(road)));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(), 1, new Point2D.Double(), new float[] {0, 0.25f, 0.5f, 0.75f, 1},
                new Color[] {faded(GATE, 0.16), faded(GATE, 0.135), faded(GATE, 0.08), faded(GATE, 0.03), faded(GATE, 0)},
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
