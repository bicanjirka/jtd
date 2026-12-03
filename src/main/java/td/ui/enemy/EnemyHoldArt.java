package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingStamps;
import td.ui.paint.EffectLooks;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.MarkerLook;
import td.ui.render.StandingMotif;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * Paints what grips an enemy from outside, behind it and at its feet: frost on a chilled body, one dark glossy pool of
 * tar with a light caught on it, a heavy iron ball on a short chain from a shackle at its foot, tendrils of a field
 * rising from a glow on the ground behind it to clutch it. Each is kept as a picture and placed whole, but the chill's
 * wash and pale rim, which follow the body's outline.
 */
final class EnemyHoldArt {

    private static final Color TAR_RIM = BeingPainter.mix(EffectLooks.color(EffectLook.TAR_POOL), EffectLooks.color(EffectLook.TAR_RING), 0.3);
    private static final Color TAR_POOL = EffectLooks.color(EffectLook.TAR_POOL);
    private static final Color TAR_GLOSS = EffectLooks.color(EffectLook.TAR_GLOSS);
    /** The pool's reach past the body, as a share of its radius, and how flat it lies. */
    private static final float TAR_REACH = 1.65f;
    private static final float TAR_SQUASH = 0.48f;
    private static final float TAR_STEPS_PER_PIXEL = 2f;
    private static final Color CHILL_WASH = new Color(140, 190, 255);
    private static final Color CHILL_RIM = new Color(0xD8, 0xEC, 0xFF);
    private static final Color RIME = BeingPainter.mix(MarkerLooks.color(MarkerLook.CHILL), Color.WHITE, 0.7);
    /** The chill's wash and its pale rim, the least and what the deepest slow adds; the rim's width a share of the body. */
    private static final double CHILL_WASH_LEAST = 0.08;
    private static final double CHILL_WASH_MORE = 0.3;
    private static final double CHILL_RIM_LEAST = 0.25;
    private static final double CHILL_RIM_MORE = 0.6;
    private static final float CHILL_RIM_SHARE = 0.16f;
    private static final int MOST_FROST = 3;
    private static final int RIME_BEADS = 3;
    private static final Color IRON = new Color(0x3c404a);
    private static final Color IRON_LIGHT = new Color(0xb8bcc8);
    /** Where a body's top stands, in heights of its masses: tendrils arc over it. */
    private static final double TOP = 4.8;
    private static final int TENDRIL_SEGMENTS = 8;
    /** How many shapes the tendrils sway through, and how many a second. */
    private static final int SWAYS = 2;
    private static final double SWAYS_PER_SECOND = 0.6;
    /** Which grip each hold's look shows. */
    private static final Map<MarkerLook, Grip> GRIPS = new EnumMap<>(Map.of(MarkerLook.CHILL, Grip.FROST,
            MarkerLook.TARRED, Grip.POOL, MarkerLook.ANCHORED, Grip.CHAIN, MarkerLook.DRAGGED, Grip.TENDRILS));

    private EnemyHoldArt() {
    }

    private enum Grip {
        FROST,
        POOL,
        CHAIN,
        TENDRILS
    }

    /** {@code grip} behind a body walking east ({@code side} 1) or west (-1), in {@code shape}. */
    private record Look(Grip grip, int side, int shape) {
    }

    private record TarPicture(int steps) {
    }

    static void paint(Graphics2D g2, EnemyHoldDraw hold, int scale, SceneLight light) {
        if (hold.alpha() <= 0f) {
            return;
        }
        float r = hold.body().scale();
        float x = hold.body().x();
        float y = hold.body().y();
        int side = Math.cos(hold.body().headingRadians()) >= 0 ? 1 : -1;
        Grip grip = GRIPS.get(hold.look());
        if (grip == null) {
            return;
        }
        switch (grip) {
            case FROST -> frost(g2, hold, light);
            case POOL -> tar(g2, x, y, r, hold.alpha());
            case CHAIN -> StatusMasses.paint(g2, new Look(Grip.CHAIN, side, 0), () -> chain(side), x, y, r, light,
                    hold.alpha());
            case TENDRILS -> {
                int shape = Math.floorMod((int) Math.floor(hold.seconds() * SWAYS_PER_SECOND * SWAYS + hold.seed()), SWAYS);
                StatusMasses.paint(g2, new Look(Grip.TENDRILS, side, shape), () -> tendrils(side, shape), x, y, r, light,
                        hold.alpha());
            }
        }
    }

