package td.ui.tower;

import td.ui.paint.BoltShapes;
import td.ui.paint.Stamps;
import td.ui.render.ArcJumpDraw;
import td.ui.render.CurseDraw;
import td.ui.render.EffectLook;
import td.ui.render.FlightTrail;
import td.ui.render.HexGlyph;
import td.ui.render.SpellOrbDraw;
import td.ui.render.SpellOrbLook;
import td.ui.render.StormCloudDraw;
import td.ui.render.ThunderboltDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * What the spellcasting Bursts send flying and strike with: the Stormcaller's ball lightning, its Arc and its
 * Thunderstrike, the Hexer's orb and its curses, and the sparks and souls flying home.
 */
final class SpellShotArt {

    /** The storm a Thunderstrike falls from: how high over its enemy, how far it may drift aside, how large, in cells. */
    private static final double STORM_HEIGHT = 3;
    private static final double STORM_DRIFT = 0.6;
    /** How far a homecoming's tail swings to its sides at most, in its head's radii, and how often a soul's curls. */
    private static final double WISP_SWING = 1.1;
    private static final double WISP_CURLS = 3;

    private static final double STORM_SIZE = 1.45;
    /** A Storm Cloud's size, in cells. */
    private static final double CLOUD_SIZE = StormCloudDraw.SIZE_CELLS;
    /** How opaque a Storm Cloud hangs between strikes, so the enemies it hangs over are seen through it. */
    private static final double CLOUD_RESTS = 0.8;
    /** A Storm Cloud builds up from this share of its size; a storm keeps whole until its last share as it breaks up. */
    private static final double CLOUD_FORMS_FROM = 0.45;
    private static final double STORM_KEEPS = 1.6;
    /** The share of a Thunderstrike's moment its storm grows in, from when it thins. */
    private static final double STORM_GROWS = 0.08;
    private static final double STORM_THINS = 0.45;
    /** Its bolt: how broad and how far each joint swings, in cells, when it strikes again, holds, and is gone. */
    private static final int BOLT_JOINTS = 9;
    private static final double BOLT_HALF = 0.11;
    private static final double BOLT_SWING = 0.3;
    private static final double BOLT_RESTRIKE = 0.22;
    private static final double BOLT_HOLDS = 0.4;
    private static final double BOLT_GONE = 0.75;
    private static final double BOLT_NARROWS = 0.4;
    /** Its branch: how broad and how far it runs, in cells. */
    private static final int BRANCH_JOINTS = 4;
    private static final double BRANCH_HALF = 0.05;
    private static final double BRANCH_REACH = 0.75;
    /** Where it lands: the flash's radius, the ring's way out and its share of the moment, in cells. */
    private static final double LANDING_FLASH = 0.3;
    private static final double LANDING_FLAT = 0.4;
    private static final double LANDING_HOLDS = 0.1;
    private static final double LANDING_RING_FROM = 0.25;
    private static final double LANDING_RING_TO = 0.85;
    private static final double LANDING_RING_FOR = 0.4;
    private static final Color KERNEL = new Color(0x140a1e);
    private static final Color DEMON = new Color(0x1a0d29);

    /** An orb's light in its radius, and how fast a ball of lightning bristles, a tail's length. */
    private static final double ORB_HALO = 2.6;
    private static final double ORB_HALO_ALPHA = 0.5;
    private static final double CRACKLE = 9;
    /** How broad the smoke leaves an orb, in its radius: narrower than the orb, so the orb reads round and none rings it. */
    private static final double ORB_SMOKE = 0.55;
    /** How strongly the light lies on the Hexer orb's lit side. */
    private static final double ORB_LIT = 0.55;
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

