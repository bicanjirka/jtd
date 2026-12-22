package td.ui.tower;

import td.ui.paint.HandMarks;
import td.ui.paint.SceneLight;
import td.ui.render.TowerDepartDraw;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints a tower leaving its cell: the ground opens under its footing while its barrel turns away, it is let down into
 * the dark whole, and the ground closes over it from the edge in.
 */
final class TowerDepartureArt {

    /** The opening is there almost at once; the tower goes down, darkening as it does; then the ground closes. */
    private static final Beat OPENS = new Beat(0, 0.12);
    private static final Beat SINKS = new Beat(0.2, 0.58);
    private static final Beat DARKENS = new Beat(0.2, 0.56);
    private static final Beat CLOSES = new Beat(0.36, 0.76);
    /**
     * Before it sinks a barrel turns away from the viewer, so that a long one goes down through the opening and never over
     * the ground beside it.
     */
    private static final Beat TURNS = new Beat(0, 0.2);
    private static final double HEADING = -Math.PI / 2;
    /** How deep the lowest tower goes, in cells; a taller one or a longer barrel goes as deep as hides it. */
    private static final double DEPTH_LEAST = 0.95;
    /** How far the opening stands out round the footing, in cells. */
    private static final double GAP = 0.05;
    private static final Color DARK = new Color(0x17151e);
    private static final Color WALL = new Color(0x34323f);
    private static final Color LIP = new Color(0x4b4956);
    private static final double LIP_WIDE = 0.03;
    /** How much of the opening's far wall is seen, in cells. */
    private static final double WALL_SEEN = 0.13;

    /** How far to either side of the opening's middle, and how high over it, a tower is seen above the ground, in cells. */
    private static final double OVER_WIDE = 2;
    private static final double OVER_HIGH = 3;

    private TowerDepartureArt() {
    }

    static void paint(Graphics2D g2, TowerDepartDraw depart, int scale, SceneLight light) {
        double p = depart.progress();
        TowerSpriteDraw tower = depart.tower();
        double r = (WorkFooting.reach(tower.tier()) + GAP * OPENS.gone(p)) * CLOSES.left(p);
        if (r <= 0) {
            return;
        }
        float x = tower.centerX();
        float y = tower.centerY();
        Path2D.Double opening = HandMarks.eightSided(r);
        Area lip = new Area(HandMarks.eightSided(r + LIP_WIDE * OPENS.gone(p) * CLOSES.left(p)));
        double dark = DARKENS.gone(p);
        BlastPen.round(g2, x, y, scale, pen -> {
            pen.fill(lip, LIP, 1);
            pen.fill(opening, WALL, 1);
            pen.fill(floorOf(opening, r), DARK, 1);
        });
        if (dark < 1) {
            paintSinking(g2, tower, p, r, scale, light);
        }
        BlastPen.round(g2, x, y, scale, pen -> {
            // over the wall too, since what of the tower stands before it goes dark with the rest
            pen.fill(opening, DARK, dark);
            pen.fill(nearSideOf(lip, opening), LIP, 1);
        });
    }

    /** {@code tower} as far down as it is at {@code p}, seen over the ground and through an opening {@code r} cells wide. */
    private static void paintSinking(Graphics2D g2, TowerSpriteDraw tower, double p, double r, int scale, SceneLight light) {
        WorkDesign design = TowerWorks.designOf(tower.look());
        WorkAnchors anchors = TowerWorks.of(WorkPose.of(tower, design)).anchors();
        double deep = Math.max(DEPTH_LEAST, Math.max(TowerAnchors.LIFT * anchors.top(),
                anchors.muzzle() + TowerAnchors.LIFT * anchors.muzzleHeight()));
        float down = (float) (deep * SINKS.gone(p) * scale);
        double away = HEADING - tower.headingRadians();
        double turn = anchors.muzzle() > 0 ? TURNS.gone(p) * Math.atan2(Math.sin(away), Math.cos(away)) : 0;
        Shape clip = g2.getClip();
        if (down > 0) {
            g2.clip(seen(tower.centerX(), tower.centerY(), r, scale));
        }
        WorkSprites.paint(g2, tower.lowered(down, (float) (tower.headingRadians() + turn)), design, scale, light);
        g2.setClip(clip);
    }

    /** What of {@code opening} lies under its far wall. */
    private static Area floorOf(Path2D.Double opening, double r) {
        Area floor = new Area(opening);
        floor.intersect(new Area(opening).createTransformedArea(AffineTransform.getTranslateInstance(0, Math.min(WALL_SEEN, r / 2))));
        return floor;
    }

    /** The half of {@code lip} round {@code opening} toward the viewer, which hides what goes down behind it. */
    private static Area nearSideOf(Area lip, Path2D.Double opening) {
        Area near = new Area(lip);
        near.subtract(new Area(opening));
        near.intersect(new Area(new Rectangle2D.Double(-OVER_WIDE, 0, 2 * OVER_WIDE, OVER_WIDE)));
        return near;
    }

    /** What of a tower going down an opening {@code r} cells wide is seen: what is over the ground, and what shows in the opening. */
    private static Area seen(float x, float y, double r, int scale) {
        Area seen = new Area(HandMarks.eightSided(r * scale));
        seen.add(new Area(new Rectangle2D.Double(-OVER_WIDE * scale, -OVER_HIGH * scale, 2 * OVER_WIDE * scale, OVER_HIGH * scale)));
        seen.transform(AffineTransform.getTranslateInstance(x, y));
        return seen;
    }
}
