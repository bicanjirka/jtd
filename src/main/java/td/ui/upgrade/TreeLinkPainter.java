package td.ui.upgrade;

import td.tower.upgrade.UpgradeNode;
import td.ui.paint.Hud;
import td.ui.upgrade.UpgradeHighlight.Mark;
import td.ui.upgrade.UpgradeNodeState.Look;
import td.ui.upgrade.UpgradeTreeLayout.Frame;
import td.ui.upgrade.UpgradeTreeLayout.Link;
import td.ui.upgrade.UpgradeTreeLayout.Point;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Map;

/** Paints what ties nodes together: the link from a node to the one that needs it, and the frame around a cluster. */
final class TreeLinkPainter {

    private static final Color LINK_IDLE = new Color(74, 74, 78);
    private static final Color LINK_LIT = new Color(163, 163, 167);
    private static final Color LINK_OUT = new Color(46, 46, 48);
    private static final Color FRAME_IDLE = new Color(88, 88, 92);
    private static final Color FRAME_TAKEN = new Color(142, 142, 146);
    /** A cluster's name, titling its frame as a panel's title does its border. */
    private static final Font FRAME_FONT = Hud.CAPTION_FONT;

    private TreeLinkPainter() {
    }

    static void paintLink(Graphics2D g, Link link, Map<UpgradeNode, UpgradeNodeState> states,
                          UpgradeHighlight highlight) {
        Path2D.Float path = new Path2D.Float();
        List<Point> points = link.path();
        path.moveTo(points.getFirst().x(), points.getFirst().y());
        points.subList(1, points.size()).forEach(point -> path.lineTo(point.x(), point.y()));
        g.setColor(UpgradeTreeInk.BAND_FILL);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(path);
        Color color = LINK_IDLE;
        Stroke stroke = new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
        if (highlight.any(link.to(), Mark.DROP)) {
            color = UpgradeTreeInk.DROP;
            stroke = UpgradeTreeInk.dashed(2f, 4f, 4f);
        } else if (highlight.any(link.to(), Mark.PATH)) {
            color = UpgradeTreeInk.WHITE;
        } else if (UpgradeNodeState.anyOwned(link.from().nodes(), states)) {
            color = LINK_LIT;
        } else if (link.to().nodes().stream().allMatch(node -> isOut(states.get(node).look()))) {
            color = LINK_OUT;
        }
        g.setColor(color);
        g.setStroke(stroke);
        g.draw(path);
    }

    /** The cluster's box: solid once one of its members is {@code taken}, dashed while the pick is open. */
    static void paintFrame(Graphics2D g, Frame frame, boolean taken) {
        Shape box = new RoundRectangle2D.Float(frame.box().left(), frame.box().top(), frame.box().right() - frame.box().left(),
                frame.box().bottom() - frame.box().top(), 16f, 16f);
        g.setColor(UpgradeTreeInk.BAND_FILL);
        g.fill(box);
        g.setColor(taken ? FRAME_TAKEN : FRAME_IDLE);
        g.setStroke(taken ? new BasicStroke(1f) : UpgradeTreeInk.dashed(1f, 4f, 3f));
        g.draw(box);
    }

    /** The frame's name over its top edge, painted after the nodes so a member's corner mark never hides it. */
    static void paintFrameName(Graphics2D g, Frame frame) {
        g.setFont(FRAME_FONT);
        String name = frame.cluster().name();
        float width = g.getFontMetrics().stringWidth(name);
        g.setColor(UpgradeTreeInk.BAND_FILL);
        g.fill(new Rectangle2D.Float(frame.box().left() + 5f, frame.box().top() - 6f, width + 6f, 11f));
        g.setColor(UpgradeTreeInk.GLOSS);
        g.drawString(name, frame.box().left() + 8f, frame.box().top() + 4f);
    }

    private static boolean isOut(Look look) {
        return look == Look.LOCKED_OUT || look == Look.SWITCHABLE;
    }
}