    /**
     * The fork in an Arc's tail: at which of the tail's points it branches, how far it turns off, in radians, how long it
     * runs, in the ball's radius, and at how many joints.
     */
    private static final int FORK_FROM = 1;
    private static final double FORK_TURN = 0.5;
    private static final double FORK_REACH = 4.2;
    private static final int FORK_JOINTS = 3;
    /**
     * An Arc's jump: a jag every this many cells, between these many; how far its whole wanders aside and how far each jag
     * swings, in cells and at most a share of its length.
     */
    private static final double JUMP_JAG_CELLS = 0.1;
    private static final int JUMP_FEWEST_JOINTS = 5;
    private static final int JUMP_MOST_JOINTS = 18;
    private static final double JUMP_WANDER_CELLS = 0.22;
    private static final double JUMP_WANDER_SHARE = 0.2;
    private static final double JUMP_JAG_SWING_CELLS = 0.06;
    private static final double JUMP_JAG_SHARE = 0.06;
    /** How broad the band is, in cells, until which share of its moment it holds that, and how much it narrows after. */
    private static final double JUMP_HALF_CELLS = 0.065;
    private static final double JUMP_HOLDS = 0.55;
    private static final double JUMP_NARROWS = 0.5;
    /** The white heart's share of the band. */
    private static final double JUMP_HEART = 0.45;
    /** When in its moment a jump strikes onto new jags. */
    private static final double JUMP_RESTRIKE = 0.35;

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

    /**
     * A spell in flight: its shadow, the light it gives off, its tail, then its head. A spark or soul flying home is too
     * small to throw a shadow.
     */
    static void orb(Graphics2D g2, SpellOrbDraw orb, int scale) {
        boolean thrown = orb.look() != SpellOrbLook.SPARK && orb.look() != SpellOrbLook.SOUL;
        if (thrown) {
            LobShadow.paint(g2, orb.x(), orb.y(), orb.radius() * ORB_SHADOW, 1);
        }
        BlastPen.round(g2, orb.x(), orb.y() - orb.lift(), scale, pen -> {
            double r = orb.radius() / scale;
            switch (orb.look()) {
                case BALL_LIGHTNING -> ballLightning(pen, orb.trail(), scale, r);
                case ARCING_BALL_LIGHTNING -> {
                    fork(pen, orb, scale, r);
                    ballLightning(pen, orb.trail(), scale, r);
                }
                case ARCANE_ORB -> arcaneOrb(pen, orb.trail(), scale, r);
                case SPARK -> wisp(pen, orb, scale, r, EffectLook.STORM_BLAST, true);
                case SOUL -> wisp(pen, orb, scale, r, EffectLook.HEX_LIT, false);
            }
        });
    }

    /**
     * The Arc a ball of lightning carries: its tail forks right behind the ball, a thinner bolt branching off to one
     * side, so the ball keeps its own outline and loudness and its wake tells, where the eye follows it, that lightning
     * will leap on. Arcs round the ball made a ring, a badge; arcs off it, or a fork to each side, legs.
     */
    private static void fork(BlastPen pen, SpellOrbDraw orb, double unit, double r) {
        List<FlightTrail.Point> points = orb.trail().points();
        if (points.size() < FORK_FROM + 2 || orb.trail().reach() <= 0) {
            return;
        }
        double headY = orb.y() - orb.lift();
        FlightTrail.Point from = points.get(FORK_FROM);
        FlightTrail.Point back = points.get(points.size() - 1);
        double fx = (from.x() - orb.x()) / unit;
        double fy = (from.y() - headY) / unit;
        double bx = (back.x() - from.x()) / unit;
        double by = (back.y() - from.y()) / unit;
        double length = Math.hypot(bx, by);
        if (length <= 0) {
            return;
        }
        double reach = Math.min(length, r * FORK_REACH);
        double side = ParticleArt.hash(orb.trail().seed(), 3) < 0.5 ? 1 : -1;
        double turn = side * FORK_TURN;
        double ux = (bx * Math.cos(turn) - by * Math.sin(turn)) / length;
        double uy = (bx * Math.sin(turn) + by * Math.cos(turn)) / length;
        double[][] joints = new double[FORK_JOINTS + 1][];
        for (int i = 0; i <= FORK_JOINTS; i++) {
            double t = (double) i / FORK_JOINTS;
            double aside = i == 0 || i == FORK_JOINTS ? 0 : (i % 2 == 0 ? side : -side) * r * 0.45;
            joints[FORK_JOINTS - i] = new double[] {fx + ux * reach * t - uy * aside, fy + uy * reach * t + ux * aside};
        }
        pen.fill(BoltShapes.band(joints, t -> r * 0.45 * t), EffectLook.STORM_BLAST, 1);
    }

