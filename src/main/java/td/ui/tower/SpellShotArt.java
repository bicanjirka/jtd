package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.CurseDraw;
import td.ui.render.EffectLook;
import td.ui.render.FlightTrail;
import td.ui.render.HexGlyph;
import td.ui.render.SpellOrbDraw;
import td.ui.render.StandingMotif;
import td.ui.render.StormCloudDraw;
import td.ui.render.ThunderboltDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * What the spellcasting Bursts send flying and strike with: the Stormcaller's ball lightning and its Thunderstrike,
 * the Hexer's orb and its curses.
 */
final class SpellShotArt {

    private static final Color STORM_DEEP = new Color(0x1c3c9a);
    /** The small storm a Thunderstrike falls from: how high over its enemy, how far it may drift aside, in cells. */
    private static final double STORM_HEIGHT = 2.2;
    /** The strike's glow on the ground and its white flash where the bolt lands, in cells, and how strong. */
    private static final double STRIKE_GLOW = 0.6;
    private static final double STRIKE_GLOW_ALPHA = 0.55;
    private static final double STRIKE_FLASH = 0.3;
    private static final double STRIKE_FLASH_ALPHA = 0.6;
    private static final double STORM_DRIFT = 0.6;
    /** The storm's puffs round its middle, each its x, y and size in cells. */
    private static final double[][] STORM_PUFFS = {{-0.2, -0.03, 0.18}, {0.18, -0.02, 0.17}, {0, -0.12, 0.22}};
    /** A Storm Cloud's puffs round its middle, each its x, y and size in cells. */
    private static final double[][] CLOUD_PUFFS = {{-0.46, 0.04, 0.26}, {0.46, 0.05, 0.25}, {-0.2, -0.1, 0.34},
            {0.22, -0.08, 0.32}, {0, 0.1, 0.3}};
    private static final int BOLT_JOINTS = 5;
    private static final Color KERNEL = new Color(0x140a1e);
    private static final Color DEMON = new Color(0x1a0d29);

    /** An orb's light in its radius, and how fast a ball of lightning bristles, a tail's length. */
    private static final double ORB_HALO = 2.6;
    private static final double ORB_HALO_ALPHA = 0.5;
    private static final double CRACKLE = 9;
    /** How broad the smoke leaves an orb, in its radius: broader than the orb, so the orb burns in it and has no tail stuck on. */
    private static final double ORB_SMOKE = 1.35;
    private static final double ORB_SHADOW = 0.8;

    /** From what zoom a curse wears its rune ring; below it the kernel and glyph grow into the ring's room. */
    private static final double RING_FROM_ZOOM = 2;
    private static final double BARE_GROWTH = 1.35;
    /** A curse's rune ring, kernel and glyph, in its radius, and how fast the ring turns, radians a second. */
    private static final double RING = 0.82;
    private static final double KERNEL_SHARE = 0.56;
    private static final double GLYPH_SHARE = 0.43;
    private static final double DEMON_SIZE = 2.3;
    private static final double DEMON_UPPER = 0.37;
    private static final double RING_TURN = 2.4;
    /** The ring has six runes, so it looks the same every sixth of a turn; that sixth is kept in this many steps. */
    private static final int TURN_STEPS = 12;
    /** How large a head a curse's tail is cut for, in its radius. */
    private static final double CURSE_TAIL = 0.8;
    private static final double CURSE_HALO = 2.1;
    private static final double CURSE_HALO_ALPHA = 0.55;
    /** Radii are kept in quarters of a pixel. */
    private static final float RADIUS_STEPS = 4f;

    private SpellShotArt() {
    }

    // ---- curses ----------------------------------------------------------------------------------------------------

    /** What a curse's head is kept by: its glyph, whether it wears its ring, the ring's turn, its radius. */
    private record CurseLook(HexGlyph glyph, boolean ringed, int turn, int radius) {
    }

    /**
     * A curse in flight: a ribbon of smoke in its hex's colour behind it, its halo, then a dark kernel with the hex's glyph,
     * ringed by six rune strokes that turn as it flies. The Doom carries the head that will bite. Below
     * {@link #RING_FROM_ZOOM} the ring is dropped and the kernel and glyph take its room, so the glyph keeps its pixels.
     */
    static void curse(Graphics2D g2, CurseDraw curse, int scale) {
        Color color = SpellArt.hexColor(curse.glyph());
        double r = curse.radius();
        BlastPen.round(g2, curse.x(), curse.y(), scale, pen -> SpellTails.smoke(pen, curse.trail(), scale,
                r / scale * CURSE_TAIL, 0.9, ParticleArt.mix(KERNEL, color, 0.6), color));
        TowerLifeArt.glow(g2, curse.x(), curse.y(), r * CURSE_HALO, color, CURSE_HALO_ALPHA);
        boolean ringed = g2.getTransform().getScaleX() >= RING_FROM_ZOOM;
        double sixth = Math.PI / 3;
        double turn = curse.seconds() * RING_TURN % sixth;
        int step = ringed ? (int) (turn / sixth * TURN_STEPS) : 0;
        float kept = Math.max(1, Math.round(curse.radius() * RADIUS_STEPS)) / RADIUS_STEPS;
        CurseLook look = new CurseLook(curse.glyph(), ringed, step, Math.round(kept * RADIUS_STEPS));
        Stamps.paint(g2, look, curse.x(), curse.y(), kept * 2, g -> curseHead(g, look, color, kept));
    }

