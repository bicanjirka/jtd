package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.paint.GlyphShapes;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.IceLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Paints what a status makes of an enemy's body: the washes over it (poison, chill, the ice kinds' tints), the block of
 * ice round it, the shield's egg, and either breaking (the egg flying apart, the ice splintering). Every particle is a
 * pure function of the clock and the enemy's seed, so nothing is stored.
 */
final class EnemyStateArt {

    private static final Color SHIELD_RIM = new Color(0xFF, 0xDC, 0x78);
    private static final Color SHIELD_FLASH = new Color(0xFF, 0xF4, 0xC8);
    private static final Color SHIELD_HIGHLIGHT = new Color(0xFF, 0xF8, 0xE0);
    private static final float EGG_BREATH = 0.012f;
    private static final int POP_ARCS = 9;
    private static final float POP_GROWTH = 0.7f;

    private static final Color POISON_TINT = new Color(0x8F, 0xC2, 0x1F);

    private static final Color CHILL_TINT = new Color(0x8F, 0xD4, 0xFF);
    private static final Color CHILL_RIM = new Color(0xC8, 0xEC, 0xFF);

    /** How strong a poison tint is: enough to read as sick, little enough to keep the body's own colour. */
    private static final float POISON_TINT_ALPHA = 0.22f;

    private static final float FREEZE_TINT_ALPHA = 0.55f;

    private static final int ICE_SHARDS = 8;

    /** The blocks of ice, as vertices at radius one; each enemy keeps one. */
    private static final float[][][] ICE = {
        {{-1.5f, -1.15f}, {-.3f, -1.7f}, {1.25f, -1.4f}, {1.6f, -.1f}, {1.3f, 1.25f}, {-.15f, 1.55f}, {-1.45f, 1.2f}, {-1.7f, 0f}},
        {{-1.55f, 1.2f}, {-1.75f, -.2f}, {-1.15f, -.75f}, {-.95f, -1.9f}, {-.3f, -1.05f}, {.15f, -2.25f}, {.65f, -1.05f}, {1.2f, -1.75f},
            {1.35f, -.45f}, {1.7f, .25f}, {1.45f, 1.2f}, {0f, 1.5f}},
        {{-1.25f, 1.3f}, {-1.6f, .15f}, {-.95f, -1.1f}, {.1f, -2.05f}, {1.05f, -1.25f}, {1.55f, .3f}, {1.05f, 1.35f}, {-.05f, 1.6f}}
    };
    /** How far ice stands off what it encases, on screen. */
    private static final float ICE_MARGIN = 1.5f;
    private static final float[] ICE_FRACTIONS = {0f, 0.55f, 1f};
    private static final Ice FROST_ICE = new Ice(new Color(225, 246, 255), new Color(120, 195, 245),
            new Color(70, 140, 215), new Color(240, 251, 255), new Color(0xA8, 0xDC, 0xFF), EnemyEffects.FLAKE, Color.WHITE);
    private static final Ice RUBY_ICE = new Ice(new Color(0xF2, 0x9A, 0xAA), new Color(0xD0, 0x40, 0x5A),
            new Color(0x8A, 0x1C, 0x32), new Color(0xFF, 0xD6, 0xDE), new Color(0xE0, 0x60, 0x78),
            new Color(0xD0, 0x40, 0x5A), new Color(0xFF, 0xD6, 0xDE));
    private static final Ice SHADE_ICE = new Ice(new Color(0x7A, 0x84, 0x96), new Color(0x3C, 0x40, 0x50),
            new Color(0x1D, 0x1F, 0x26), new Color(0xA6, 0xE8, 0xC8), new Color(0x3C, 0x40, 0x50),
            new Color(0x3C, 0x40, 0x50), new Color(0xA6, 0xE8, 0xC8));

    private EnemyStateArt() {
    }

    /** The rim a boon lays along an enemy's edge; none is drawn yet. */
    static void paintRim(Graphics2D g2, EnemyRimDraw rim, int scale, SceneLight light) {
    }

    /**
     * One ice: its block lit from the top down, its rim, the tint it lays on the body it holds, and its shards, most
     * of them {@code shard} and every third {@code glint}.
     */
    private record Ice(Color top, Color middle, Color bottom, Color rim, Color tint, Color shard, Color glint) {

        static Ice of(IceLook look) {
            return switch (look) {
                case FROST -> FROST_ICE;
                case RUBY -> RUBY_ICE;
                case SHADE -> SHADE_ICE;
            };
        }
    }