    /**
     * A spark or soul flying home: a small head in its fork's own mid tone and a tail in that tone, zigzag for a spark
     * and curling for a soul, the forks' languages. It comes on every kill, so it is the calmest thing the tower sends:
     * no bead brighter than its orb, and no straight tail, which made it a pin thrown at the tower. Many fly at once, so
     * the tail is laid on the trail's own points in one fill and the head is one more.
     */
    private static void wisp(BlastPen pen, SpellOrbDraw orb, double unit, double r, EffectLook tone, boolean jagged) {
        List<FlightTrail.Point> points = orb.trail().points();
        if (points.size() > 2 && orb.trail().reach() > 0) {
            int n = points.size();
            double[][] joints = new double[n][];
            double headY = orb.y() - orb.lift();
            for (int i = 0; i < n; i++) {
                FlightTrail.Point point = points.get(n - 1 - i);
                joints[i] = new double[] {(point.x() - orb.x()) / unit, (point.y() - headY) / unit};
            }
            double[][] laid = new double[n][];
            for (int i = 0; i < n; i++) {
                double[] before = joints[Math.max(0, i - 1)];
                double[] after = joints[Math.min(n - 1, i + 1)];
                double dx = after[0] - before[0];
                double dy = after[1] - before[1];
                double length = Math.max(1e-6, Math.hypot(dx, dy));
                double t = (double) i / (n - 1);
                double wave = jagged ? (i % 2 == 0 ? 1 : -1) : Math.sin(t * Math.PI * WISP_CURLS);
                double aside = i == n - 1 ? 0 : wave * r * WISP_SWING * t * (1 - t) * 4;
                laid[i] = new double[] {joints[i][0] - dy / length * aside, joints[i][1] + dx / length * aside};
            }
            pen.fill(BoltShapes.band(laid, t -> r * 0.5 * t), tone, 1);
        }
        pen.disc(r, tone, 1);
    }

    /** A white ball bristling with short points that grow and sink as it flies. */
    private static void ballLightning(BlastPen pen, FlightTrail trail, double unit, double r) {
        pen.glow(0, 0, r * ORB_HALO, EffectLook.STORM_BLAST, ORB_HALO_ALPHA);
        SpellTails.bolt(pen, trail, unit, r);
        pen.fill(StormBlastArt.spiked(r * 1.2, trail.laid() * CRACKLE, trail.seed()), EffectLook.STORM_BLAST, 1);
        pen.disc(r * 0.74, EffectLook.STORM_LIT, 1);
    }

    /**
     * A ball of the Hexer's violet lit from the upper left, in three tones: its shaded side a crescent down the screen,
     * its lit side broad. A ring or a pupil made it an eye, a glint a bead, a curl inside it a smile or a sweet, two
     * tones a tube's mouth, as did a tail as broad as the ball. The souls it holds wind out behind it.
     */
    private static void arcaneOrb(BlastPen pen, FlightTrail trail, double unit, double r) {
        pen.glow(0, 0, r * ORB_HALO, EffectLook.HEX_SMOKE, ORB_HALO_ALPHA);
        SpellTails.smoke(pen, trail, unit, r, ORB_SMOKE, BlastPen.color(EffectLook.HEX_SMOKE), BlastPen.color(EffectLook.HEX_LIT));
        // Discs laid over one another, each inside the ball: an Area cut costs the orb twice over.
        pen.disc(r, EffectLook.HEX_SHADE, 1);
        pen.fill(BlastPen.circle(-r * 0.15, -r * 0.15, r * 0.8), EffectLook.HEX_SMOKE, 1);
        // A broad lit side, not a point: a ball's light falls off across it, where a point made it a bead.
        pen.fill(BlastPen.circle(-r * 0.3, -r * 0.3, r * 0.42), EffectLook.HEX_LIT, ORB_LIT);
    }

    // ---- the Arc ---------------------------------------------------------------------------------------------------

