package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.IceLook;
import td.ui.render.MarkerLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * Paints what a status makes of an enemy's body: the boon's rim on its outline, the washes over it (poison, chill, the
 * ice kinds' tints), the ice round it and its breaking, and the ripple of a stack of Toll landing. The ice is a symbol of
 * what the body is: drawn flat in screen space in one fixed light from the top left, never through the board's angle or
 * under its light, and kept as a picture. Every particle is a pure function of the
 * clock and the enemy's seed, so nothing is stored.
 */
final class EnemyStateArt {

    private static final Color POISON_TINT = new Color(0x8F, 0xC2, 0x1F);
    /** How strong a poison tint is: enough to read as sick, little enough to keep the body's own colour. */
    private static final float POISON_TINT_ALPHA = 0.22f;
    /** The tint the ice lays on the body seen through it: pale ice adds little, dark ice more. */
    private static final float FROST_TINT_ALPHA = 0.25f;
    private static final float DARK_ICE_TINT_ALPHA = 0.34f;

    /** Where the one fixed light falls from on the ice: the top left, in screen space. */
    private static final double LIGHT_X = -0.6;
    private static final double LIGHT_Y = -0.8;
    private static final Color ICE_DEEP = new Color(0x16243a);
    private static final double ICE_TOP_ALPHA = 0.42;
    private static final double ICE_FACET_ALPHA = 0.42;
    private static final double ICE_FACET_LIT_ALPHA = 0.3;
    /** The glint on the ice's lit side, where it sits and its arm, as shares of the ice. */
    private static final double ICE_GLINT_X = -0.5;
    private static final double ICE_GLINT_Y = -0.42;
    private static final double ICE_GLINT_ARM = 0.2;
    private static final double ICE_GLINT_ALPHA = 0.9;
    /** In device pixels: a smaller glint is lost at 1x. */
    private static final float ICE_GLINT_LEAST = 2.6f;
    /** Kept ice is sized in steps of this many to a board pixel. */
    private static final float ICE_STEPS_PER_PIXEL = 2f;
    private static final Color FROST = MarkerLooks.color(MarkerLook.FREEZE);
    private static final Color RUBY = new Color(0xD0, 0x40, 0x5A);
    private static final Color SHADE = new Color(0x5A, 0x60, 0x74);
    private static final Color SHADE_GLINT = new Color(0xA6, 0xE8, 0xC8);

    /** The Toll ripple: how far past the body it runs, and how strong it starts. */
    private static final float RIPPLE_REACH = 1.8f;
    private static final float RIPPLE_ALPHA = 0.8f;
    private static final float RIPPLE_WIDTH_SHARE = 0.06f;
    private static final float RIPPLE_SQUASH = 0.5f;

    /** Spellproof's lilac sits inside a Doom's violet aura: lifted toward white, it stays the palest stroke there. */
    private static final double SPELLPROOF_LIFT = 0.35;
    /** A sprinter's streaks behind it: how many, how far apart up its body, how long, and how far they drift back. */
    private static final int STREAKS = 3;
    private static final double STREAK_LENGTH = 1.5;
    private static final double STREAK_FROM = 0.95;
    private static final double STREAK_DRIFT = 0.7;
    private static final double STREAK_WIDTH = 0.26;
    private static final double STREAK_LOWEST = 0.3;
    private static final double STREAK_APART = 0.45;
    private static final double STREAK_PALE = 0.35;
    private static final float STREAK_RADII_PER_CYCLE = 2.5f;
    /** A hastened enemy's crescents, in body radii: how many, how high up its body, where they open, how far they drift, how large. */
    private static final int WAKES = 2;
    private static final double WAKE_UP = 0.75;
    private static final double WAKE_FROM = 0.95;
    private static final double WAKE_DRIFT = 1.1;
    private static final double WAKE_HALF = 0.85;
    private static final double WAKE_WIDTH = 0.3;
    private static final float WAKE_RADII_PER_CYCLE = 4f;

    private EnemyStateArt() {
    }

    /** One ice in the fixed light: its own colour and the glint on its lit side. */
    private record Ice(Color color, Color glint) {

        static Ice of(IceLook look) {
            return switch (look) {
                case FROST -> new Ice(FROST, Color.WHITE);
                case RUBY -> new Ice(RUBY, Color.WHITE);
                case SHADE -> new Ice(SHADE, SHADE_GLINT);
            };
        }
    }

    private record IcePicture(IceLook look, int variant, int radiusSteps) {
    }

    /**
     * The rim of the strongest boon on the body's outline, baked into its picture and laid over it; a sprinter's streaks
     * behind it and a hastened enemy's crescents of wind as it speeds on.
     */
    static void paintRim(Graphics2D g2, EnemyRimDraw rim, int scale, SceneLight light) {
        if (rim.alpha() <= 0f) {
            return;
        }
        Color boon = EnemyLooks.givenColor(rim.boon());
        Color lit = rim.boon() == MarkerLook.SPELLPROOF ? BeingPainter.mix(boon, Color.WHITE, SPELLPROOF_LIFT) : boon;
        EnemySprites.paintRimmed(g2, rim.body(), lit, light, rim.alpha());
        if (rim.held() && rim.boon() == MarkerLook.SPRINTING) {
            streaks(g2, rim, boon);
        } else if (rim.held() && rim.boon() == MarkerLook.HASTENED) {
            wake(g2, rim, boon);
        }
    }

    /** Crescents of wind a hastened enemy leaves behind it, each opening at its back and thinning away as it speeds on. */
    private static void wake(Graphics2D g2, EnemyRimDraw rim, Color color) {
        AffineTransform board = g2.getTransform();
        double r = rim.body().scale();
        g2.translate(rim.body().x(), rim.body().y() - r * WAKE_UP);
        g2.rotate(rim.body().headingRadians());
        g2.scale(r, r);
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, STREAK_PALE), rim.alpha()));
        for (int i = 0; i < WAKES; i++) {
            double drift = EnemyEffects.frac(rim.body().walked() / (r * WAKE_RADII_PER_CYCLE) + (double) i / WAKES);
            double there = Math.sin(Math.PI * drift);
            double back = -WAKE_FROM - WAKE_DRIFT * drift;
            double half = WAKE_HALF * (1 - 0.4 * drift);
            Path2D.Double crescent = new Path2D.Double();
            crescent.moveTo(back + half * 0.7, -half);
            crescent.quadTo(back - half * 0.7, 0, back + half * 0.7, half);
            crescent.quadTo(back - half * 0.7 + WAKE_WIDTH * 2 * there, 0, back + half * 0.7, -half);
            g2.fill(crescent);
        }
        g2.setTransform(board);
    }

    /** Slivers of wind behind a sprinter, each growing out from behind it and thinning away as it walks on. */
    private static void streaks(Graphics2D g2, EnemyRimDraw rim, Color color) {
        double r = rim.body().scale();
        double heading = rim.body().headingRadians();
        double backX = -Math.cos(heading);
        double backY = -Math.sin(heading);
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, STREAK_PALE), rim.alpha()));
        for (int i = 0; i < STREAKS; i++) {
            double drift = EnemyEffects.frac(rim.body().walked() / (r * STREAK_RADII_PER_CYCLE) + (double) i / STREAKS);
            double there = Math.sin(Math.PI * drift);
            double from = r * (STREAK_FROM + drift * STREAK_DRIFT);
            double x = rim.body().x() + backX * from;
            double y = rim.body().y() - r * (STREAK_LOWEST + STREAK_APART * i) + backY * from;
            double length = r * STREAK_LENGTH * there;
            g2.fill(FlatShapes.sliver(x, y, x + backX * length, y + backY * length, r * STREAK_WIDTH * there));
        }
    }

    /** The block of ice round a frozen enemy, seen from above: a kept picture placed whole. */
    static void paintIce(Graphics2D g2, EnemyIceDraw ice) {
        if (ice.alpha() <= 0f) {
            return;
        }
        int steps = Math.max(1, Math.round(IceShape.radius(ice.scale()) * ICE_STEPS_PER_PIXEL));
        double r = steps / ICE_STEPS_PER_PIXEL;
        Composite composite = g2.getComposite();
        if (ice.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, ice.alpha())));
        }
        Stamps.paint(g2, new IcePicture(ice.look(), ice.variant(), steps), ice.x(), ice.y(), r * 1.1 + 2,
                g -> drawIce(g, Ice.of(ice.look()), ice.variant(), r));
        g2.setComposite(composite);
    }

    /** Six facets round a flat top, each toned by how it faces the fixed light, and a glint on the lit side. */
    private static void drawIce(Graphics2D g, Ice ice, int variant, double r) {
        double[][] outer = IceShape.corners(variant, r);
        double[][] inner = IceShape.topCorners(variant, r);
        Color deep = BeingPainter.mix(ice.color(), ICE_DEEP, 0.4);
        Color pale = BeingPainter.mix(ice.color(), Color.WHITE, 0.62);
        g.setColor(EnemyEffects.faded(BeingPainter.mix(ice.color(), Color.WHITE, 0.3), ICE_TOP_ALPHA));
        g.fill(FlatShapes.polygon(inner));
        for (int i = 0; i < IceShape.SIDES; i++) {
            double lit = facetLight(i);
            g.setColor(EnemyEffects.faded(BeingPainter.mix(deep, pale, lit), ICE_FACET_ALPHA + ICE_FACET_LIT_ALPHA * lit));
            g.fill(facet(outer, inner, i));
        }
        g.setColor(EnemyEffects.faded(ice.glint(), ICE_GLINT_ALPHA));
        g.fill(glint(r * ICE_GLINT_X, r * ICE_GLINT_Y, Math.max(ICE_GLINT_LEAST / deviceZoom(g), ICE_GLINT_ARM * r)));
    }

    /** How much facet {@code i} faces the fixed light: 0 turned away, 1 square to it. */
    private static double facetLight(int i) {
        double middle = (i + 0.5) * Math.PI * 2 / IceShape.SIDES;
        return 0.5 + 0.5 * (Math.cos(middle) * LIGHT_X + Math.sin(middle) * LIGHT_Y);
    }

    private static Path2D.Double facet(double[][] outer, double[][] inner, int i) {
        int j = (i + 1) % IceShape.SIDES;
        Path2D.Double facet = new Path2D.Double();
        facet.moveTo(outer[i][0], outer[i][1]);
        facet.lineTo(outer[j][0], outer[j][1]);
        facet.lineTo(inner[j][0], inner[j][1]);
        facet.lineTo(inner[i][0], inner[i][1]);
        facet.closePath();
        return facet;
    }

    /** A four-pointed glint round {@code x, y}, {@code arm} from its middle to a tip. */
    private static Path2D.Double glint(double x, double y, double arm) {
        double waist = arm * 0.18;
        Path2D.Double star = new Path2D.Double();
        star.moveTo(x, y - arm);
        star.lineTo(x + waist, y - waist);
        star.lineTo(x + arm, y);
        star.lineTo(x + waist, y + waist);
        star.lineTo(x, y + arm);
        star.lineTo(x - waist, y + waist);
        star.lineTo(x - arm, y);
        star.lineTo(x - waist, y - waist);
        star.closePath();
        return star;
    }

    private static float deviceZoom(Graphics2D g) {
        return (float) Math.max(1e-3, g.getTransform().getScaleX());
    }

    static void paintBurst(Graphics2D g2, EnemyBurstDraw burst) {
        switch (burst.look()) {
            case ICE_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.FROST));
            case RUBY_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.RUBY));
            case SHADE_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.SHADE));
            case TOLL_RIPPLE -> paintRipple(g2, burst);
        }
    }

    /**
     * The ice breaking along its facets: the top melts first, the facets spring off along their facing, fall to the feet
     * {@code radiusY} below and melt there, glinting as they go. {@code radiusX} is the ice's reach.
     */
    private static void paintThaw(Graphics2D g2, EnemyBurstDraw burst, Ice ice) {
        float apart = burst.progress();
        double r = burst.radiusX();
        int variant = Math.floorMod((int) burst.seed(), IceShape.variants());
        double[][] outer = IceShape.corners(variant, r);
        double[][] inner = IceShape.topCorners(variant, r);
        Color deep = BeingPainter.mix(ice.color(), ICE_DEEP, 0.4);
        Color pale = BeingPainter.mix(ice.color(), Color.WHITE, 0.62);
        double top = burst.alpha() * Math.max(0, 1 - apart * 2.5);
        AffineTransform save = g2.getTransform();
        g2.translate(burst.x(), burst.y());
        if (top > 0) {
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(ice.color(), Color.WHITE, 0.3), ICE_TOP_ALPHA * top));
            g2.fill(FlatShapes.polygon(inner));
        }
        double shown = burst.alpha() * Math.min(1, (1 - apart) * 1.6);
        for (int i = 0; i < IceShape.SIDES; i++) {
            int j = (i + 1) % IceShape.SIDES;
            double lit = facetLight(i);
            double middle = (i + 0.5) * Math.PI * 2 / IceShape.SIDES;
            double cx = (outer[i][0] + outer[j][0] + inner[i][0] + inner[j][0]) / 4;
            double cy = (outer[i][1] + outer[j][1] + inner[i][1] + inner[j][1]) / 4;
            double out = r * (0.4 + 0.45 * (i % 2)) * Math.min(1, apart * 2);
            double fall = Math.min(r * 3.2 * apart * apart, burst.radiusY() - cy - r * 0.05 * (i % 3));
            AffineTransform at = new AffineTransform();
            at.translate(cx + Math.cos(middle) * out, cy + Math.sin(middle) * out * 0.5 + Math.max(0, fall));
            at.rotate((i % 2 == 0 ? 1 : -1) * 0.9 * apart);
            double size = 1 - 0.6 * apart;
            at.scale(size, size);
            at.translate(-cx, -cy);
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(deep, pale, lit), (ICE_FACET_ALPHA + ICE_FACET_LIT_ALPHA * lit) * shown));
            g2.fill(at.createTransformedShape(facet(outer, inner, i)));
            if (i % 2 == 0) {
                Point2D spark = at.transform(new Point2D.Double(outer[i][0] * 0.7 + outer[j][0] * 0.3,
                        outer[i][1] * 0.7 + outer[j][1] * 0.3), null);
                Glows.paint(g2, spark.getX(), spark.getY(), Math.max(2, 0.3 * r), ice.glint(), 0.7 * shown);
            }
        }
        g2.setTransform(save);
    }

    /** A thin ring running out from the feet over the ground as a stack of Toll lands, fading as it goes. */
    private static void paintRipple(Graphics2D g2, EnemyBurstDraw burst) {
        float p = (float) Easing.out(burst.progress());
        float rx = burst.radiusX() * (1f + p * (RIPPLE_REACH - 1f));
        float ry = rx * RIPPLE_SQUASH;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(0.8f, burst.radiusX() * RIPPLE_WIDTH_SHARE)));
        g2.setColor(EnemyEffects.faded(MarkerLooks.color(MarkerLook.TOLL), RIPPLE_ALPHA * (1f - burst.progress()) * burst.alpha()));
        g2.draw(new Ellipse2D.Float(burst.x() - rx, burst.y() - ry, rx * 2, ry * 2));
        g2.setStroke(stroke);
    }

    static void paintTint(Graphics2D g2, EnemyTintDraw tint) {
        if (tint.alpha() <= 0f) {
            return;
        }
        Stroke stroke = g2.getStroke();
        Shape body = EnemySprites.silhouette(tint.body());
        switch (tint.tint()) {
            case POISON -> {
                g2.setColor(EnemyEffects.faded(POISON_TINT, POISON_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case FREEZE -> {
                g2.setColor(EnemyEffects.faded(FROST, FROST_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case RUBY_FREEZE -> {
                g2.setColor(EnemyEffects.faded(RUBY, DARK_ICE_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case SHADE_FREEZE -> {
                g2.setColor(EnemyEffects.faded(SHADE, DARK_ICE_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
        }
        g2.setStroke(stroke);
    }
}