    /**
     * A cold wash over the body and a pale rim on its outline, frost shards falling past it and rime at its feet, all
     * deeper as the slow is.
     */
    private static void frost(Graphics2D g2, EnemyHoldDraw hold, SceneLight light) {
        Shape body = EnemySprites.silhouette(hold.body());
        Stroke stroke = g2.getStroke();
        g2.setColor(EnemyEffects.faded(CHILL_WASH, (CHILL_WASH_LEAST + hold.level() * CHILL_WASH_MORE) * hold.alpha()));
        g2.fill(body);
        g2.setColor(EnemyEffects.faded(CHILL_RIM, (CHILL_RIM_LEAST + hold.level() * CHILL_RIM_MORE) * hold.alpha()));
        g2.setStroke(new BasicStroke(Math.max(EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL,
                hold.body().scale() * CHILL_RIM_SHARE * hold.level()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(body);
        g2.setStroke(stroke);
        float r = hold.hull();
        float x = hold.body().x();
        float y = hold.middle();
        int shards = EnemyRisingArt.count(MOST_FROST, hold.level(), r);
        for (int i = 0; i < shards; i++) {
            double fall = EnemyEffects.frac(hold.seconds() * 0.35 + i / 3.0 + hold.seed());
            float fade = (float) Math.sin(fall * Math.PI);
            BeingStamps.paint(g2, StandingMotif.SHARD, EffectLook.FROST, 0, x + (i - 1) * r * 1.15f,
                    (float) (y + r * (-1.1 + 1.9 * fall)), r * 0.45f, 1, light, hold.alpha() * fade,
                    Math.floorMod(i + (int) hold.seed(), BeingStamps.POSES));
        }
        for (int i = 0; i < RIME_BEADS; i++) {
            double angle = Math.PI * (0.2 + 0.3 * i);
            StatusMasses.paint(g2, new Look(Grip.FROST, 0, 0), () -> new StatusMasses.Sketch().lamp(0, 0, 0, 1, RIME).done(),
                    x + (float) (Math.cos(angle) * r * 0.8), y + r * 0.85f + (float) (Math.sin(angle) * r * 0.2),
                    r * 0.13, light, hold.alpha());
        }
    }

    /** One dark glossy pool at its feet, a light caught on it: dark on a dark floor, the light is what finds it. */
    private static void tar(Graphics2D g2, float x, float y, float r, float alpha) {
        int steps = Math.max(1, Math.round(r * TAR_REACH * TAR_STEPS_PER_PIXEL));
        float rx = steps / TAR_STEPS_PER_PIXEL;
        float ry = rx * TAR_SQUASH;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new TarPicture(steps), x, y, rx + 2, g -> {
            g.setColor(EnemyEffects.faded(TAR_RIM, 0.8));
            g.fill(new Ellipse2D.Float(-rx, -ry, rx * 2, ry * 2));
            g.setColor(EnemyEffects.faded(BeingPainter.mix(TAR_POOL, Color.BLACK, 0.4), 0.95));
            g.fill(new Ellipse2D.Float(-rx * 0.93f, -ry * 0.88f, rx * 1.86f, ry * 1.8f));
            float glossHigh = Math.max(1.4f, ry * 0.32f);
            g.setColor(EnemyEffects.faded(TAR_GLOSS, 0.75));
            g.fill(new Ellipse2D.Float(rx * 0.12f, ry * 0.3f, rx * 0.56f, glossHigh));
        });
        g2.setComposite(composite);
    }

    /** A heavy iron ball on a short chain from a shackle at its foot, lying on the ground behind it. */
    private static Being chain(int side) {
        Color link = MarkerLooks.color(MarkerLook.ANCHORED);
        double back = -side;
        double ball = back * 2.0;
        double foot = back * 0.5;
        StatusMasses.Sketch sketch = new StatusMasses.Sketch()
                .limb(foot, 0.36, 0.04, 0.13, foot, 0.36, 0.18, 0.13, BeingPainter.mix(link, Color.BLACK, 0.2))
                .lamp(foot, 0.36, 0.185, 0.12, BeingPainter.mix(link, Color.WHITE, 0.3));
        for (int i = 0; i < 3; i++) {
            double from = (i + 0.1) / 3.0;
            double to = (i + 0.9) / 3.0;
            sketch.limb(foot + (ball - foot) * from, 0.36, 0.11 + 0.09 * Math.sin(from * Math.PI), 0.08,
                    foot + (ball - foot) * to, 0.36, 0.11 + 0.09 * Math.sin(to * Math.PI), 0.08,
                    i % 2 == 0 ? BeingPainter.mix(link, Color.WHITE, 0.15) : BeingPainter.mix(link, Color.BLACK, 0.25));
        }
        return sketch.stone(ball, 0.36, 0.46, 0.5, IRON).lamp(ball - 0.18, 0.18, 0.8, 0.1, IRON_LIGHT).done();
    }

    /**
     * Two tendrils of the field's colour rising from a glow on the ground behind it, arcing over and clutching it; no line
     * to the stone, which would read as a shot. {@code shape} sways them.
     */
    private static Being tendrils(int side, int shape) {
        Color field = MarkerLooks.color(MarkerLook.DRAGGED);
        double back = -side;
        double root = back * 2.25;
        StatusMasses.Sketch sketch = new StatusMasses.Sketch().halo(root, 0.22, 0.04, 0.58, field, 0.45);
        for (int k = 0; k < 2; k++) {
            double rootX = root + back * 0.5 * k;
            double rootY = -0.29 + 0.86 * k;
            double tipX = back * 1.1 * (0.55 - 0.75 * k);
            double tipZ = TOP * (0.55 - 0.35 * k) + 0.06 * (shape == 0 ? 1 : -1) * (k == 0 ? 1 : -1);
            double highest = TOP * (1.35 - 0.45 * k);
            for (int i = 0; i < TENDRIL_SEGMENTS; i++) {
                double s0 = i / (double) TENDRIL_SEGMENTS;
                double s1 = (i + 1) / (double) TENDRIL_SEGMENTS;
                sketch.flow(curve(rootX, (rootX + tipX) / 2, tipX, s0), rootY, curve(0, highest, tipZ, s0), 0.15 * (1 - 0.75 * s0),
                        curve(rootX, (rootX + tipX) / 2, tipX, s1), rootY, curve(0, highest, tipZ, s1), 0.15 * (1 - 0.75 * s1),
                        BeingPainter.mix(BeingPainter.mix(field, Color.BLACK, 0.25), BeingPainter.mix(field, Color.WHITE, 0.45),
                                s0));
            }
        }
        return sketch.done();
    }

    /** A point {@code s} of the way along a quadratic curve from {@code a} over {@code b} to {@code c}. */
    private static double curve(double a, double b, double c, double s) {
        return (1 - s) * (1 - s) * a + 2 * (1 - s) * s * b + s * s * c;
    }
}