    /**
     * Lightning jumping from enemy to enemy, cut as the ball's own tail: a flat jagged band as broad as that tail, with a
     * white heart, its jags uneven as a strike's. It strikes whole and bright, flickers onto new jags once, and narrows
     * away. It never fades through: a see-through band costs twice an opaque one, and many strike at once.
     */
    static void arcJump(Graphics2D g2, ArcJumpDraw jump) {
        double cell = jump.scale();
        double dx = (jump.toX() - jump.fromX()) / cell;
        double dy = (jump.toY() - jump.fromY()) / cell;
        double length = Math.hypot(dx, dy);
        double p = jump.progress();
        if (length <= 0 || p >= 1) {
            return;
        }
        int joints = (int) Math.clamp(Math.round(length / JUMP_JAG_CELLS), JUMP_FEWEST_JOINTS, JUMP_MOST_JOINTS);
        int seed = jump.seed() + (p > JUMP_RESTRIKE ? 1 : 0);
        double[][] laid = new double[joints + 1][];
        double nx = -dy / length;
        double ny = dx / length;
        // Two sizes, as a strike has: a wide wander of the whole and fine uneven jags along it. Jags alone read as a
        // spring, a few bends alone as bent wire.
        double wander = Math.min(JUMP_WANDER_CELLS, length * JUMP_WANDER_SHARE);
        double once = (ParticleArt.hash(seed, 1) - 0.5) * 2;
        double twice = (ParticleArt.hash(seed, 2) - 0.5);
        double jag = Math.min(JUMP_JAG_SWING_CELLS, length * JUMP_JAG_SHARE);
        for (int i = 0; i <= joints; i++) {
            double t = i == 0 || i == joints ? (double) i / joints
                    : (i + (ParticleArt.hash(seed, i + 40) - 0.5) * 0.6) / joints;
            double side = ParticleArt.hash(seed, i + 80) < 0.25 ? 1 : (i % 2 == 0 ? 1 : -1);
            double aside = i == 0 || i == joints ? 0
                    : wander * (once * Math.sin(Math.PI * t) + twice * Math.sin(2 * Math.PI * t))
                            + side * jag * (0.3 + 0.7 * ParticleArt.hash(seed, i));
            laid[i] = new double[] {dx * t + nx * aside, dy * t + ny * aside};
        }
        // It holds its breadth and goes while still broad: a band that thins away lingers as a thread.
        double breadth = p < JUMP_HOLDS ? 1 : 1 - (p - JUMP_HOLDS) / (1 - JUMP_HOLDS) * JUMP_NARROWS;
        BlastPen.round(g2, jump.fromX(), jump.fromY(), cell, pen -> {
            pen.fill(BoltShapes.band(laid, t -> JUMP_HALF_CELLS * breadth * (1 - 0.4 * t)), EffectLook.STORM_BLAST, 1);
            pen.fill(BoltShapes.band(laid, t -> JUMP_HALF_CELLS * JUMP_HEART * breadth * (1 - 0.4 * t)),
                    EffectLook.STORM_LIT, 1);
        });
    }

    // ---- the Thunderstrike and the Storm Cloud ----------------------------------------------------------------------

    /**
     * A Thunderstrike: a storm high over its enemy and one bolt from it onto the ground there, cut as the Arc's jump but
     * heavier, with a branch: it strikes whole, strikes again on new jags, narrows and is gone, and the storm, lit
     * beneath while it strikes, thins after. Where it lands, a white flash shrinks away and a ring of its light runs out.
     */
    static void thunderbolt(Graphics2D g2, ThunderboltDraw bolt) {
        double p = bolt.progress();
        double cell = bolt.scale();
        double x = bolt.x();
        double y = bolt.y();
        double stormX = x + (ParticleArt.hash(bolt.seed(), 99) - 0.5) * cell * STORM_DRIFT;
        double stormY = y - cell * STORM_HEIGHT;
        double size = cell * STORM_SIZE * (p < STORM_GROWS ? 0.85 + 0.15 * p / STORM_GROWS : 1);
        double struck = p < BOLT_HOLDS ? 1 : Math.max(0, 1 - (p - BOLT_HOLDS) / (BOLT_GONE - BOLT_HOLDS));
        BlastPen.round(g2, x, y, cell, pen -> {
            double ring = Math.min(1, p / LANDING_RING_FOR);
            if (ring < 1) {
                pen.ring(LANDING_RING_FROM + (LANDING_RING_TO - LANDING_RING_FROM) * ring, 0.05 * (1 - ring),
                        BlastPen.color(EffectLook.STORM_BLAST), 1 - ring);
            }
            double flash = p < LANDING_HOLDS ? 1 : Math.max(0, 1 - (p - LANDING_HOLDS) / (BOLT_GONE - LANDING_HOLDS));
            double across = LANDING_FLASH * flash;
            pen.fill(new Ellipse2D.Double(-across, -across * LANDING_FLAT, across * 2, across * 2 * LANDING_FLAT),
                    EffectLook.STORM_LIT, 1);
            if (struck > 0) {
                // It narrows a little and goes as one picture: the heart half gone would show the band through it.
                double breadth = 1 - (1 - struck) * BOLT_NARROWS;
                int seed = bolt.seed() + (p > BOLT_RESTRIKE ? 1 : 0);
                double fromX = (stormX - x) / cell;
                double fromY = (stormY - y) / cell + StormCloudArt.BASE * STORM_SIZE;
                double[][] laid = boltJoints(fromX, fromY, seed);
                double[][] branch = branchJoints(laid, seed);
                Rectangle2D reach = new Rectangle2D.Double(Math.min(fromX, 0) - 1, fromY - 0.2, Math.abs(fromX) + 2,
                        -fromY + 0.4);
                ThinningLayer.fade(pen.g(), reach, struck, g -> {
                    BlastPen bolted = new BlastPen(g);
                    bolted.fill(BoltShapes.band(branch, t -> BRANCH_HALF * breadth * (1 - 0.6 * t)),
                            EffectLook.STORM_BLAST, 1);
                    bolted.fill(BoltShapes.band(laid, t -> BOLT_HALF * breadth * (0.7 + 0.3 * t)), EffectLook.STORM_BLAST, 1);
                    bolted.fill(BoltShapes.band(laid, t -> BOLT_HALF * JUMP_HEART * breadth * (0.7 + 0.3 * t)),
                            EffectLook.STORM_LIT, 1);
                });
            }
        });
        double fades = p < STORM_THINS ? 1 : 1 - (p - STORM_THINS) / (1 - STORM_THINS);
        StormCloudArt.paint(g2, stormX, stormY, size, struck, Math.min(1, fades * STORM_KEEPS), 1 - fades, bolt.seed());
    }

