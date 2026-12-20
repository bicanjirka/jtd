package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * What of the screen each boss's standing body fills, as an ellipse, measured from its silhouette by where its
 * mass lies: a tail, a feeler or a spread cape, which its reach counts whole, hides next to nothing.
 */
final class BossCovers {

    /** Measured facing this many ways round. */
    private static final int WAYS = 8;
    /** How many points across and down a silhouette is asked at. */
    private static final int POINTS = 20;

    /** By look and way, each measured when it is first asked for: all at once would hold the frame that first has a boss. */
    private static final AtomicReferenceArray<Ellipse> ELLIPSES = new AtomicReferenceArray<>(EnemyLook.values().length * WAYS);

    private BossCovers() {
    }

    /** An ellipse round ({@code x}, {@code y}) from the point its boss stands on, in body radii. */
    record Ellipse(float x, float y, float halfWidth, float halfHeight) {
    }

    static Ellipse of(EnemyLook look, double headingRadians) {
        int way = Math.floorMod((int) Math.round(headingRadians / Math.TAU * WAYS), WAYS);
        int at = look.ordinal() * WAYS + way;
        Ellipse kept = ELLIPSES.get(at);
        if (kept == null) {
            kept = measure(BeingPainter.silhouette(EnemyBeings.of(look).drawn(BeingPose.standing(RankLook.GRUNT)),
                    way * Math.TAU / WAYS, 1, 0));
            ELLIPSES.set(at, kept);
        }
        return kept;
    }

    /** The ellipse whose mass lies as {@code silhouette}'s does: each half axis is twice the spread along it. */
    private static Ellipse measure(Shape silhouette) {
        Rectangle2D box = silhouette.getBounds2D();
        double count = 0;
        double sumX = 0;
        double sumY = 0;
        double squareX = 0;
        double squareY = 0;
        for (int i = 0; i < POINTS * POINTS; i++) {
            double x = box.getX() + (i % POINTS + 0.5) / POINTS * box.getWidth();
            double y = box.getY() + (i / POINTS + 0.5) / POINTS * box.getHeight();
            if (silhouette.contains(x, y)) {
                count++;
                sumX += x;
                sumY += y;
                squareX += x * x;
                squareY += y * y;
            }
        }
        double middleX = sumX / count;
        double middleY = sumY / count;
        return new Ellipse((float) middleX, (float) middleY, (float) (2 * Math.sqrt(squareX / count - middleX * middleX)),
                (float) (2 * Math.sqrt(squareY / count - middleY * middleY)));
    }
}
