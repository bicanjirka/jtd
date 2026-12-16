package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.UntouchableFallDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/** Paints the Untouchable's fall: cut in two halves that slide apart, and its blade left standing under its hat. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class UntouchableFallArt {

    private static final Color PIT = BossLooks.of(EnemyLook.UNTOUCHABLE).dark();
    private static final Color FELT = UntouchableBeing.HAT;
    private static final Color STEEL = BossLooks.BLADE;
    /** By the share of its fall: its halves slide, they are gone, its blade goes too. */
    private static final double SLIDES = 0.19;
    private static final double SLID = 0.48;
    private static final double GOES = 0.88;

    private UntouchableFallArt() {
    }

    static void paint(Graphics2D g2, UntouchableFallDraw draw, SceneLight light) {
        double t = draw.share();
        EnemyBodyDraw body = draw.body();
        if (t < SLIDES) {
            EnemySprites.paint(g2, body, light);
            g2.setColor(EnemyEffects.faded(Color.WHITE, Easing.clamp01(t / UntouchableFallDraw.JOINED) * 0.9));
            g2.fill(EnemySprites.silhouette(body));
            return;
        }
        grave(g2, draw, Easing.out((t - SLIDES) / 0.08), 1 - Easing.inOut(GOES, 1, t));
        if (t < SLID) {
            double slid = Easing.inOut((t - SLIDES) / (SLID - SLIDES));
            half(g2, draw, slid, 1, light);
            half(g2, draw, slid, -1, light);
        }
    }

    /** The half of it on one side of the cut, slid along it. */
    private static void half(Graphics2D g2, UntouchableFallDraw draw, double slid, int side, SceneLight light) {
        EnemyBodyDraw body = draw.body();
        double x = body.x();
        double y = body.y() - body.scale() * EnemyExtents.of(body.look(), body.rank()).centre();
        Shape clip = g2.getClip();
        Composite composite = g2.getComposite();
        AffineTransform board = g2.getTransform();
        double far = draw.reach() * 4;
        double along = side * draw.reach() * 0.55 * slid;
        g2.translate(Math.cos(UntouchableFallDraw.CUT_ANGLE) * along, Math.sin(UntouchableFallDraw.CUT_ANGLE) * along + side * draw.reach() * 0.06 * slid);
        g2.rotate(UntouchableFallDraw.CUT_ANGLE, x, y);
        g2.clip(new Rectangle2D.Double(x - far, y - (side > 0 ? 0 : far), far * 2, far));
        g2.rotate(-UntouchableFallDraw.CUT_ANGLE, x, y);
        g2.setComposite(AlphaComposite.SrcOver.derive((float) (1 - Easing.inOut(0.55, 1, slid))));
        EnemySprites.paint(g2, body, light);
        g2.setColor(EnemyEffects.faded(Color.WHITE, 0.9 * (1 - Easing.out(slid * 2.5))));
        g2.fill(EnemySprites.silhouette(body));
        g2.setTransform(board);
        g2.setComposite(composite);
        g2.setClip(clip);
    }

    /** Its blade, come down point first where it stood, its hat on the hilt. */
    private static void grave(Graphics2D g2, UntouchableFallDraw draw, double down, double alpha) {
        double r = draw.reach();
        double x = draw.body().x();
        double foot = draw.body().y();
        double y = foot - (1 - down) * r * 2;
        Color light = BossArt.lightOf(EnemyLook.UNTOUCHABLE, false);
        Glows.paint(g2, x, foot, r * 1.2, light, 0.4 * alpha * down);
        g2.setColor(EnemyEffects.faded(PIT, 0.6 * alpha * down));
        g2.fill(FlatShapes.sliver(x - r * 0.5, foot + r * 0.16, x + r * 0.5, foot - r * 0.1, r * 0.12));
        double wide = r * 0.075;
        g2.setColor(EnemyEffects.faded(STEEL, alpha));
        g2.fill(FlatShapes.polygon(new double[] {x, y}, new double[] {x - wide, y - r * 1.1}, new double[] {x + wide, y - r * 1.1}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(STEEL, light, 0.6), alpha));
        g2.fill(FlatShapes.polygon(new double[] {x, y}, new double[] {x, y - r * 1.1}, new double[] {x + wide, y - r * 1.1}));
        g2.setColor(EnemyEffects.faded(light, alpha));
        g2.fill(new Rectangle2D.Double(x - r * 0.26, y - r * 1.16, r * 0.52, r * 0.09));
        hat(g2, x, y - r * 1.3, r * 0.5, light, alpha);
    }

    /** Its hat, {@code r} wide each way round a point. */
    private static void hat(Graphics2D g2, double x, double y, double r, Color light, double alpha) {
        AffineTransform board = g2.getTransform();
        g2.translate(x, y);
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(FELT, Color.BLACK, 0.3), alpha));
        g2.fill(FlatShapes.polygon(new double[] {-r, r * 0.1}, new double[] {-r * 0.5, -r * 0.12}, new double[] {r * 0.6, -r * 0.2},
                new double[] {r, 0}, new double[] {r * 0.5, r * 0.32}, new double[] {-r * 0.5, r * 0.36}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(FELT, Color.WHITE, 0.16), alpha));
        g2.fill(FlatShapes.polygon(new double[] {-r * 0.45, r * 0.1}, new double[] {-r * 0.36, -r * 0.5},
                new double[] {r * 0.32, -r * 0.56}, new double[] {r * 0.46, r * 0.04}));
        g2.setColor(EnemyEffects.faded(light, alpha));
        g2.fill(FlatShapes.polygon(new double[] {-r * 0.46, r * 0.14}, new double[] {-r * 0.44, -r * 0.02},
                new double[] {r * 0.43, -r * 0.1}, new double[] {r * 0.46, r * 0.07}));
        g2.fill(FlatShapes.polygon(new double[] {r * 0.38, 0}, new double[] {r * 0.75, -r * 0.6}, new double[] {r * 1.5, -r * 0.5},
                new double[] {r * 0.95, -r * 0.3}));
        g2.setTransform(board);
    }
}
