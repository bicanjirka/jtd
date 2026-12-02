package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyEggDraw;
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
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * Paints what a status makes of an enemy's body: the boon's rim on its outline, the washes over it (poison, chill, the
 * ice kinds' tints), the ice round it, the shield's egg, either breaking, and the ripple of a stack of Toll landing. The
 * ice and the egg are symbols of what the body is: drawn flat in screen space in one fixed light from the top left,
 * never through the board's angle or under its light, and kept as pictures. Every particle is a pure function of the
 * clock and the enemy's seed, so nothing is stored.
 */
final class EnemyStateArt {

    private static final Color SHIELD = MarkerLooks.color(MarkerLook.SHIELD);
    private static final Color SHIELD_RIM = BeingPainter.mix(SHIELD, Color.WHITE, 0.35);
    private static final Color SHIELD_LIT = BeingPainter.mix(SHIELD, Color.WHITE, 0.8);
    private static final Color SHIELD_GLINT = BeingPainter.mix(SHIELD, Color.WHITE, 0.7);
    private static final Color SHIELD_FLASH = new Color(0xFF, 0xF4, 0xC8);
    /** The egg's fill, clear in the middle and denser toward its edge, as a bubble seen from every side. */
    private static final float[] EGG_STOPS = {0f, 0.6f, 1f};
    private static final double[] EGG_ALPHAS = {0.04, 0.12, 0.38};
    /** The egg's rim, as a share of its smaller half-axis, and at least this many device pixels so it reads at 1x. */
    private static final float EGG_RIM_SHARE = 0.08f;
    private static final float EGG_RIM_LEAST = 1.5f;
    private static final float EGG_LIT_WIDTH = 1.6f;
    /** How long the glint takes to run once round the egg's rim, in seconds. */
    private static final double EGG_GLINT_LAP = 1 / 0.35;
    /** Kept eggs are sized in steps of this many to a board pixel. */
    private static final float EGG_STEPS_PER_PIXEL = 2f;
    private static final int POP_ARCS = 9;
    private static final float POP_GROWTH = 0.7f;

    private static final Color POISON_TINT = new Color(0x8F, 0xC2, 0x1F);
    private static final Color CHILL_TINT = new Color(140, 190, 255);
    private static final Color CHILL_RIM = new Color(0xD8, 0xEC, 0xFF);
    /** How strong a poison tint is: enough to read as sick, little enough to keep the body's own colour. */
    private static final float POISON_TINT_ALPHA = 0.22f;
    /** The chill's wash and its pale rim, the least and what the deepest slow adds; the rim's width a share of the body. */
    private static final double CHILL_WASH_LEAST = 0.08;
    private static final double CHILL_WASH_MORE = 0.3;
    private static final double CHILL_RIM_LEAST = 0.25;
    private static final double CHILL_RIM_MORE = 0.6;
    private static final float CHILL_RIM_SHARE = 0.16f;
    /** The tint the ice lays on the body seen through it: pale ice adds little, dark ice more. */
    private static final float FROST_TINT_ALPHA = 0.25f;
    private static final float DARK_ICE_TINT_ALPHA = 0.34f;

    /** How far the ice reaches from what it encases, as a share of its scale. */
    private static final float ICE_RADIUS_SHARE = 1.25f;
    private static final int ICE_SIDES = 6;
    /** The six corners of the ice seen from above, a little uneven so it reads as ice, not a cut gem; a block each turn. */
    private static final double[] ICE_CORNERS = {1.0, 0.93, 1.05, 0.96, 1.02, 0.91};
    private static final int ICE_VARIANTS = 3;
    /** The flat top, as a share of the ice, turned a little against the facets and set toward the light. */
    private static final double ICE_TOP_SHARE = 0.48;
    private static final double ICE_TOP_TURN = 0.12;
    private static final double ICE_TOP_SHIFT_X = 0.05;
    private static final double ICE_TOP_SHIFT_Y = 0.06;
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
    private static final int STREAKS = 2;
    private static final float STREAK_LENGTH = 0.9f;
    private static final float STREAK_DRIFT = 0.4f;
    private static final float STREAK_WIDTH = 0.09f;
    private static final float STREAK_ALPHA = 0.7f;
    private static final float STREAK_RADII_PER_CYCLE = 2.5f;
    /** A hastened enemy's after-image: how far behind it, in body radii, and how strong. */
    private static final float ECHO_BEHIND = 0.9f;
    private static final float ECHO_ALPHA = 0.28f;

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

    private record EggPicture(int widthSteps, int heightSteps, boolean flaring) {
    }

    /**
     * The rim of the strongest boon on the body's outline, baked into its picture and laid over it; a sprinter's streaks
     * behind it and a hastened enemy's after-image as it speeds on.
     */
    static void paintRim(Graphics2D g2, EnemyRimDraw rim, int scale, SceneLight light) {
        if (rim.alpha() <= 0f) {
            return;
        }
        if (rim.held() && rim.boon() == MarkerLook.HASTENED) {
            double heading = rim.body().headingRadians();
            float behind = rim.body().scale() * ECHO_BEHIND;
            EnemySprites.paintEcho(g2, rim.body(), (float) -Math.cos(heading) * behind,
                    (float) -Math.sin(heading) * behind, light, ECHO_ALPHA * rim.alpha());
        }
        Color boon = EnemyLooks.givenColor(rim.boon());
        Color lit = rim.boon() == MarkerLook.SPELLPROOF ? BeingPainter.mix(boon, Color.WHITE, SPELLPROOF_LIFT) : boon;
        EnemySprites.paintRimmed(g2, rim.body(), lit, light, rim.alpha());
        if (rim.held() && rim.boon() == MarkerLook.SPRINTING) {
            streaks(g2, rim, boon);
        }
    }

    /** Two short streaks behind a sprinter, drifting back as it walks. */
    private static void streaks(Graphics2D g2, EnemyRimDraw rim, Color color) {
        Stroke stroke = g2.getStroke();
        float r = rim.body().scale();
        double heading = rim.body().headingRadians();
        float backX = (float) -Math.cos(heading);
        float backY = (float) -Math.sin(heading);
        g2.setStroke(new BasicStroke(r * STREAK_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < STREAKS; i++) {
            double drift = EnemyEffects.frac(rim.body().walked() / (r * STREAK_RADII_PER_CYCLE) + i * 0.5);
            float from = r * (1.1f + (float) drift * STREAK_DRIFT);
            float up = r * (0.55f + 0.5f * i);
            float x0 = rim.body().x() + backX * from;
            float y0 = rim.body().y() - up + backY * from;
            g2.setColor(EnemyEffects.faded(color, STREAK_ALPHA * rim.alpha() * (1 - drift)));
            g2.draw(new Line2D.Float(x0, y0, x0 + backX * r * STREAK_LENGTH,
                    y0 + backY * r * STREAK_LENGTH));
        }
        g2.setStroke(stroke);
    }

    /** How many blocks of ice there are to choose from. */
    static int iceVariants() {
        return ICE_VARIANTS;
    }

    /** How far the ice reaches from the middle of what it encases at {@code scale}. */
    static float iceRadius(float scale) {
        return scale * ICE_RADIUS_SHARE;
    }

    /** How far ice of {@code variant} stands above the centre of what it encases at {@code scale}. */
    static float iceAbove(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, iceRadius(scale))) {
            most = Math.max(most, -corner[1]);
        }
        return (float) most;
    }

    /** How far ice of {@code variant} reaches below the centre of what it encases at {@code scale}. */
    static float iceBeneath(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, iceRadius(scale))) {
            most = Math.max(most, corner[1]);
        }
        return (float) most;
    }

    /** How far ice of {@code variant} reaches from the centre of what it encases at {@code scale}, in any direction. */
    static float iceReach(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, iceRadius(scale))) {
            most = Math.max(most, Math.hypot(corner[0], corner[1]));
        }
        return (float) most;
    }

    /** The six corners of the ice of {@code variant} at {@code r}, round its middle. */
    private static double[][] corners(int variant, double r) {
        double[][] outer = new double[ICE_SIDES][];
        for (int i = 0; i < ICE_SIDES; i++) {
            double angle = i * Math.PI * 2 / ICE_SIDES;
            double k = ICE_CORNERS[(i + variant * 2) % ICE_SIDES];
            outer[i] = new double[] {Math.cos(angle) * r * k, Math.sin(angle) * r * k};
        }
        return outer;
    }

    /** The corners of the flat top inside the ice of {@code variant} at {@code r}. */
    private static double[][] topCorners(int variant, double r) {
        double[][] inner = new double[ICE_SIDES][];
        for (int i = 0; i < ICE_SIDES; i++) {
            double angle = i * Math.PI * 2 / ICE_SIDES + ICE_TOP_TURN;
            double k = ICE_CORNERS[(i + variant * 2) % ICE_SIDES] * ICE_TOP_SHARE;
            inner[i] = new double[] {Math.cos(angle) * r * k - ICE_TOP_SHIFT_X * r, Math.sin(angle) * r * k - ICE_TOP_SHIFT_Y * r};
        }
        return inner;
    }

    /** The block of ice round a frozen enemy, seen from above: a kept picture placed whole. */
    static void paintIce(Graphics2D g2, EnemyIceDraw ice) {
        if (ice.alpha() <= 0f) {
            return;
        }
        int steps = Math.max(1, Math.round(iceRadius(ice.scale()) * ICE_STEPS_PER_PIXEL));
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
        double[][] outer = corners(variant, r);
        double[][] inner = topCorners(variant, r);
        Color deep = BeingPainter.mix(ice.color(), ICE_DEEP, 0.4);
        Color pale = BeingPainter.mix(ice.color(), Color.WHITE, 0.62);
        g.setColor(EnemyEffects.faded(BeingPainter.mix(ice.color(), Color.WHITE, 0.3), ICE_TOP_ALPHA));
        g.fill(polygon(inner));
        for (int i = 0; i < ICE_SIDES; i++) {
            double lit = facetLight(i);
            g.setColor(EnemyEffects.faded(BeingPainter.mix(deep, pale, lit), ICE_FACET_ALPHA + ICE_FACET_LIT_ALPHA * lit));
            g.fill(facet(outer, inner, i));
        }
        g.setColor(EnemyEffects.faded(ice.glint(), ICE_GLINT_ALPHA));
        g.fill(glint(r * ICE_GLINT_X, r * ICE_GLINT_Y, Math.max(ICE_GLINT_LEAST / deviceZoom(g), ICE_GLINT_ARM * r)));
    }

    /** How much facet {@code i} faces the fixed light: 0 turned away, 1 square to it. */
    private static double facetLight(int i) {
        double middle = (i + 0.5) * Math.PI * 2 / ICE_SIDES;
        return 0.5 + 0.5 * (Math.cos(middle) * LIGHT_X + Math.sin(middle) * LIGHT_Y);
    }

    private static Path2D.Double facet(double[][] outer, double[][] inner, int i) {
        int j = (i + 1) % ICE_SIDES;
        Path2D.Double facet = new Path2D.Double();
        facet.moveTo(outer[i][0], outer[i][1]);
        facet.lineTo(outer[j][0], outer[j][1]);
        facet.lineTo(inner[j][0], inner[j][1]);
        facet.lineTo(inner[i][0], inner[i][1]);
        facet.closePath();
        return facet;
    }

    private static Path2D.Double polygon(double[][] points) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(points[0][0], points[0][1]);
        for (int i = 1; i < points.length; i++) {
            path.lineTo(points[i][0], points[i][1]);
        }
        path.closePath();
        return path;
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

    /** The egg's outline round its middle, half as wide as {@code rx} and as high as {@code ry}. */
    private static Path2D eggPath(float rx, float ry) {
        Path2D.Float egg = new Path2D.Float();
        egg.moveTo(0, -ry);
        egg.curveTo(rx * 0.72f, -ry, rx, -ry * 0.18f, rx, ry * 0.2f);
        egg.curveTo(rx, ry * 0.72f, rx * 0.58f, ry * 0.92f, 0, ry * 0.92f);
        egg.curveTo(-rx * 0.58f, ry * 0.92f, -rx, ry * 0.72f, -rx, ry * 0.2f);
        egg.curveTo(-rx, -ry * 0.18f, -rx * 0.72f, -ry, 0, -ry);
        egg.closePath();
        return egg;
    }

    /**
     * A shield's egg round the body, as a bubble looks from every side: a clear middle that thickens to its edge, a crisp
     * bright rim, a highlight on the lit side, a glint running slowly round the rim, and the rim flaring on a large hit.
     */
    static void paintEgg(Graphics2D g2, EnemyEggDraw egg) {
        if (egg.alpha() <= 0f) {
            return;
        }
        int wide = Math.max(1, Math.round(egg.radiusX() * EGG_STEPS_PER_PIXEL));
        int high = Math.max(1, Math.round(egg.radiusY() * EGG_STEPS_PER_PIXEL));
        float rx = wide / EGG_STEPS_PER_PIXEL;
        float ry = high / EGG_STEPS_PER_PIXEL;
        double reach = Math.max(rx, ry) + 2;
        Composite composite = g2.getComposite();
        float alpha = Math.min(1f, egg.alpha());
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new EggPicture(wide, high, false), egg.x(), egg.y(), reach, g -> drawEgg(g, rx, ry));
        if (egg.flash() > 0f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, egg.flash() * alpha)));
            Stamps.paint(g2, new EggPicture(wide, high, true), egg.x(), egg.y(), reach + 2, g -> drawFlare(g, rx, ry));
        }
        g2.setComposite(composite);
        double run = EnemyEffects.frac(egg.seconds() / EGG_GLINT_LAP + egg.seed()) * EnemyEffects.TAU;
        float rim = Math.max(EGG_RIM_LEAST / deviceZoom(g2), EGG_RIM_SHARE * Math.min(rx, ry));
        Glows.paint(g2, egg.x() + Math.cos(run) * rx * 0.98, egg.y() + Math.sin(run) * ry * (Math.sin(run) > 0 ? 0.9 : 0.98),
                rim * 3, SHIELD_GLINT, 0.9 * alpha);
    }

    private static void drawEgg(Graphics2D g, float rx, float ry) {
        Shape shell = eggPath(rx, ry);
        Color[] fill = new Color[EGG_ALPHAS.length];
        for (int i = 0; i < fill.length; i++) {
            fill[i] = EnemyEffects.faded(SHIELD, EGG_ALPHAS[i]);
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Float(0, 0), Math.max(rx, ry), EGG_STOPS, fill));
        g.fill(shell);
        float rim = Math.max(EGG_RIM_LEAST / deviceZoom(g), EGG_RIM_SHARE * Math.min(rx, ry));
        g.setStroke(new BasicStroke(rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(EnemyEffects.faded(SHIELD_RIM, 0.9));
        g.draw(shell);
        g.setStroke(new BasicStroke(rim * EGG_LIT_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(EnemyEffects.faded(SHIELD_LIT, 0.85));
        g.draw(new Arc2D.Float(-rx * 0.74f, -ry * 0.8f, rx * 1.48f, ry * 1.5f, 105f, 60f, Arc2D.OPEN));
        float spot = Math.max(1.2f / deviceZoom(g), rim * 0.9f);
        g.setColor(EnemyEffects.faded(Color.WHITE, 0.95));
        g.fill(new Ellipse2D.Float(-rx * 0.5f - spot, -ry * 0.5f - spot, spot * 2, spot * 2));
    }

    /** The rim lit up by a large hit. */
    private static void drawFlare(Graphics2D g, float rx, float ry) {
        float rim = Math.max(EGG_RIM_LEAST / deviceZoom(g), EGG_RIM_SHARE * Math.min(rx, ry));
        g.setStroke(new BasicStroke(rim * 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(SHIELD_FLASH);
        g.draw(eggPath(rx, ry));
    }

    private static float deviceZoom(Graphics2D g) {
        return (float) Math.max(1e-3, g.getTransform().getScaleX());
    }

    static void paintBurst(Graphics2D g2, EnemyBurstDraw burst) {
        switch (burst.look()) {
            case SHIELD_POP -> paintShieldPop(g2, burst);
            case ICE_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.FROST));
            case RUBY_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.RUBY));
            case SHADE_SHARDS -> paintThaw(g2, burst, Ice.of(IceLook.SHADE));
            case TOLL_RIPPLE -> paintRipple(g2, burst);
        }
    }

    /** The egg flying apart: pieces of its rim rushing outward and a pale flash where it was. */
    private static void paintShieldPop(Graphics2D g2, EnemyBurstDraw burst) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        EnemyEffects.enter(g2, burst.x(), burst.y());
        float p = burst.progress();
        float rx = EnemyEffects.toScreen(burst.radiusX());
        float ry = EnemyEffects.toScreen(burst.radiusY());
        float grow = 1f + p * POP_GROWTH;
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(EnemyEffects.faded(SHIELD_RIM, (1f - p) * burst.alpha()));
        for (int i = 0; i < POP_ARCS; i++) {
            double from = EnemyEffects.TAU * i / POP_ARCS + 0.3;
            double to = from + EnemyEffects.TAU / POP_ARCS * 0.42 * (1 - p * 0.5);
            g2.draw(new Line2D.Double(Math.cos(from) * rx * grow, Math.sin(from) * ry * grow,
                    Math.cos(to) * rx * grow, Math.sin(to) * ry * grow));
        }
        float flash = 0.5f - p * 1.6f;
        if (flash > 0f) {
            g2.setColor(EnemyEffects.faded(SHIELD_FLASH, flash * burst.alpha()));
            g2.fill(eggPath(rx * (1f + p * 0.2f), ry * (1f + p * 0.2f)));
        }
        g2.setStroke(stroke);
        g2.setTransform(save);
    }

    /**
     * The ice breaking along its facets: the top melts first, the facets spring off along their facing, fall to the feet
     * {@code radiusY} below and melt there, glinting as they go. {@code radiusX} is the ice's reach.
     */
    private static void paintThaw(Graphics2D g2, EnemyBurstDraw burst, Ice ice) {
        float apart = burst.progress();
        double r = burst.radiusX();
        int variant = Math.floorMod((int) burst.seed(), ICE_VARIANTS);
        double[][] outer = corners(variant, r);
        double[][] inner = topCorners(variant, r);
        Color deep = BeingPainter.mix(ice.color(), ICE_DEEP, 0.4);
        Color pale = BeingPainter.mix(ice.color(), Color.WHITE, 0.62);
        double top = burst.alpha() * Math.max(0, 1 - apart * 2.5);
        AffineTransform save = g2.getTransform();
        g2.translate(burst.x(), burst.y());
        if (top > 0) {
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(ice.color(), Color.WHITE, 0.3), ICE_TOP_ALPHA * top));
            g2.fill(polygon(inner));
        }
        double shown = burst.alpha() * Math.min(1, (1 - apart) * 1.6);
        for (int i = 0; i < ICE_SIDES; i++) {
            int j = (i + 1) % ICE_SIDES;
            double lit = facetLight(i);
            double middle = (i + 0.5) * Math.PI * 2 / ICE_SIDES;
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
            case CHILL -> {
                g2.setColor(EnemyEffects.faded(CHILL_TINT, (CHILL_WASH_LEAST + tint.strength() * CHILL_WASH_MORE) * tint.alpha()));
                g2.fill(body);
                g2.setColor(EnemyEffects.faded(CHILL_RIM, (CHILL_RIM_LEAST + tint.strength() * CHILL_RIM_MORE) * tint.alpha()));
                g2.setStroke(new BasicStroke(Math.max(EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL,
                        tint.body().scale() * CHILL_RIM_SHARE * tint.strength()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(body);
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
