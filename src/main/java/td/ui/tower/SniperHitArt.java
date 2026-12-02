package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.render.ExecutionDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** Where the Sniper's shot lands: the headsman's cut of an execution, a pure function of its progress and a seed. */
final class SniperHitArt {

    /** The execution: the cut's share of it, its length and slope, its shards and its red. */
    private static final double EXECUTION_STRIKE = 0.18;
    private static final double EXECUTION_CUT_CELLS = 0.62;
    private static final double EXECUTION_CUT_DEGREES = 62;
    private static final int EXECUTION_SHARDS = 10;
    private static final Color EXECUTION_RED = new Color(0xe0202a);
    private static final Color EXECUTION_STAIN = new Color(0x2a0508);
    private static final Color EXECUTION_PALE = new Color(0xffb0a0);
    private static final Color EXECUTION_HOT = new Color(0xffe8c0);
    /** How flat the ring and stain lie on the ground: as flat as a lobbed shell's shadow. */
    private static final double EXECUTION_GROUND_SQUASH = 0.55;

    private SniperHitArt() {
    }

    private static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /**
     * The headsman's cut. A blade of white light slashes down across the body in the first instant, red at its edges.
     * Under it, on the ground, a dark stain spreads and a crimson ring snaps out round the enemy's feet. Red-hot shards
     * burst off both sides of the cut, fall, and go out where they land.
     */
    static void execution(Graphics2D g2, ExecutionDraw execution) {
        double progress = execution.progress();
        if (progress < 0 || progress >= 1) {
            return;
        }
        double scale = execution.cellPixels();
        double x = execution.x();
        double groundY = execution.groundY();
        double bodyLift = execution.bodyLift();
        int seed = execution.seed();
        double fade = progress < EXECUTION_STRIKE ? 1 : 1 - (progress - EXECUTION_STRIKE) / (1 - EXECUTION_STRIKE);
        double spread = Math.sqrt(progress);
        double stain = scale * (0.10 + 0.20 * spread);
        g2.setColor(TowerLifeArt.faded(EXECUTION_STAIN, 0.55 * fade));
        g2.fill(new Ellipse2D.Double(x - stain, groundY - stain * EXECUTION_GROUND_SQUASH, stain * 2,
                stain * 2 * EXECUTION_GROUND_SQUASH));
        double ring = scale * (0.14 + 0.40 * spread);
        Ellipse2D ground = new Ellipse2D.Double(x - ring, groundY - ring * EXECUTION_GROUND_SQUASH, ring * 2,
                ring * 2 * EXECUTION_GROUND_SQUASH);
        g2.setStroke(new BasicStroke((float) (scale * (0.05 * (1 - progress) + 0.008))));
        g2.setColor(TowerLifeArt.faded(EXECUTION_RED, 0.35 * fade));
        g2.draw(ground);
        g2.setStroke(new BasicStroke((float) (scale * (0.022 * (1 - progress) + 0.006))));
        g2.setColor(TowerLifeArt.faded(BeingPainter.mix(EXECUTION_RED, EXECUTION_PALE, 0.3 * (1 - progress)), 0.9 * fade));
        g2.draw(ground);
        double y = groundY - bodyLift;
        double cut = Math.toRadians(EXECUTION_CUT_DEGREES);
        double cx = Math.cos(cut);
        double cy = Math.sin(cut);
        double half = scale * EXECUTION_CUT_CELLS / 2;
        double drawn = Math.min(1, progress / EXECUTION_STRIKE);
        double ax = x - cx * half;
        double ay = y - cy * half;
        Line2D.Double blade = new Line2D.Double(ax, ay, ax + cx * half * 2 * drawn, ay + cy * half * 2 * drawn);
        TowerLifeArt.glow(g2, x, y, scale * 0.26 * (0.6 + 0.4 * drawn), EXECUTION_RED, 0.5 * fade);
        g2.setStroke(round(scale * 0.075));
        g2.setColor(TowerLifeArt.faded(EXECUTION_RED, 0.75 * fade));
        g2.draw(blade);
        g2.setStroke(round(scale * 0.030));
        g2.setColor(TowerLifeArt.faded(Color.WHITE, fade));
        g2.draw(blade);
        if (progress < EXECUTION_STRIKE) {
            return;
        }
        double flight = (progress - EXECUTION_STRIKE) / (1 - EXECUTION_STRIKE);
        double out = Easing.out(flight);
        for (int i = 0; i < EXECUTION_SHARDS; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            double along = (TowerLifeArt.hash(seed, i) - 0.5) * 1.6;
            double turn = (TowerLifeArt.hash(seed + 5L, i) - 0.5) * 0.9;
            double nx = -cy * side + cx * turn;
            double ny = cx * side + cy * turn;
            double norm = Math.hypot(nx, ny);
            nx /= norm;
            ny /= norm;
            double reach = scale * (0.12 + 0.42 * out) * (0.7 + 0.5 * TowerLifeArt.hash(seed + 9L, i));
            double start = bodyLift - cy * half * along;
            double toss = scale * 0.10 * TowerLifeArt.hash(seed + 13L, i);
            double height = Math.max(0, start * (1 - flight) + toss * 4 * flight * (1 - flight));
            double px = x + cx * half * along + nx * reach;
            double py = groundY + ny * reach * EXECUTION_GROUND_SQUASH - height;
            double landed = height <= 0 ? 1 : 0;
            double size = scale * 0.05 * (1 - 0.5 * flight);
            g2.setColor(TowerLifeArt.faded(BeingPainter.mix(EXECUTION_HOT, EXECUTION_RED, Math.min(1, flight * 1.8)),
                    (1 - flight) * (1 - 0.3 * landed)));
            Path2D.Double shard = new Path2D.Double();
            shard.moveTo(px + nx * size * 1.8, py + ny * size * 1.8);
            shard.lineTo(px - ny * size * 0.6, py + nx * size * 0.6);
            shard.lineTo(px - nx * size, py - ny * size);
            shard.lineTo(px + ny * size * 0.6, py - nx * size * 0.6);
            shard.closePath();
            g2.fill(shard);
        }
    }
}
