package td.ui.tower;

import td.ui.render.StoneDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * A Burst's thrown stone, with its shadow on the ground under it: a flat lump in the tans of the onager's cup, its
 * lit face toward the light and its dark side down, tumbling as it flies while the light stays where it is. Three
 * outlines laid over one another, since an Area cut for every stone in every frame costs more than the stone.
 */
final class StoneArt {

    private static final float RADIUS = 5f;
    /** A stone's shadow is this many of its radius wide, to each side. */
    private static final float SHADOW_WIDTH = 1.4f;
    /** The tans of the cup's stone and the blast's chips: a lit face toward the light, the body and its side darker. */
    private static final Color SIDE = new Color(0x7a6447);
    private static final Color BODY = new Color(0xb39672);
    private static final Color LIT = new Color(0xd9bf8f);
    /** Its outline: how far out each corner lies, in its radius, going round. */
    private static final double[] CORNERS = {1.0, 0.82, 0.96, 0.78, 1.04, 0.86, 0.92};
    /**
     * Its body and its lit face, each a smaller copy of its outline moved toward the light, and how far: small enough
     * and near enough that each copy stays inside the outline, even past its nearest corner.
     */
    private static final double BODY_SHARE = 0.72;
    private static final double BODY_SHIFT = 0.15;
    private static final double LIT_SHARE = 0.42;
    private static final double LIT_SHIFT = 0.3;

    private StoneArt() {
    }

    /** The shadow on the ground, then the stone over it, lifted along its arc. */
    static void paint(Graphics2D g2, StoneDraw stone) {
        float radius = RADIUS * stone.size();
        LobShadow.paint(g2, stone.x(), stone.y(), radius * SHADOW_WIDTH * stone.shadowScale(), 1);
        double x = stone.x();
        double y = stone.y() - stone.lift();
        double turn = stone.turn() * 2 * Math.PI;
        Object hints = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(SIDE);
        g2.fill(lump(x, y, radius, turn, 1));
        g2.setColor(BODY);
        g2.fill(lump(x - radius * BODY_SHIFT, y - radius * BODY_SHIFT, radius, turn, BODY_SHARE));
        g2.setColor(LIT);
        g2.fill(lump(x - radius * LIT_SHIFT, y - radius * LIT_SHIFT, radius, turn, LIT_SHARE));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, hints);
    }

    /** The stone's outline round {@code x, y}, {@code share} of its size, turned {@code turn} radians. */
    private static Path2D.Double lump(double x, double y, double radius, double turn, double share) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < CORNERS.length; i++) {
            double a = turn + 2 * Math.PI * i / CORNERS.length;
            double out = radius * share * CORNERS[i];
            double px = x + Math.cos(a) * out;
            double py = y + Math.sin(a) * out * 0.9;
            if (i == 0) {
                p.moveTo(px, py);
            } else {
                p.lineTo(px, py);
            }
        }
        p.closePath();
        return p;
    }
}
