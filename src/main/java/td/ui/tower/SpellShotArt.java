package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.render.CurseDraw;
import td.ui.render.SpellOrbDraw;
import td.ui.render.ThunderboltDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * What the spellcasting Bursts send flying and strike with: the Stormcaller's ball lightning and its Thunderstrike,
 * the Hexer's orb and its curses.
 */
final class SpellShotArt {

    private static final Color STORM_DEEP = new Color(0x1c3c9a);

    private static final Color RUNE_BACK = new Color(0x140a1e);

    /** How often a crackle takes new joints, a second. */
    private static final double CRACKLE_HZ = 6;
    private SpellShotArt() {
    }

    // ---- runes and curses ------------------------------------------------------------------------------------------

    /** A ring of six rune strokes, turned {@code turn} radians, with the gaps between them. */
    private static void runeRing(Graphics2D g2, double x, double y, double r, double width, double turn, Color color,
                                 double alpha) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(0.8, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(color, alpha));
        double start = Math.toDegrees(turn);
        for (int i = 0; i < 6; i++) {
            g2.draw(new Arc2D.Double(x - r, y - r, r * 2, r * 2, start + i * 60, 38, Arc2D.OPEN));
            double a = Math.toRadians(start + i * 60 + 49);
            g2.draw(new Line2D.Double(x + Math.cos(a) * r * 0.86, y - Math.sin(a) * r * 0.86,
                    x + Math.cos(a) * r * 1.14, y - Math.sin(a) * r * 1.14));
        }
        g2.setStroke(stroke);
    }

    /** A curse in flight: its tail, then its head, a dark seal ringed in its hex's colour with the rune at its heart. */
    static void curse(Graphics2D g2, CurseDraw curse) {
        Color color = SpellArt.hexColor(curse.glyph());
        double r = curse.radius();
        ShellTrailArt.trail(g2, curse.trail(), r);
        TowerLifeArt.glow(g2, curse.x(), curse.y(), r * 3, color, 0.7);
        g2.setColor(TowerLifeArt.faded(ParticleArt.mix(RUNE_BACK, color, 0.25), 0.92));
        g2.fill(ParticleArt.disc(curse.x(), curse.y(), r));
        runeRing(g2, curse.x(), curse.y(), r, r * 0.14, curse.seconds() * 2.4, color, 1);
        g2.setColor(ParticleArt.mix(color, Color.WHITE, 0.35));
        g2.fill(SpellArt.glyph(curse.glyph(), curse.x(), curse.y(), r * 0.66));
    }

    // ---- orbs ------------------------------------------------------------------------------------------------------

    /** A spell in flight: its shadow, its tail, then its head. */
    static void orb(Graphics2D g2, SpellOrbDraw orb) {
        double r = orb.radius();
        double x = orb.x();
        double y = orb.y() - orb.lift();
        ParticleArt.flat(g2, orb.x(), orb.y(), r * 0.9, SpellArt.SHOCK_BLACK, 0.28);
        ShellTrailArt.trail(g2, orb.trail(), r);
        switch (orb.look()) {
            case BALL_LIGHTNING -> ballLightning(g2, x, y, r, orb.seconds());
            case ARCANE_ORB -> arcaneOrb(g2, x, y, r, orb.seconds());
        }
    }

    private static void ballLightning(Graphics2D g2, double x, double y, double r, double seconds) {
        TowerLifeArt.glow(g2, x, y, r * 3, SpellArt.STORM_GLOW, 0.5);
        g2.setColor(TowerLifeArt.faded(SpellArt.STORM_BODY, 0.9));
        g2.fill(ParticleArt.disc(x, y, r));
        TowerLifeArt.glow(g2, x, y, r * 1.1, Color.WHITE, 0.9);
        int frame = (int) Math.floor(seconds * CRACKLE_HZ);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.18), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int k = 0; k < 2; k++) {
            double a = ParticleArt.hash(frame, k) * Math.PI * 2;
            g2.setColor(TowerLifeArt.faded(k % 2 == 0 ? Color.WHITE : SpellArt.STORM_BODY, 0.55));
            g2.draw(SpellArt.zigzag(x + Math.cos(a) * r * 0.4, y + Math.sin(a) * r * 0.4, x + Math.cos(a) * r * 1.6,
                    y + Math.sin(a) * r * 1.6, 2, r * 0.3, frame * 31 + k));
        }
        g2.setStroke(stroke);
    }

    private static void arcaneOrb(Graphics2D g2, double x, double y, double r, double seconds) {
        TowerLifeArt.glow(g2, x, y, r * 2.8, SpellArt.ARCANE_GLOW, 0.5);
        g2.setColor(TowerLifeArt.faded(ParticleArt.mix(SpellArt.ARCANE_GLOW, RUNE_BACK, 0.35), 0.95));
        g2.fill(ParticleArt.disc(x, y, r));
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double turn = Math.toDegrees(seconds * 2.5);
        g2.setColor(SpellArt.ARCANE_BODY);
        g2.draw(new Arc2D.Double(x - r * 0.62, y - r * 0.62, r * 1.24, r * 1.24, turn, 130, Arc2D.OPEN));
        g2.setColor(SpellArt.ARCANE_HOT);
        g2.draw(new Arc2D.Double(x - r * 0.62, y - r * 0.62, r * 1.24, r * 1.24, turn + 180, 130, Arc2D.OPEN));
        g2.setStroke(stroke);
        TowerLifeArt.glow(g2, x, y, r * 0.7, SpellArt.ARCANE_HOT, 0.9);
        for (int k = 0; k < 3; k++) {
            double a = seconds * 1.6 + k * Math.PI * 2 / 3;
            ParticleArt.glint(g2, x + Math.cos(a) * r * 1.5, y + Math.sin(a) * r * 0.85, r * 0.35, SpellArt.ARCANE_HOT, 0.5);
        }
    }

    // ---- the Thunderstrike -----------------------------------------------------------------------------------------

    /**
     * A Thunderstrike: a great bolt standing from the board's top edge onto its enemy, a glow round a lit core with its
     * shaded side down the screen and forks off it, striking twice as it fades, over a flash and a ring on the ground.
     */
    static void thunderbolt(Graphics2D g2, ThunderboltDraw bolt) {
        double p = bolt.progress();
        double cell = bolt.scale();
        double restrike = p > 0.32 && p < 0.42 ? 1 : 0;
        double strength = Math.max(restrike, p < SpellArt.FLASH_SHARE ? 1 : 1 - (p - SpellArt.FLASH_SHARE) / (1 - SpellArt.FLASH_SHARE));
        double x = bolt.x();
        double y = bolt.y();
        double ground = 1 - p;
        TowerLifeArt.glow(g2, x, y, cell * (1.4 + p * 1.6), SpellArt.STORM_GLOW, 0.8 * ground);
        ParticleArt.flat(g2, x, y, cell * 0.55, Color.WHITE, 0.6 * strength * ground);
        Stroke stroke = g2.getStroke();
        double ring = cell * (0.4 + 1.8 * Easing.out(p));
        g2.setStroke(new BasicStroke((float) Math.max(1, cell * 0.08)));
        g2.setColor(TowerLifeArt.faded(SpellArt.STORM_BODY, 0.8 * ground));
        g2.draw(new Ellipse2D.Double(x - ring, y - ring * 0.5, ring * 2, ring));
        if (strength > 0.02) {
            Path2D.Double main = boltPath(x, y, cell, bolt.seed() + (p > 0.32 ? 1 : 0));
            SpellArt.stroke(g2, main, cell * 1.1, SpellArt.STORM_GLOW, 0.22 * strength);
            SpellArt.stroke(g2, main, cell * 0.5, SpellArt.STORM_GLOW, 0.4 * strength);
            AffineTransform shade = AffineTransform.getTranslateInstance(cell * 0.06, cell * 0.05);
            SpellArt.stroke(g2, shade.createTransformedShape(main), cell * 0.2, STORM_DEEP, 0.85 * strength);
            SpellArt.stroke(g2, main, cell * 0.2, SpellArt.STORM_BODY, strength);
            SpellArt.stroke(g2, main, cell * 0.08, Color.WHITE, strength);
            for (int k = 0; k < 3; k++) {
                double from = y * (0.3 + 0.18 * k + 0.1 * ParticleArt.hash(bolt.seed(), 40 + k));
                double side = ParticleArt.hash(bolt.seed(), 50 + k) < 0.5 ? -1 : 1;
                Shape fork = SpellArt.zigzag(x + side * cell * 0.2, from, x + side * cell * (1 + k * 0.3),
                        from + cell * (1.2 + k * 0.4), 4, cell * 0.25, bolt.seed() * 3 + k);
                SpellArt.stroke(g2, fork, cell * 0.25, SpellArt.STORM_GLOW, 0.35 * strength);
                SpellArt.stroke(g2, fork, cell * 0.06, SpellArt.STORM_BODY, strength);
            }
            TowerLifeArt.glow(g2, x, y - cell * 0.3, cell * 1.6, Color.WHITE, 0.85 * strength);
        }
        g2.setStroke(stroke);
    }

    /** The bolt from the top edge above {@code x} down to {@code y}, its joints swinging less as it nears the ground. */
    private static Path2D.Double boltPath(double x, double y, double cell, int seed) {
        int joints = Math.max(6, (int) Math.ceil(y / (cell * 0.6)));
        Path2D.Double path = new Path2D.Double();
        double startX = x + (ParticleArt.hash(seed, 99) - 0.5) * cell * 1.5;
        path.moveTo(startX, 0);
        for (int i = 1; i < joints; i++) {
            double t = (double) i / joints;
            double swing = cell * 0.45 * (1 - t * 0.7);
            path.lineTo(startX + (x - startX) * t + (ParticleArt.hash(seed, i) - 0.5) * 2 * swing, y * t);
        }
        path.lineTo(x, y);
        return path;
    }
}
