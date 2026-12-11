package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.Stamps;
import td.ui.render.BlizzardDraw;
import td.ui.render.EffectLook;
import td.ui.render.FrostDraw;
import td.ui.render.FrostTrailDraw;
import td.ui.render.TowerIceDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;

/**
 * Paints the cold enemies lay on towers, in flat planes of ice: the block round a tower with the arc that tells how long
 * it holds, the frost that creeps to it, and a blizzard's sheet of snow and the wind over it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class FrostArt {

    private static final Color FROST = EffectLooks.color(EffectLook.FROST);
    private static final Color PALE = EffectLooks.tone(EffectLook.FROST, 0);
    private static final Color DEEP = new Color(0x2E5C96);
    private static final Color EDGE = new Color(0x0B1420);

    /** The block's corners, in cells from the tower's point: its foot, its shoulders, its top. */
    private static final double[] FOOT_LEFT = {-0.46, 0.22};
    private static final double[] FOOT = {-0.06, 0.5};
    private static final double[] FOOT_RIGHT = {0.46, 0.2};
    private static final double[] SHOULDER_LEFT = {-0.52, -0.3};
    private static final double[] SHOULDER = {-0.12, -0.14};
    private static final double[] SHOULDER_RIGHT = {0.5, -0.4};
    private static final double[] TOP_LEFT = {-0.3, -0.82};
    private static final double[] TOP = {0.04, -1.04};
    private static final double[] TOP_RIGHT = {0.32, -0.74};
    private static final int GROW_STEPS = 5;
    /** Where the arc that tells the time left runs round a block, and how wide, in cells. */
    private static final float ARC_RADIUS = 0.56f;
    private static final float ARC_Y = -0.16f;
    private static final float ARC_WIDTH = 0.055f;
    private static final int SHARDS = 7;

    /** A trail: how many bends it has, how far aside they lie and how wide it is at its root, in cells. */
    private static final int BENDS = 8;
    private static final float BEND = 0.24f;
    private static final float ROOT = 0.12f;
    private static final float BARB = 0.42f;
    private static final int RIME_SPIKES = 9;

    /** A blizzard: the corners of its sheet, its planes and its streaks of wind. */
    private static final int CORNERS = 26;
    private static final int PLANES = 13;
    private static final int STREAKS = 18;

    private record Block(boolean mirrored, int step, int scale) {
    }

    private record Sheet(float radius, int scale) {
    }

    private FrostArt() {
    }

    static void paint(Graphics2D g2, FrostDraw draw, int scale) {
        switch (draw) {
            case TowerIceDraw ice -> ice(g2, ice, scale);
            case FrostTrailDraw trail -> trail(g2, trail, scale);
            case BlizzardDraw blizzard -> {
                switch (blizzard.layer()) {
                    case SNOW -> snow(g2, blizzard, scale);
                    case WIND -> wind(g2, blizzard, scale);
                }
            }
        }
    }

    // The ice round a tower

    private static void ice(Graphics2D g2, TowerIceDraw ice, int scale) {
        if (ice.fallen() > 0f) {
            shards(g2, ice, scale);
            return;
        }
        int step = Math.clamp((int) Math.ceil(ice.grown() * GROW_STEPS), 1, GROW_STEPS);
        Block block = new Block(ice.seed() % 2 == 0, step, scale);
        Stamps.paint(g2, block, ice.x(), ice.y(), -0.6 * scale, -1.12 * scale, 0.6 * scale, 0.58 * scale, g -> block(g, block));
        if (ice.left() > 0f) {
            arc(g2, ice, scale);
        }
    }

    private static void block(Graphics2D g, Block block) {
        double up = (double) block.step() / GROW_STEPS;
        g.scale(block.mirrored() ? -block.scale() : block.scale(), block.scale());
        g.translate(0, FOOT[1] * (1 - up));
        g.scale(1, up);
        Color lit = block.mirrored() ? FROST : PALE;
        Color dim = block.mirrored() ? PALE : FROST;
        fill(g, ColorAlpha.withAlpha(BeingPainter.mix(lit, DEEP, 0.1), 130), FOOT_LEFT, SHOULDER_LEFT, TOP_LEFT, SHOULDER, FOOT);
        fill(g, ColorAlpha.withAlpha(BeingPainter.mix(dim, DEEP, 0.55), 150), FOOT, SHOULDER, TOP_RIGHT, SHOULDER_RIGHT, FOOT_RIGHT);
        fill(g, ColorAlpha.withAlpha(BeingPainter.mix(PALE, Color.WHITE, 0.6), 170), TOP_LEFT, TOP, TOP_RIGHT, SHOULDER);
        g.setStroke(new BasicStroke(0.045f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(Color.WHITE, 235));
        g.draw(polygon(FOOT_LEFT, SHOULDER_LEFT, TOP_LEFT, TOP, TOP_RIGHT, SHOULDER_RIGHT, FOOT_RIGHT, FOOT));
        g.setStroke(new BasicStroke(0.03f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double ridges = line(TOP_LEFT, SHOULDER, FOOT);
        ridges.append(line(SHOULDER, TOP_RIGHT), false);
        g.setColor(ColorAlpha.withAlpha(Color.WHITE, 190));
        g.draw(ridges);
    }

    private static void arc(Graphics2D g2, TowerIceDraw ice, int scale) {
        float r = ARC_RADIUS * scale;
        float y = ice.y() + ARC_Y * scale;
        Arc2D.Float arc = new Arc2D.Float(ice.x() - r, y - r, 2 * r, 2 * r, 90f, 360f * ice.left(), Arc2D.OPEN);
        g2.setStroke(new BasicStroke(ARC_WIDTH * 2 * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(EDGE, 150));
        g2.draw(arc);
        g2.setStroke(new BasicStroke(ARC_WIDTH * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(PALE);
        g2.draw(arc);
    }

    /** The block broken into splinters that fly off it and drop. */
    private static void shards(Graphics2D g2, TowerIceDraw ice, int scale) {
        float gone = ice.fallen();
        for (int i = 0; i < SHARDS; i++) {
            double angle = (i + noise(ice.seed(), i)) * 2 * Math.PI / SHARDS;
            double out = (0.25 + 0.55 * gone) * scale;
            double x = ice.x() + Math.cos(angle) * out;
            double y = ice.y() + (-0.3 + 0.75 * gone * gone) * scale + Math.sin(angle) * out * 0.7;
            double size = (0.16 + 0.1 * noise(i, ice.seed())) * scale * (1 - 0.5 * gone);
            double lean = angle + 2 * gone;
            Path2D.Double splinter = new Path2D.Double();
            splinter.moveTo(x + Math.cos(lean) * size * 1.5, y + Math.sin(lean) * size * 1.5);
            splinter.lineTo(x + Math.cos(lean + 2.2) * size, y + Math.sin(lean + 2.2) * size);
            splinter.lineTo(x + Math.cos(lean - 2.4) * size * 0.8, y + Math.sin(lean - 2.4) * size * 0.8);
            splinter.closePath();
            g2.setColor(ColorAlpha.withAlpha(i % 2 == 0 ? PALE : FROST, Math.round(230 * (1 - gone))));
            g2.fill(splinter);
        }
    }

    // The frost creeping to a tower

    private static void trail(Graphics2D g2, FrostTrailDraw trail, int scale) {
        double dx = trail.toX() - trail.fromX();
        double dy = trail.toY() - trail.fromY();
        double length = Math.hypot(dx, dy);
        if (length < 1 || trail.reached() <= 0f) {
            return;
        }
        AffineTransform board = g2.getTransform();
        g2.translate(trail.fromX(), trail.fromY());
        g2.rotate(Math.atan2(dy, dx));
        int seed = Math.round(trail.toX() * 7 + trail.toY() * 13);
        double end = length * Math.min(1f, trail.reached() / 0.85f);
        g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(FROST, DEEP, 0.4), Math.round(110 * trail.alpha())));
        g2.fill(band(end, length, seed, scale, 2.8));
        g2.setColor(ColorAlpha.withAlpha(PALE, Math.round(240 * trail.alpha())));
        g2.fill(band(end, length, seed, scale, 1));
        g2.setTransform(board);
        float rimed = (trail.reached() - 0.6f) / 0.4f;
        if (rimed > 0f) {
            g2.setColor(ColorAlpha.withAlpha(PALE, Math.round(220 * trail.alpha())));
            g2.fill(rime(trail.toX(), trail.toY(), seed, scale, rimed));
        }
    }

    /** A bent, barbed splinter of frost along {@code +x} as far as {@code end} of {@code length}, {@code by} as wide. */
    private static Path2D.Double band(double end, double length, int seed, int scale, double by) {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double step = length / BENDS;
        double px = 0;
        double py = 0;
        double pw = ROOT * scale * by;
        for (int i = 1; i <= BENDS && px < end; i++) {
            double share = Math.min(1, (end - px) / step);
            double full = i == BENDS ? 0 : (noise(seed, i) * 2 - 1) * BEND * scale;
            double x = px + step * share;
            double y = py + (full - py) * share;
            double w = x >= end - 0.5 ? 0 : ROOT * scale * by * (1 - 0.75 * x / length);
            path.append(polygon(new double[] {px, py - pw}, new double[] {x, y - w}, new double[] {x, y + w}, new double[] {px, py + pw}), false);
            if (by <= 1 && i < BENDS && share >= 1) {
                double side = i % 2 == 0 ? 1 : -1;
                double barb = BARB * scale * (1 - 0.5 * x / length);
                path.append(polygon(new double[] {x - w * 2, y}, new double[] {x + w * 2, y},
                        new double[] {x + barb * 0.8, y + side * barb}), false);
            }
            px = x;
            py = y;
            pw = w;
        }
        return path;
    }

    /** A ring of spikes of frost closing in round a tower's foot. */
    private static Path2D.Double rime(float x, float y, int seed, int scale, float grown) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < RIME_SPIKES; i++) {
            double angle = (i + 0.5 * noise(seed, i + 40)) * 2 * Math.PI / RIME_SPIKES;
            double out = 0.78 * scale;
            double in = out - (0.18 + 0.16 * noise(seed, i + 80)) * scale * grown;
            path.append(polygon(new double[] {x + Math.cos(angle - 0.17) * out, y + Math.sin(angle - 0.17) * out},
                    new double[] {x + Math.cos(angle) * in, y + Math.sin(angle) * in},
                    new double[] {x + Math.cos(angle + 0.17) * out, y + Math.sin(angle + 0.17) * out}), false);
        }
        return path;
    }

    // A blizzard

    private static void snow(Graphics2D g2, BlizzardDraw blizzard, int scale) {
        float x = blizzard.x();
        float y = blizzard.y();
        if (blizzard.front() <= 0f) {
            float near = blizzard.strength();
            AffineTransform board = g2.getTransform();
            g2.translate(x, y);
            g2.setStroke(new BasicStroke(0.05f * scale));
            g2.setColor(ColorAlpha.withAlpha(PALE, Math.round(170 * near)));
            g2.draw(sheet(blizzard.radius()));
            g2.setTransform(board);
            return;
        }
        float r = blizzard.radius() * blizzard.front();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(blizzard.strength(), 0f, 1f)));
        if (blizzard.front() >= 1f) {
            Sheet kept = new Sheet(r, scale);
            Stamps.paint(g2, kept, x, y, r + scale * 0.2, g -> ground(g, kept.radius(), kept.scale()));
        } else {
            AffineTransform board = g2.getTransform();
            g2.translate(x, y);
            ground(g2, r, scale);
            g2.setStroke(new BasicStroke(0.5f * scale));
            g2.setColor(ColorAlpha.withAlpha(Color.WHITE, 60));
            g2.draw(sheet(r));
            g2.setTransform(board);
        }
        g2.setComposite(composite);
        float flash = 1f - blizzard.front();
        Glows.paint(g2, x, y, blizzard.radius() * 1.3, Color.WHITE, flash * flash);
    }

    /** The ground under it: a sheet of ice in flat planes, its rim broken. */
    private static void ground(Graphics2D g, float r, int scale) {
        for (int i = 0; i < PLANES; i++) {
            double[] here = bend(i, r);
            double[] next = bend(i + 1, r);
            plane(g, i, 0.42, new double[] {0, 0}, here, next);
            plane(g, i + PLANES, 0.62, here, corner(2 * i, r), corner(2 * i + 1, r));
            plane(g, i + 2 * PLANES, 0.5, here, corner(2 * i + 1, r), next);
            plane(g, i + 3 * PLANES, 0.56, next, corner(2 * i + 1, r), corner(2 * i + 2, r));
        }
        g.setStroke(new BasicStroke(0.07f * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(Color.WHITE, 230));
        g.draw(sheet(r));
    }

    /** One flat plane of the sheet, {@code lit} on the whole. */
    private static void plane(Graphics2D g, int index, double lit, double[]... corners) {
        double tone = Math.clamp(lit + 0.5 * (noise(3, index) - 0.5), 0.0, 1.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        fill(g, ColorAlpha.withAlpha(BeingPainter.mix(DEEP, PALE, tone), 165), corners);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    /** Where the sheet's {@code i}th plane bends between its middle and its rim. */
    private static double[] bend(int i, float r) {
        int at = i % PLANES;
        return at((at + 0.6 * noise(5, at)) * 2 * Math.PI / PLANES, r * (0.36 + 0.26 * noise(9, at)));
    }

    private static Path2D.Double sheet(float r) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < CORNERS; i++) {
            double[] p = corner(i, r);
            if (i == 0) {
                path.moveTo(p[0], p[1]);
            } else {
                path.lineTo(p[0], p[1]);
            }
        }
        path.closePath();
        return path;
    }

    private static double[] corner(int i, float r) {
        int at = i % CORNERS;
        return at(at * 2 * Math.PI / CORNERS, r * (at % 2 == 0 ? 1 : 0.9 + 0.06 * noise(1, at)));
    }

    private static double[] at(double angle, double far) {
        return new double[] {Math.cos(angle) * far, Math.sin(angle) * far};
    }

    /** Streaks of snow driven round the middle, each a tail that tapers to nothing. */
    private static void wind(Graphics2D g2, BlizzardDraw blizzard, int scale) {
        float r = blizzard.radius() * blizzard.front();
        for (int i = 0; i < STREAKS; i++) {
            double out = r * (0.22 + 0.76 * (i + 0.5) / STREAKS);
            double head = noise(21, i) * 2 * Math.PI + blizzard.seconds() * (2.6 - 1.3 * i / STREAKS);
            double tail = (0.5 + 0.5 * noise(22, i)) * Math.min(1.4, 2.2 * scale / out);
            double wide = (0.05 + 0.06 * noise(23, i)) * scale;
            g2.setColor(ColorAlpha.withAlpha(Color.WHITE, (int) ((110 + 90 * noise(24, i)) * blizzard.strength())));
            g2.fill(streak(blizzard, new double[] {out, head, tail, wide}));
        }
    }

    private static Path2D.Double streak(BlizzardDraw blizzard, double[] s) {
        Path2D.Double path = new Path2D.Double();
        int parts = 6;
        for (int i = 0; i <= parts; i++) {
            double[] p = at(s[1] - s[2] * i / parts, s[0] + s[3] * (1 - (double) i / parts));
            if (i == 0) {
                path.moveTo(blizzard.x() + p[0], blizzard.y() + p[1]);
            } else {
                path.lineTo(blizzard.x() + p[0], blizzard.y() + p[1]);
            }
        }
        for (int i = parts; i >= 0; i--) {
            double[] p = at(s[1] - s[2] * i / parts, s[0] - s[3] * (1 - (double) i / parts));
            path.lineTo(blizzard.x() + p[0], blizzard.y() + p[1]);
        }
        path.closePath();
        return path;
    }

    // Shapes

    private static void fill(Graphics2D g, Color color, double[]... corners) {
        g.setColor(color);
        g.fill(polygon(corners));
    }

    private static Path2D.Double polygon(double[]... corners) {
        Path2D.Double path = line(corners);
        path.closePath();
        return path;
    }

    private static Path2D.Double line(double[]... corners) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            path.lineTo(corners[i][0], corners[i][1]);
        }
        return path;
    }

    /** A number from 0 to 1 that is always the same for {@code a} and {@code b}. */
    private static double noise(int a, int b) {
        double value = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453;
        return value - Math.floor(value);
    }
}
