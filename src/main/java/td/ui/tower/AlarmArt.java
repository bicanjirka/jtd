package td.ui.tower;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Symbols;
import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;
import td.ui.render.AlarmBellDraw;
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
 * What an Aerie's Alarm shows: the bell by each Aerie it rings in, in that Aerie's own colour, and the lanes' ends it
 * lights, in the Aerie's.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AlarmArt {

    /** How strongly a lit lane's end covers the ground at its full light. */
    private static final float BAND_ALPHA = 0.38f;
    /** How far the bell leans toward white, so it reads over the Aerie's own body. */
    private static final float BELL_LIGHTER = 0.4f;

    private AlarmArt() {
    }

    static void bell(Graphics2D g2, AlarmBellDraw bell) {
        Symbols.bell(g2, Tones.toward(TowerLooks.color(bell.look()), Color.WHITE, BELL_LIGHTER), bell.x(), bell.y(),
                bell.height());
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
