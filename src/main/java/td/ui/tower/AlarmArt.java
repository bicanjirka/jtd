package td.ui.tower;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.TowerLooks;
import td.ui.render.LaneEndDraw;
import td.ui.render.TowerLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * What an Aerie's Alarm shows beside its own lit window: the lanes' ends it lights, in the Aerie's colour, whichever of
 * its looks sounds it, since one band stands for every Aerie that hears it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AlarmArt {

    /** How strongly a lit lane's end covers the ground at its full light. */
    private static final float BAND_ALPHA = 0.38f;

    private AlarmArt() {
    }

    /** One flat band along the lane's end, its ends round. */
    static void laneEnd(Graphics2D g2, LaneEndDraw end) {
        List<Vec2> points = end.points();
        Path2D.Float line = new Path2D.Float(Path2D.WIND_NON_ZERO, points.size());
        line.moveTo(points.getFirst().x(), points.getFirst().y());
        for (int i = 1; i < points.size(); i++) {
            line.lineTo(points.get(i).x(), points.get(i).y());
        }
        Color was = g2.getColor();
        Stroke stroke = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(TowerLooks.color(TowerLook.AERIE), Math.round(255 * BAND_ALPHA * end.strength())));
        g2.setStroke(new BasicStroke(end.width(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
        g2.setStroke(stroke);
        g2.setColor(was);
    }
}
