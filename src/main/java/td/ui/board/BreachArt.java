package td.ui.board;

import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.RiftLights;
import td.ui.paint.SceneLight;
import td.ui.paint.ShatteredFloor;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * Paints a breach: the floor shatters like a shell under a weight, over all of the true radius at once, the rift's light
 * in every crack; its shards drop from the middle out, and what it took is dragged down the middle, turning and shrinking.
 * Behind them new crust grows from the rim inward, white-hot at its points, until the hole is shut; then it cools and
 * sinks back into the floor.
 */
final class BreachArt {

    private static final ShatteredFloor WHOLE_GROUND = new ShatteredFloor(RiftLights.breach(false));
    private static final ShatteredFloor OPENED_GROUND = new ShatteredFloor(RiftLights.breach(true));
    /** The taken: the last sets out at, how far each is swung round, how often it turns over, and its size at the end. */
    private static final double PULL_LATER = 0.12;
    private static final double SWING = 2.4;
    private static final double TURNS = 1.4;
    private static final double SMALL = 0.1;

    private BreachArt() {
    }

    static void paint(Graphics2D g2, BreachDraw b, SceneLight light) {
        if (b.fade() < 1) {
            // Shut, the crust stands still, so it fades as the one picture it is by then.
            Composite solid = g2.getComposite();
            if (b.fade() > 0) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - Easing.inOut(b.fade()))));
            }
            ShatteredFloor.Break floor = ShatteredFloor.Break.at(b.x(), b.y(), b.radius(), b.seed()).withSteps(b.crack(), b.fall(), b.grow());
            ShatteredFloor art = floorOf(b);
            art.paintBelow(g2, floor);
            if (b.fall() < 1) {
                b.falling().forEach(body -> dragged(g2, b, body, light));
            }
            art.paintAbove(g2, floor);
            g2.setComposite(solid);
        }
        BreachReturnArt.paint(g2, b, light);
    }

    /** The floor {@code b} breaks: its light is that of the ground it is in. */
    private static ShatteredFloor floorOf(BreachDraw b) {
        return b.opened() ? OPENED_GROUND : WHOLE_GROUND;
    }

    /** {@code body} on its way from where it stood down the middle: swung round it, turning over, smaller and darker. */
    private static void dragged(Graphics2D g2, BreachDraw b, EnemyBodyDraw body, SceneLight light) {
        double fromX = body.x() - b.x();
        double fromY = body.y() - b.y();
        double far = Math.hypot(fromX, fromY);
        double later = ShatteredFloor.DROP_FROM + PULL_LATER * Math.min(1, far / b.radius());
        double t = Easing.clamp01((b.fall() - later) / (1 - later));
        if (t <= 0) {
            EnemySprites.paint(g2, body, light);
            return;
        }
        double pull = Math.pow(t, 1.6);
        double left = 1 - pull;
        double angle = Math.atan2(fromY, fromX) + SWING * pull;
        double turn = 2 * Math.PI * TURNS * pull;
        double lift = EnemyExtents.of(body.look(), body.rank()).centre() * body.scale();
        double size = SMALL + (1 - SMALL) * Math.pow(1 - t, 0.8);
        // It turns round its own middle, which stands above the point it is placed by.
        double x = b.x() + far * left * Math.cos(angle) - lift * size * Math.sin(turn);
        double y = b.y() + far * left * Math.sin(angle) + ShatteredFloor.SUNK * b.radius() * pull - lift * left + lift * size * Math.cos(turn);
        EnemySprites.paintTumbling(g2, body.at((float) x, (float) y, body.headingRadians()), turn, size, light, floorOf(b).deep(), 0.92 * t * t);
    }
}