    /** A curse's head round the pen's origin, {@code r} its radius. */
    private static void curseHead(Graphics2D g, CurseLook look, Color color, double r) {
        double grow = look.ringed() ? 1 : BARE_GROWTH;
        double kernel = r * KERNEL_SHARE * grow;
        g.setColor(ParticleArt.mix(KERNEL, color, 0.25));
        g.fill(ParticleArt.disc(0, 0, kernel));
        g.setColor(ParticleArt.mix(KERNEL, color, 0.4));
        g.fill(ParticleArt.disc(-kernel * 0.2, -kernel * 0.2, kernel * 0.62));
        if (look.ringed()) {
            runeRing(g, r * RING, r, Math.PI / 3 * look.turn() / TURN_STEPS, color);
        }
        double s = r * GLYPH_SHARE * grow;
        if (look.glyph() == HexGlyph.DOOM) {
            double size = DEMON_SIZE * s;
            AffineTransform place = AffineTransform.getTranslateInstance(0, DEMON_UPPER * size);
            place.scale(size, size);
            Shape head = place.createTransformedShape(look.ringed() ? DoomHeadShapes.CURSE_RINGED : DoomHeadShapes.CURSE_SPLAYED);
            g.setStroke(new BasicStroke((float) Math.max(0.6, r * 0.13), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(ParticleArt.mix(color, Color.WHITE, 0.2));
            g.draw(head);
            g.setColor(DEMON);
            g.fill(head);
            g.setColor(ParticleArt.mix(color, Color.WHITE, 0.85));
            g.fill(place.createTransformedShape(DoomHeadShapes.EYES));
            return;
        }
        g.setColor(ParticleArt.mix(color, Color.WHITE, 0.55));
        g.fill(SpellArt.glyph(look.glyph(), 0, 0, s));
    }

    /** A ring of six rune strokes {@code r} round the pen's origin, turned {@code turn} radians, over a faint whole ring. */
    private static void runeRing(Graphics2D g, double r, double radius, double turn, Color color) {
        g.setStroke(new BasicStroke((float) (radius * 0.32), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(TowerLifeArt.faded(color, 0.18));
        g.draw(ParticleArt.disc(0, 0, r));
        g.setStroke(new BasicStroke((float) Math.max(0.6, radius * 0.11), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(TowerLifeArt.faded(ParticleArt.mix(color, Color.WHITE, 0.3), 0.95));
        double start = Math.toDegrees(turn);
        for (int i = 0; i < 6; i++) {
            g.draw(new Arc2D.Double(-r, -r, r * 2, r * 2, start + i * 60, 38, Arc2D.OPEN));
            double a = Math.toRadians(start + i * 60 + 49);
            g.draw(new Line2D.Double(Math.cos(a) * r * 0.84, -Math.sin(a) * r * 0.84, Math.cos(a) * r * 1.16,
                    -Math.sin(a) * r * 1.16));
        }
    }

    // ---- orbs ------------------------------------------------------------------------------------------------------

    /** A spell in flight: its shadow, the light it gives off, its tail, then its head. */
    static void orb(Graphics2D g2, SpellOrbDraw orb, int scale) {
        LobShadow.paint(g2, orb.x(), orb.y(), orb.radius() * ORB_SHADOW, 1);
        BlastPen.round(g2, orb.x(), orb.y() - orb.lift(), scale, pen -> {
            double r = orb.radius() / scale;
            switch (orb.look()) {
                case BALL_LIGHTNING -> ballLightning(pen, orb.trail(), scale, r);
                case ARCANE_ORB -> arcaneOrb(pen, orb.trail(), scale, r);
            }
        });
    }

    /** A white ball bristling with short points that grow and sink as it flies. */
    private static void ballLightning(BlastPen pen, FlightTrail trail, double unit, double r) {
        pen.glow(0, 0, r * ORB_HALO, EffectLook.STORM_BLAST, ORB_HALO_ALPHA);
        SpellTails.bolt(pen, trail, unit, r);
        pen.fill(StormBlastArt.spiked(r * 1.2, trail.laid() * CRACKLE, trail.seed()), EffectLook.STORM_BLAST, 1);
        pen.disc(r * 0.74, EffectLook.STORM_LIT, 1);
    }

    /** A dark ball lit from the upper left, the souls it holds winding out behind it. */
    private static void arcaneOrb(BlastPen pen, FlightTrail trail, double unit, double r) {
        pen.glow(0, 0, r * ORB_HALO, EffectLook.HEX_SMOKE, ORB_HALO_ALPHA);
        SpellTails.smoke(pen, trail, unit, r, ORB_SMOKE, BlastPen.color(EffectLook.HEX_SMOKE), BlastPen.color(EffectLook.HEX_LIT));
        pen.disc(r * ORB_SMOKE, EffectLook.HEX_SMOKE, 1);
        pen.disc(r * 1.05, EffectLook.HEX_SHADE, 1);
        pen.fill(BlastPen.circle(-r * 0.13, -r * 0.16, r * 0.82), EffectLook.HEX_SMOKE, 1);
        pen.fill(BlastPen.circle(-r * 0.3, -r * 0.36, r * 0.42), EffectLook.HEX_LIT, 1);
    }

    // ---- the Thunderstrike -----------------------------------------------------------------------------------------

    /**
     * A Thunderstrike: one broad painted stroke from a small storm over its enemy down onto it, a glow round a lit core
     * with its shaded side down the screen, striking twice as it fades, and a modest glow where it lands.
     */
    static void thunderbolt(Graphics2D g2, ThunderboltDraw bolt, int scale, SceneLight light) {
        double p = bolt.progress();
        double cell = bolt.scale();
        double restrike = p > 0.32 && p < 0.42 ? 1 : 0;
        double strength = Math.max(restrike, p < SpellArt.FLASH_SHARE ? 1 : 1 - (p - SpellArt.FLASH_SHARE) / (1 - SpellArt.FLASH_SHARE));
        double x = bolt.x();
        double y = bolt.y();
        double ground = 1 - p;
        TowerLifeArt.glow(g2, x, y, cell * STRIKE_GLOW, SpellArt.STORM_GLOW, STRIKE_GLOW_ALPHA * ground);
        double stormY = y - cell * STORM_HEIGHT;
        double stormX = x + (ParticleArt.hash(bolt.seed(), 99) - 0.5) * cell * STORM_DRIFT;
        if (strength > 0.02) {
            Stroke stroke = g2.getStroke();
            Path2D.Double main = boltPath(stormX, stormY, x, y, cell, bolt.seed() + (p > 0.32 ? 1 : 0));
            SpellArt.stroke(g2, main, cell * 0.22, SpellArt.STORM_GLOW, 0.25 * strength);
            AffineTransform shade = AffineTransform.getTranslateInstance(cell * 0.03, cell * 0.025);
            SpellArt.stroke(g2, shade.createTransformedShape(main), cell * 0.09, STORM_DEEP, 0.85 * strength);
            SpellArt.stroke(g2, main, cell * 0.08, SpellArt.STORM_BODY, strength);
            SpellArt.stroke(g2, main, cell * 0.035, Color.WHITE, strength);
            TowerLifeArt.glow(g2, x, y, cell * STRIKE_FLASH, Color.WHITE, STRIKE_FLASH_ALPHA * strength);
            g2.setStroke(stroke);
        }
        float storm = (float) Math.min(1, ground * 2.5);
        for (int k = 0; k < STORM_PUFFS.length; k++) {
            BeingStamps.paint(g2, StandingMotif.PUFF, EffectLook.STORM_CLOUD, 0, (float) (stormX + STORM_PUFFS[k][0] * cell),
                    (float) (stormY + STORM_PUFFS[k][1] * cell), (float) STORM_PUFFS[k][2], scale,
                    light, storm, k);
        }
    }

    /** A Storm Cloud: a few dark puffs, as the Thunderstrike's storm but wider, hanging over its ground point. */
    static void stormCloud(Graphics2D g2, StormCloudDraw cloud, int scale, SceneLight light) {
        double cell = cloud.scale();
        double y = cloud.y() - cell * StormCloudDraw.HEIGHT_CELLS;
        for (int k = 0; k < CLOUD_PUFFS.length; k++) {
            BeingStamps.paint(g2, StandingMotif.PUFF, EffectLook.STORM_CLOUD, 0, (float) (cloud.x() + CLOUD_PUFFS[k][0] * cell),
                    (float) (y + CLOUD_PUFFS[k][1] * cell), (float) CLOUD_PUFFS[k][2], scale, light, cloud.alpha(),
                    Math.floorMod(cloud.seed() + k, BeingStamps.POSES));
        }
    }

    /** The bolt from its storm down to the ground at {@code x, y}: a few straight joints, swinging less near the ground. */
    private static Path2D.Double boltPath(double fromX, double fromY, double x, double y, double cell, int seed) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(fromX, fromY);
        for (int i = 1; i < BOLT_JOINTS; i++) {
            double t = (double) i / BOLT_JOINTS;
            double swing = cell * 0.4 * (1 - t * 0.6);
            path.lineTo(fromX + (x - fromX) * t + (ParticleArt.hash(seed, i) - 0.5) * 2 * swing,
                    fromY + (y - fromY) * t);
        }
        path.lineTo(x, y);
        return path;
    }
}
