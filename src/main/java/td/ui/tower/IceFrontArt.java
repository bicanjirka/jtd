package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.render.IceFrontDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Path2D;

/**
 * A front of ice going out over the ground: clumps of shards of the ice standing along its edge, each a fan with its
 * longest in the middle, their points on the edge, and a thin bright line where it strikes. Each clump keeps its place
 * round the centre as the front grows, and more grow in between, so the front thickens evenly instead of crawling round.
 * Only clumps on the board are drawn: the front goes on past it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class IceFrontArt {

    /** The places round the centre a clump may stand at, and the fewest and most shards in a clump. */
    private static final int PLACES = 1024;
    private static final int FEWEST = 2;
    private static final int SHARDS = 4;
    /** A clump's roots stand this far apart along the edge, in cells. */
    private static final double SPREAD_CELLS = 0.06;
    /** Clumps stand about this far apart along the front, in cells. */
    private static final double APART_CELLS = 0.32;
    /** As many clumps as this show from the first, so the front is ice as it leaves the tower. */
    private static final int FIRST = 8;
    /** A clump grows in over this share of the front's growth since it began to show. */
    private static final double GROWS_IN = 0.2;
    /** A clump's middle shard reaches out toward the edge between these lengths, and is this wide at its root, in cells. */
    private static final double SHORTEST = 0.32;
    private static final double LONGEST = 0.42;
    private static final double ROOT_CELLS = 0.11;
    /** A side shard is at least this share of the longest, and the clump fans out by up to this, in radians. */
    private static final double SIDE = 0.65;
    private static final double FAN = 0.4;
    private static final float EDGE_CELLS = 0.045f;
    private static final double EDGE_LIT = 0.6;
    /** The band of ice the crystals root in, behind the edge, this wide, in cells. */
    private static final float BAND_CELLS = 0.14f;
    /** The edge is drawn in straight steps this long, in cells, and never fewer than so many round. */
    private static final double STEP_CELLS = 0.25;
    private static final int MIN_STEPS = 24;
    private static final double LIT = 0.3;
    private static final double SHADED = 0.35;

    private IceFrontArt() {
    }

    static void paint(Graphics2D g2, IceFrontDraw front) {
        double radius = front.radius();
        if (radius <= 0) {
            return;
        }
        double unit = front.unit();
        double cx = front.centerX();
        double cy = front.centerY();
        // How many of the places show at this radius: more as the front grows long.
        double shown = Math.min(1, Math.max(FIRST, 2 * Math.PI * radius / (APART_CELLS * unit)) / PLACES);
        Rectangle clip = g2.getClipBounds();
        double margin = LONGEST * unit;
        Path2D.Double lit = new Path2D.Double();
        Path2D.Double shaded = new Path2D.Double();
        for (int c = 0; c < PLACES; c++) {
            double h = TowerLifeArt.hash(31, c);
            if (h >= shown) {
                continue;
            }
            double middle = (c + 0.5) * 2 * Math.PI / PLACES;
            double edgeX = cx + Math.cos(middle) * radius;
            double edgeY = cy + Math.sin(middle) * radius;
            if (clip != null && (edgeX < clip.x - margin || edgeX > clip.x + clip.width + margin
                    || edgeY < clip.y - margin || edgeY > clip.y + clip.height + margin)) {
                continue;
            }
            double grown = Math.min(1, (shown - h) / (shown * GROWS_IN));
            double deep = Math.min(radius, LONGEST * unit);
            double longest = deep * (SHORTEST / LONGEST + (1 - SHORTEST / LONGEST) * TowerLifeArt.hash(37, c)) * grown;
            // Rooted in the band of ice the front drags behind it and pointing out the way it goes, the longest reaching
            // its edge, the rest short of it and leaning apart unevenly: ice breaking outward, not teeth turned inward.
            double baseX = cx + Math.cos(middle) * (radius - deep);
            double baseY = cy + Math.sin(middle) * (radius - deep);
            int shards = FEWEST + (int) (TowerLifeArt.hash(47, c) * (SHARDS - FEWEST + 1));
            double tilt = (TowerLifeArt.hash(53, c) - 0.5) * FAN;
            for (int s = 0; s < shards; s++) {
                double h1 = TowerLifeArt.hash(41, c * SHARDS + s);
                double h2 = TowerLifeArt.hash(43, c * SHARDS + s);
                double off = shards == 1 ? 0 : (s / (shards - 1.0) - 0.5) * 2;
                double length = s == shards / 2 ? longest : longest * (SIDE + (1 - SIDE) * h1);
                double lean = middle + tilt + off * FAN * (0.6 + 0.8 * h2);
                double rootX = baseX - Math.sin(middle) * off * SPREAD_CELLS * unit;
                double rootY = baseY + Math.cos(middle) * off * SPREAD_CELLS * unit;
                double tipX = rootX + Math.cos(lean) * length;
                double tipY = rootY + Math.sin(lean) * length;
                double wide = ROOT_CELLS * unit * (0.75 + 0.25 * h1) * (0.5 + 0.5 * grown);
                double[] tip = {tipX, tipY};
                double[] root = {rootX, rootY};
                double[] left = {rootX - Math.sin(lean) * wide, rootY + Math.cos(lean) * wide};
                double[] right = {rootX + Math.sin(lean) * wide, rootY - Math.cos(lean) * wide};
                lit.append(FlatShapes.polygon(tip, left, root), false);
                shaded.append(FlatShapes.polygon(tip, right, root), false);
            }
        }
        Color ice = EffectLooks.color(front.ice());
        double band = Math.min(radius, BAND_CELLS * unit);
        double inner = Math.max(band / 2, radius - Math.min(radius, LONGEST * unit));
        g2.setColor(BeingPainter.mix(ice, Color.BLACK, SHADED));
        g2.setStroke(new BasicStroke((float) band));
        g2.draw(arcOnBoard(cx, cy, inner, clip, margin, unit));
        g2.setColor(BeingPainter.mix(ice, Color.WHITE, LIT));
        g2.fill(lit);
        g2.setColor(BeingPainter.mix(ice, Color.BLACK, SHADED));
        g2.fill(shaded);
        g2.setColor(BeingPainter.mix(ice, Color.WHITE, EDGE_LIT));
        g2.setStroke(new BasicStroke((float) Math.max(1, EDGE_CELLS * unit)));
        g2.draw(arcOnBoard(cx, cy, radius, clip, margin, unit));
    }

    /**
     * The stretches of the circle round ({@code cx}, {@code cy}) that lie within {@code margin} of {@code clip}, as short
     * straight steps: a stroke of the whole circle, most of it off the board, costs far more than what shows.
     */
    private static Path2D arcOnBoard(double cx, double cy, double radius, Rectangle clip, double margin, double unit) {
        int steps = Math.max(MIN_STEPS, (int) Math.ceil(2 * Math.PI * radius / (STEP_CELLS * unit)));
        Path2D.Double arc = new Path2D.Double();
        boolean drawing = false;
        for (int k = 0; k <= steps; k++) {
            double angle = k * 2 * Math.PI / steps;
            double x = cx + Math.cos(angle) * radius;
            double y = cy + Math.sin(angle) * radius;
            boolean shows = clip == null || x >= clip.x - margin && x <= clip.x + clip.width + margin
                    && y >= clip.y - margin && y <= clip.y + clip.height + margin;
            if (shows && drawing) {
                arc.lineTo(x, y);
            } else if (shows) {
                arc.moveTo(x, y);
            }
            drawing = shows;
        }
        return arc;
    }
}