    /** The bolt's joints from {@code fromX, fromY} to the ground point, in cells round it: swinging less near the ground. */
    private static double[][] boltJoints(double fromX, double fromY, int seed) {
        double[][] laid = new double[BOLT_JOINTS + 1][];
        for (int i = 0; i <= BOLT_JOINTS; i++) {
            double t = (double) i / BOLT_JOINTS;
            double swing = i == 0 || i == BOLT_JOINTS ? 0 : BOLT_SWING * (1 - t * 0.6) * (ParticleArt.hash(seed, i) - 0.5) * 2;
            laid[i] = new double[] {fromX * (1 - t) + swing, fromY * (1 - t)};
        }
        return laid;
    }

    /** A short branch off the bolt's upper half, down to one side. */
    private static double[][] branchJoints(double[][] laid, int seed) {
        int from = 1 + (int) (ParticleArt.hash(seed, 50) * 2);
        double side = ParticleArt.hash(seed, 51) < 0.5 ? 1 : -1;
        double[][] branch = new double[BRANCH_JOINTS + 1][];
        for (int i = 0; i <= BRANCH_JOINTS; i++) {
            double t = (double) i / BRANCH_JOINTS;
            double jag = i == 0 ? 0 : (ParticleArt.hash(seed, 60 + i) - 0.5) * 0.12;
            branch[BRANCH_JOINTS - i] = new double[] {laid[from][0] + side * BRANCH_REACH * t * 0.7 + jag,
                    laid[from][1] + BRANCH_REACH * t};
        }
        return branch;
    }

    /**
     * A Storm Cloud hanging over its ground point: it builds up as it comes and breaks up as it goes, lit beneath as it
     * strikes and a little see-through between strikes; it is still, since it lasts.
     */
    static void stormCloud(Graphics2D g2, StormCloudDraw cloud) {
        double cell = cloud.scale();
        double grown = 1 - (1 - cloud.formed()) * (1 - cloud.formed());
        double alpha = Math.min(1, cloud.formed() * 2) * Math.min(1, cloud.left() * STORM_KEEPS);
        StormCloudArt.paint(g2, cloud.x(), cloud.y() - cell * StormCloudDraw.HEIGHT_CELLS,
                cell * CLOUD_SIZE * (CLOUD_FORMS_FROM + (1 - CLOUD_FORMS_FROM) * grown), cloud.lit(),
                alpha * (CLOUD_RESTS + (1 - CLOUD_RESTS) * cloud.lit()), 1 - cloud.left(), cloud.seed());
    }
}