    /** How many blocks of ice there are to choose from. */
    static int iceVariants() {
        return ICE.length;
    }

    /** How far ice of {@code variant} stands above the centre of what it encases at {@code scale}. */
    static float iceAbove(int variant, float scale) {
        float most = 0f;
        for (float[] point : ICE[variant]) {
            most = Math.max(most, -point[1]);
        }
        return most * scale + ICE_MARGIN * EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL;
    }

    /** How far ice of {@code variant} reaches below the centre of what it encases at {@code scale}. */
    static float iceBeneath(int variant, float scale) {
        float most = 0f;
        for (float[] point : ICE[variant]) {
            most = Math.max(most, point[1]);
        }
        return most * scale + ICE_MARGIN * EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL;
    }

    /** How far ice of {@code variant} reaches from the centre of what it encases at {@code scale}, in any direction. */
    static float iceReach(int variant, float scale) {
        float most = 0f;
        for (float[] point : ICE[variant]) {
            most = Math.max(most, (float) Math.hypot(point[0], point[1]));
        }
        return most * scale + ICE_MARGIN * 2 * EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL;
    }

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

    static void paintEgg(Graphics2D g2, EnemyEggDraw egg) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        EnemyEffects.enter(g2, egg.x(), egg.y());
        float breath = 1f + (float) Math.sin(egg.seconds() * 2.6 + egg.seed()) * EGG_BREATH;
        float rx = EnemyEffects.toScreen(egg.radiusX()) * breath;
        float ry = EnemyEffects.toScreen(egg.radiusY()) * (2f - breath);
        g2.setColor(EnemyEffects.faded(egg.flash() > 0f ? SHIELD_FLASH : SHIELD_RIM, (0.85 + egg.flash() * 0.15) * egg.alpha()));
        g2.setStroke(new BasicStroke(1f + egg.flash() * 0.6f));
        g2.draw(eggPath(rx, ry));
        g2.setColor(EnemyEffects.faded(SHIELD_HIGHLIGHT, 0.7 * egg.alpha()));
        g2.setStroke(new BasicStroke(1.2f));
        g2.translate(-rx * 0.36f, -ry * 0.5f);
        g2.rotate(-0.75);
        g2.draw(new Arc2D.Float(-rx * 0.24f, -ry * 0.15f, rx * 0.48f, ry * 0.3f, -171f, -162f, Arc2D.OPEN));
        g2.setStroke(stroke);
        g2.setTransform(save);
    }

    static void paintBurst(Graphics2D g2, EnemyBurstDraw burst) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        EnemyEffects.enter(g2, burst.x(), burst.y());
        switch (burst.look()) {
            case SHIELD_POP -> paintShieldPop(g2, burst);
            case ICE_SHARDS -> paintIceShards(g2, burst, FROST_ICE);
            case RUBY_SHARDS -> paintIceShards(g2, burst, RUBY_ICE);
            case SHADE_SHARDS -> paintIceShards(g2, burst, SHADE_ICE);
        }
        g2.setStroke(stroke);
        g2.setTransform(save);
    }

    /** The egg flying apart: pieces of its rim rushing outward and a pale flash where it was. */
    private static void paintShieldPop(Graphics2D g2, EnemyBurstDraw burst) {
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
    }

    /** The ice breaking: splinters thrown out from where it stood, falling a little as they go. */
    private static void paintIceShards(Graphics2D g2, EnemyBurstDraw burst, Ice ice) {
        float p = burst.progress();
        float rx = EnemyEffects.toScreen(burst.radiusX());
        float ry = EnemyEffects.toScreen(burst.radiusY());
        for (int i = 0; i < ICE_SHARDS; i++) {
            double s = burst.seed() + i * 5.3;
            double angle = EnemyEffects.TAU * (i + EnemyEffects.hash(s)) / ICE_SHARDS;
            double reach = 0.55 + Easing.out(p) * (0.7 + EnemyEffects.hash(s + 1) * 0.5);
            float size = (float) (1.6 + EnemyEffects.hash(s + 2) * 2.2) * (1f - p * 0.4f);
            double fall = p * p * 7;
            AffineTransform save = g2.getTransform();
            g2.translate(Math.cos(angle) * rx * reach, Math.sin(angle) * ry * reach + fall);
            g2.rotate(angle + p * 5 * (EnemyEffects.hash(s + 3) - 0.5));
            Path2D.Float shard = new Path2D.Float();
            shard.moveTo(size, 0);
            shard.lineTo(-size * 0.6f, -size * 0.5f);
            shard.lineTo(-size * 0.6f, size * 0.5f);
            shard.closePath();
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? ice.glint() : ice.shard(), (1f - p) * burst.alpha()));
            g2.fill(shard);
            g2.setTransform(save);
        }
    }

    static void paintTint(Graphics2D g2, EnemyTintDraw tint) {
        Stroke stroke = g2.getStroke();
        Shape body = EnemySprites.silhouette(tint.body());
        switch (tint.tint()) {
            case POISON -> {
                g2.setColor(EnemyEffects.faded(POISON_TINT, POISON_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case CHILL -> {
                g2.setColor(EnemyEffects.faded(CHILL_TINT, (0.1 + tint.strength() * 0.34) * tint.alpha()));
                g2.fill(body);
                g2.setColor(EnemyEffects.faded(CHILL_RIM, (0.35 + tint.strength() * 0.55) * tint.alpha()));
                g2.setStroke(new BasicStroke(EnemyEffects.BOARD_PIXELS_PER_SCREEN_PIXEL));
                g2.draw(body);
            }
            case FREEZE -> {
                g2.setColor(EnemyEffects.faded(FROST_ICE.tint(), FREEZE_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case RUBY_FREEZE -> {
                g2.setColor(EnemyEffects.faded(RUBY_ICE.tint(), FREEZE_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
            case SHADE_FREEZE -> {
                g2.setColor(EnemyEffects.faded(SHADE_ICE.tint(), FREEZE_TINT_ALPHA * tint.alpha()));
                g2.fill(body);
            }
        }
        g2.setStroke(stroke);
    }

    /** A translucent block lit from above, with facets from one hub and a glint that moves around its corners. */
    static void paintIce(Graphics2D g2, EnemyIceDraw ice) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        Paint paint = g2.getPaint();
        EnemyEffects.enter(g2, ice.x(), ice.y());
        float r = EnemyEffects.toScreen(ice.scale());
        float[][] unit = ICE[ice.variant()];
        float[][] points = new float[unit.length][2];
        Path2D.Float block = new Path2D.Float();
        for (int i = 0; i < unit.length; i++) {
            points[i][0] = unit[i][0] * r + Math.signum(unit[i][0]) * ICE_MARGIN;
            points[i][1] = unit[i][1] * r + Math.signum(unit[i][1]) * ICE_MARGIN;
            if (i == 0) {
                block.moveTo(points[i][0], points[i][1]);
            } else {
                block.lineTo(points[i][0], points[i][1]);
            }
        }
        block.closePath();
        float alpha = ice.alpha();
        Ice made = Ice.of(ice.look());
        g2.setPaint(new LinearGradientPaint(0f, -r * 2f, 0f, r * 1.6f + 0.01f, ICE_FRACTIONS,
                new Color[] {EnemyEffects.faded(made.top(), 0.72 * alpha), EnemyEffects.faded(made.middle(), 0.46 * alpha),
                    EnemyEffects.faded(made.bottom(), 0.62 * alpha)}));
        g2.fill(block);
        g2.setPaint(paint);
        float hubX = -r * 0.2f;
        float hubY = -r * 0.3f;
        g2.setColor(EnemyEffects.faded(Color.WHITE, 0.5 * alpha));
        g2.setStroke(new BasicStroke(0.9f));
        for (int i = 0; i < points.length; i += 2) {
            g2.draw(new Line2D.Float(hubX, hubY, points[i][0], points[i][1]));
        }
        Path2D.Float facet = new Path2D.Float();
        facet.moveTo(points[0][0], points[0][1]);
        facet.lineTo(points[1][0], points[1][1]);
        facet.lineTo(hubX, hubY);
        facet.closePath();
        g2.setColor(EnemyEffects.faded(Color.WHITE, 0.4 * alpha));
        g2.fill(facet);
        g2.setColor(EnemyEffects.faded(made.rim(), 0.95 * alpha));
        g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(block);
        double glint = ice.seconds() * 0.8 + ice.seed();
        float[] corner = points[(int) (Math.floor(glint) * 3 % points.length)];
        g2.translate(corner[0], corner[1]);
        g2.setColor(EnemyEffects.faded(Color.WHITE, Math.sin(EnemyEffects.frac(glint) * Math.PI) * alpha));
        g2.fill(GlyphShapes.starShape(4, 3.4f, 1.1f));
        g2.setStroke(stroke);
        g2.setTransform(save);
    }
}
