package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EnemyLook;
import td.ui.render.LongWinterBossDraw;
import td.ui.render.WinterBoardDraw;
import td.ui.render.WinterDraw;
import td.ui.render.WinterSpikesDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Paints the Long Winter's winter in flat planes of ice, a lit one beside a dark one, and the spring after it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LongWinterArt {

    private static final Color LIT = new Color(0xD6F0FF);
    private static final Color SHADE = new Color(0x5C97CC);
    private static final Color DEEP = BossLooks.of(EnemyLook.LONG_WINTER).dark();
    private static final Color STEM = new Color(0x4FA85A);
    private static final Color LEAF = new Color(0x7CCF6E);
    private static final Color HEART = new Color(0xF2A93B);
    private static final Color[] PETALS = {new Color(0xFFF4F8), new Color(0xE7A8F0), new Color(0xFFD95E)};
    /** The frost's crystals: how far apart their roots are, and how long the longest is, in cells. */
    private static final double ROOTS = 0.8;
    private static final double LONGEST = 3.4;
    private static final int TAILS = 14;
    private static final int SHEET_POINTS = 9;
    /** A crystal of ice: its width, its height and how far its tip leans. */
    private record Crystal(double wide, double tall, double lean) {
    }

    /** A crystal at a place. */
    private record Grown(double x, double y, Crystal crystal) {
    }

    /** The crystals it freezes into, the farthest first, as shares of its reach. */
    private static final List<Grown> STATUE = List.of(
            new Grown(-0.22, -0.1, new Crystal(0.4, 0.72, -0.16)),
            new Grown(0.24, -0.1, new Crystal(0.4, 0.66, 0.2)),
            new Grown(0, -0.05, new Crystal(0.6, 1, 0.02)),
            new Grown(-0.34, 0.06, new Crystal(0.32, 0.45, -0.2)),
            new Grown(0.36, 0.07, new Crystal(0.3, 0.42, 0.24)),
            new Grown(-0.1, 0.13, new Crystal(0.38, 0.5, -0.07)),
            new Grown(0.14, 0.15, new Crystal(0.32, 0.38, 0.1)));
    /** When in its freezing the cracks begin, and how many there are. */
    private static final double CRACKS_FROM = 0.5;
    private static final int CRACKS = 7;
    private static final int FLOWERS = 21;
    private static final int PETALS_EACH = 5;

    private LongWinterArt() {
    }

    static void paintOf(Graphics2D g2, LongWinterBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case WinterDraw winter -> paint(g2, winter);
            case WinterBoardDraw board -> paint(g2, board, scale);
            case WinterSpikesDraw spikes -> paintSpikes(g2, spikes);
        }
    }

    static void paint(Graphics2D g2, WinterDraw draw) {
        switch (draw.piece()) {
            case SHEET -> paintSheet(g2, draw);
            case STATUE -> paintStatue(g2, draw);
            case SPRING -> paintSpring(g2, draw);
        }
    }

    static void paint(Graphics2D g2, WinterBoardDraw draw, int scale) {
        switch (draw.piece()) {
            case FROST -> paintFrost(g2, draw, scale);
            case WIND -> paintWind(g2, draw, scale);
        }
    }

    static void paintSpikes(Graphics2D g2, WinterSpikesDraw draw) {
        for (WinterSpikesDraw.Spike spike : draw.spikes()) {
            double h = spike.height();
            double lean = (Noise.of(spike.seed() + 3) - 0.5) * 0.7 * h;
            crystal(g2, spike.x(), spike.y(), new Crystal(h * 0.5, h, lean), 0.95 * draw.alpha());
            crystal(g2, spike.x() - lean * 0.6, spike.y() + h * 0.12, new Crystal(h * 0.34, h * 0.5, -lean * 1.4), 0.95 * draw.alpha());
        }
    }

    /** A crystal with its foot at a point. */
    private static void crystal(Graphics2D g2, double x, double y, Crystal ice, double alpha) {
        double half = ice.wide() / 2;
        double[] foot = {x, y + half * 0.3};
        double[] left = {x - half + ice.lean() * 0.3, y - ice.tall() * 0.35};
        double[] right = {x + half + ice.lean() * 0.3, y - ice.tall() * 0.4};
        double[] ridge = {x + half * 0.1 + ice.lean() * 0.3, y - ice.tall() * 0.28};
        double[] tip = {x + ice.lean(), y - ice.tall()};
        g2.setColor(EnemyEffects.faded(LIT, alpha));
        g2.fill(FlatShapes.polygon(foot, left, tip, ridge));
        g2.setColor(EnemyEffects.faded(SHADE, alpha));
        g2.fill(FlatShapes.polygon(foot, ridge, tip, right));
    }

    private static void paintSheet(Graphics2D g2, WinterDraw draw) {
        Path2D.Double wide = BossShapes.jagged(draw.x(), draw.y(), draw.reach(), SHEET_POINTS, 0.66);
        g2.setColor(EnemyEffects.faded(DEEP, 0.55 * draw.alpha()));
        g2.fill(wide);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (draw.reach() * 0.03)));
        g2.setColor(EnemyEffects.faded(LIT, 0.6 * draw.alpha()));
        g2.draw(wide);
        g2.setStroke(stroke);
        g2.setColor(EnemyEffects.faded(SHADE, 0.5 * draw.alpha()));
        g2.fill(BossShapes.jagged(draw.x(), draw.y(), draw.reach() * 0.75, SHEET_POINTS, 0.4));
    }

    // The whole board

    /** One picture for each edge, which comes in over the board as winter grows. */
    private static void paintFrost(Graphics2D g2, WinterBoardDraw draw, int scale) {
        if (draw.grown() <= 0f) {
            return;
        }
        Shape clip = g2.getClip();
        g2.clip(new Rectangle2D.Float(0, 0, draw.width(), draw.height()));
        double depth = LONGEST * scale;
        float out = (float) (depth * (1 - draw.grown()));
        Edge across = new Edge(true, draw.width(), scale, 1);
        Edge down = new Edge(false, draw.height(), scale, 1);
        Stamps.paint(g2, across, 0, -out, 0, 0, across.length(), depth, across::paint);
        Stamps.paint(g2, across.far(), 0, draw.height() + out, 0, -depth, across.length(), 0, across.far()::paint);
        Stamps.paint(g2, down, -out, 0, 0, 0, depth, down.length(), down::paint);
        Stamps.paint(g2, down.far(), draw.width() + out, 0, -depth, 0, 0, down.length(), down.far()::paint);
        g2.setClip(clip);
    }

    /**
     * The crystals in from one edge of a board.
     *
     * @param across whether the edge runs across the board, or down it
     * @param into   the way into the board from it: up the axis it does not run along, or down
     */
    private record Edge(boolean across, float length, int cell, int into) {

        Edge far() {
            return new Edge(this.across, this.length, this.cell, -1);
        }

        void paint(Graphics2D g2) {
            Path2D.Double lit = new Path2D.Double();
            Path2D.Double shade = new Path2D.Double();
            double step = ROOTS * this.cell;
            int seed = (this.across ? 200 : 300) + this.into * 50;
            for (int i = 0; i * step < this.length; i++) {
                double along = Math.min(this.length, (i + Noise.of(seed + i) * 0.7) * step);
                double corner = Math.abs(2 * along / this.length - 1);
                double far = LONGEST * this.cell * (0.16 + 0.84 * corner * corner * corner) * (0.45 + 0.55 * Noise.of(seed + i + 500));
                double half = step * (0.45 + 0.3 * Noise.of(seed + i + 900));
                double tip = along + (along < this.length / 2 ? 1 : -1) * far * 0.5 * corner;
                double[] root = this.at(along, 0);
                lit.append(FlatShapes.polygon(this.at(along - half, 0), this.at(tip, far), root), false);
                shade.append(FlatShapes.polygon(root, this.at(tip, far), this.at(along + half, 0)), false);
            }
            g2.setColor(EnemyEffects.faded(SHADE, 0.42));
            g2.fill(shade);
            g2.setColor(EnemyEffects.faded(LIT, 0.38));
            g2.fill(lit);
        }

        private double[] at(double along, double far) {
            return this.across ? new double[] {along, far * this.into} : new double[] {far * this.into, along};
        }
    }

    /** Tails of snow that drift across all of it, each bent like the wind. */
    private static void paintWind(Graphics2D g2, WinterBoardDraw draw, int cell) {
        int tails = (int) Math.round(TAILS * draw.grown());
        double wide = draw.width() + 8 * cell;
        for (int i = 0; i < tails; i++) {
            double reach = cell * (2.2 + 2.6 * Noise.of(i + 12));
            double at = EnemyEffects.frac(Noise.of(i) + draw.seconds() * (0.035 + 0.04 * Noise.of(i + 30)));
            double x = at * wide - 2 * cell;
            double y = draw.height() * (Noise.of(i + 60) * 1.1 - 0.1) + at * cell * 3;
            double bend = cell * 0.5 * Math.sin(draw.seconds() * 0.5 + i) - cell * 0.6;
            double thick = cell * (0.04 + 0.05 * Noise.of(i + 80));
            Path2D.Double tail = new Path2D.Double();
            tail.moveTo(x, y);
            tail.quadTo(x - reach * 0.5, y + bend - thick, x - reach, y - cell * 0.5);
            tail.quadTo(x - reach * 0.5, y + bend + thick, x, y);
            g2.setColor(EnemyEffects.faded(Color.WHITE, 0.22 + 0.3 * draw.grown()));
            g2.fill(tail);
        }
    }

    // Its end

    /** Crystals close over it, and cracks of light run through them. */
    private static void paintStatue(Graphics2D g2, WinterDraw draw) {
        double t = draw.share();
        double r = draw.reach();
        double cracked = Easing.clamp01((t - CRACKS_FROM) / (1 - CRACKS_FROM));
        Glows.paint(g2, draw.x(), draw.y() - r * 0.4, r * (0.8 + 0.5 * cracked), LIT, 0.35 + 0.65 * cracked * cracked);
        double shake = cracked * cracked * r * 0.03 * Math.sin(t * 160);
        for (int i = 0; i < STATUE.size(); i++) {
            double up = Easing.out(t * 4 - i * 0.12);
            if (up > 0) {
                Grown at = STATUE.get(i);
                Crystal whole = at.crystal();
                crystal(g2, draw.x() + at.x() * r + shake, draw.y() + at.y() * r,
                        new Crystal(whole.wide() * r, whole.tall() * r * up, whole.lean() * r * up), 0.93);
            }
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (r * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.WHITE);
        double far = r * 0.17 * Math.min(1, cracked * 1.4);
        for (int i = 0; i < CRACKS && cracked > 0; i++) {
            double x = draw.x();
            double y = draw.y() - r * 0.42;
            double angle = i * EnemyEffects.TAU / CRACKS + 0.4;
            for (int k = 0; k < 2; k++) {
                double bent = angle + (Noise.of(i * 3 + k) - 0.5) * 1.3;
                double toX = x + Math.cos(bent) * far;
                double toY = y + Math.sin(bent) * far * 1.5;
                g2.draw(new Line2D.Double(x, y, toX, toY));
                x = toX;
                y = toY;
            }
        }
        g2.setStroke(stroke);
    }

    /** The light of its bursting, then flowers that come up one after another, and fade. */
    private static void paintSpring(Graphics2D g2, WinterDraw draw) {
        double t = draw.share();
        double r = draw.reach();
        Glows.paint(g2, draw.x(), draw.y() - r * 0.2, r * 2, Color.WHITE, Easing.clamp01(1 - t / 0.1));
        double left = 1 - Easing.inOut(0.85, 1, t);
        Glows.paint(g2, draw.x(), draw.y(), r * 1.2, PETALS[2], 0.28 * Easing.inOut(0.1, 0.4, t) * left);
        for (int i = 0; i < FLOWERS; i++) {
            double up = Easing.out((t - 0.16 - 0.3 * i / FLOWERS) / 0.1);
            if (up > 0) {
                double angle = i * 2.4;
                double far = r * Math.sqrt((i + 0.6) / FLOWERS) * (0.8 + 0.4 * Noise.of(i));
                flower(g2, draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.72, r * 0.12 * up,
                        BeingPainter.mix(PETALS[i % PETALS.length], Color.WHITE, 0.1), left);
            }
        }
    }

    /** A flower with its foot at a point. */
    private static void flower(Graphics2D g2, double x, double y, double size, Color petals, double alpha) {
        g2.setColor(EnemyEffects.faded(STEM, alpha));
        g2.fill(FlatShapes.polygon(new double[] {x, y}, new double[] {x - size * 0.9, y - size * 0.75},
                new double[] {x - size * 0.15, y - size * 0.6}, new double[] {x, y - size * 1.3}, new double[] {x + size * 0.15, y - size * 0.5}));
        g2.setColor(EnemyEffects.faded(LEAF, alpha));
        g2.fill(FlatShapes.polygon(new double[] {x, y}, new double[] {x + size * 0.95, y - size * 0.65},
                new double[] {x + size * 0.1, y - size * 0.6}));
        g2.setColor(EnemyEffects.faded(petals, alpha));
        double top = y - size * 1.3;
        for (int i = 0; i < PETALS_EACH; i++) {
            double a = i * EnemyEffects.TAU / PETALS_EACH - Math.PI / 2;
            g2.fill(FlatShapes.polygon(new double[] {x, top}, round(x, top, a - 0.5, size * 0.5), round(x, top, a, size * 0.75),
                    round(x, top, a + 0.5, size * 0.5)));
        }
        g2.setColor(EnemyEffects.faded(HEART, alpha));
        double h = size * 0.2;
        g2.fill(FlatShapes.polygon(new double[] {x - h, top}, new double[] {x, top - h}, new double[] {x + h, top}, new double[] {x, top + h}));
    }

    private static double[] round(double x, double y, double angle, double far) {
        return new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far};
    }
}
