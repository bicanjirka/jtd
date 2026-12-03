package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.BoardProjection;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.FlameDraw;
import td.ui.render.StandingMotif;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Scorchers' flame. Every stream of the frame is painted in one pass, layer by layer, so where two streams of one
 * fire cross they merge into one flame instead of stacking their alpha twice: a few long tongues fanned across its
 * cone, round a middle tongue and a core tongue, small on a bare tower and grown to the bands its nodes give it. Blue
 * Flame turns the middle white and the core blue. Each stream glows on the ground under it and at its nozzle, throws
 * embers along it and smoke off its front. Nothing is stored between frames; the enemies burning in it are enemies'
 * draws of their own.
 */
final class FlameArt {

    /** Fuel a second at which a stream is as hot as it is drawn: every damage node it can take. */
    static final double FULL_FUEL = 105;
    /** Heat added inside the Core, on top of the fuel the Core already adds. */
    static final double CORE_HEAT = 0.25;
    /** Heat each cone past the hottest adds to an enemy caught in several. */
    static final double CROSSFIRE_HEAT = 0.1;

    /** The outer tongues: each one's side of the cone, how far along the stream its tip lies, and its own wave. */
    private static final double[][] OUTER_TONGUES = {{-1, 0.85, 0.9}, {1, 0.9, 1.15}, {0, 1, 0}};
    /** How far toward the cone's edge the side tongues reach, as a share of its half-width at the reach. */
    private static final double FAN = 0.6;
    /** A tongue's width: a narrow stream's in cells, and how much of the cone's half-width it adds. */
    private static final double TONGUE_CELLS = 0.42;
    private static final double TONGUE_FAN = 0.5;
    /** How much wider than its band each inner tongue is drawn, which tapers it to the band at its widest. */
    private static final double MIDDLE_WIDTH = 1.6;
    private static final double CORE_WIDTH = 1.8;
    /** The bands of a bare tower, as shares of the cone's half-width, and how far each band's tongue reaches. */
    private static final double BARE_MIDDLE_WIDTH = 0.42;
    private static final double BARE_MIDDLE_REACH = 0.55;
    private static final double BARE_CORE_WIDTH = 0.13;
    private static final double BARE_CORE_REACH = 0.32;
    /** With the Core the middle tongue grows too, so it still holds the core's. */
    private static final double CORED_MIDDLE_WIDTH = 0.5;
    private static final double CORED_MIDDLE_REACH = 0.78;
    private static final double MIDDLE_REACH = 0.82;
    private static final double CORE_REACH = 0.7;
    private static final int TONGUE_POINTS = 14;
    /** How fast the tongues wave, in radians a second. */
    private static final double WAVE_SPEED = 7;
    private static final float OUTER_ALPHA = 0.7f;
    private static final float MIDDLE_ALPHA = 0.82f;
    private static final float WHITE_ALPHA = 0.88f;
    private static final float CORE_ALPHA = 0.95f;
    /** The glow a stream casts on the ground, round a point along it, and the one at its nozzle. */
    private static final double GROUND_GLOW_AT = 0.7;
    private static final double GROUND_GLOW_REACH = 0.55;
    private static final double GROUND_GLOW_ALPHA = 0.22;
    private static final double NOZZLE_GLOW_CELLS = 0.22;
    private static final double NOZZLE_GLOW_ALPHA = 0.8;
    /** Embers flying along a stream: how many, how fast, their size and how high they rise, in cells. */
    private static final int EMBERS = 4;
    private static final double EMBER_FLIGHTS_PER_SECOND = 0.9;
    private static final float EMBER_CELLS = 0.012f;
    private static final double EMBER_RISE = 0.3;
    /** Smoke off a stream's front: each puff's place past it and height, in cells, and its size. */
    private static final double[][] SMOKE = {{0.15, -0.1, 0.35, 0.14}, {0.35, -0.15, 0.6, 0.1}};
    private static final float SMOKE_ALPHA = 0.55f;

    private FlameArt() {
    }

    /** The three fires a stream can be: its own, Dragon's Breath and Soulfire. */
    private enum Fire {
        FLAME(EffectLook.FIRE, EffectLook.FIRE_CORE, EffectLook.FIRE_WHITE, EffectLook.EMBER, EffectLook.FIRE_SMOKE),
        DRAGON(EffectLook.DRAGON_FIRE, EffectLook.FIRE_CORE, EffectLook.FIRE_WHITE, EffectLook.EMBER, EffectLook.FIRE_SMOKE),
        SOUL(EffectLook.SOUL_FIRE, EffectLook.SOUL_FIRE_CORE, EffectLook.SOUL_FIRE_WHITE, EffectLook.SOUL_EMBER,
                EffectLook.SOUL_SMOKE);

        private final EffectLook flame;
        private final EffectLook core;
        private final EffectLook white;
        private final EffectLook ember;
        private final EffectLook smoke;

        Fire(EffectLook flame, EffectLook core, EffectLook white, EffectLook ember, EffectLook smoke) {
            this.flame = flame;
            this.core = core;
            this.white = white;
            this.ember = ember;
            this.smoke = smoke;
        }
    }

    private static Fire fireOf(FlameDraw.Stream s) {
        return s.soulfire() ? Fire.SOUL : s.dragon() ? Fire.DRAGON : Fire.FLAME;
    }

    /** The core's tone: warm to white as it heats, light blue once strong, wholly blue under a white middle. */
    private static Color core(Fire fire, double heat, boolean whiteMiddle) {
        return EffectLooks.tone(fire.core,
                (int) Math.round((whiteMiddle ? 1 : Math.clamp(heat, 0, 1)) * (EffectLooks.TONE_STEPS - 1)));
    }

    /** Every stream, each fire's layers merged across its streams, then what each stream casts and throws off. */
    static void paint(Graphics2D g2, FlameDraw flame, SceneLight light) {
        double cell = flame.cellPixels();
        double t = flame.seconds();
        for (FlameDraw.Stream s : flame.streams()) {
            Fire fire = fireOf(s);
            double heading = s.headingRadians();
            double along = s.inner() + (s.reach() - s.inner()) * GROUND_GLOW_AT;
            TowerLifeArt.glow(g2, s.x() + Math.cos(heading) * along, s.y() + Math.sin(heading) * along,
                    (s.reach() - s.inner()) * GROUND_GLOW_REACH, EffectLooks.tone(fire.flame, 0), GROUND_GLOW_ALPHA);
        }
        for (Fire fire : Fire.values()) {
            // Every shape winds the same way, so a non-zero fill of a layer is the union of every stream's, filled once.
            Path2D.Double outer = new Path2D.Double(Path2D.WIND_NON_ZERO);
            Path2D.Double middle = new Path2D.Double(Path2D.WIND_NON_ZERO);
            Path2D.Double core = new Path2D.Double(Path2D.WIND_NON_ZERO);
            double coreHeat = 0;
            int count = 0;
            boolean whiteMiddle = false;
            for (FlameDraw.Stream s : flame.streams()) {
                if (fireOf(s) != fire) {
                    continue;
                }
                whiteMiddle |= tongues(s, cell, t, outer, middle, core);
                coreHeat += s.coreHeat() + (s.coreHalfWidthRadians() > 0 ? CORE_HEAT : 0);
                count++;
            }
            if (count == 0) {
                continue;
            }
            g2.setColor(TowerLifeArt.faded(EffectLooks.tone(fire.flame, 0), OUTER_ALPHA));
            g2.fill(outer);
            g2.setColor(whiteMiddle ? TowerLifeArt.faded(EffectLooks.color(fire.white), WHITE_ALPHA)
                    : TowerLifeArt.faded(EffectLooks.tone(fire.flame, EffectLooks.TONE_STEPS - 1), MIDDLE_ALPHA));
            g2.fill(middle);
            g2.setColor(TowerLifeArt.faded(core(fire, coreHeat / count, whiteMiddle), CORE_ALPHA));
            g2.fill(core);
        }
        for (FlameDraw.Stream s : flame.streams()) {
            thrownOff(g2, s, fireOf(s), (int) Math.round(cell), t, light);
        }
    }

    /**
     * Appends {@code s}'s tongues to each layer: three outer ones fanned across its cone, a middle and a core as wide
     * and long as its bands. Whether its middle is white.
     */
    private static boolean tongues(FlameDraw.Stream s, double cell, double t, Path2D.Double outer, Path2D.Double middle,
            Path2D.Double core) {
        double cos = Math.cos(s.headingRadians());
        double sin = Math.sin(s.headingRadians());
        double length = s.reach() - s.inner();
        double fromX = s.x() + cos * s.inner();
        double fromY = s.y() + sin * s.inner();
        double half = s.halfWidthRadians();
        double spread = s.reach() * Math.tan(half);
        double width = cell * TONGUE_CELLS + spread * TONGUE_FAN;
        double phase = t * WAVE_SPEED + seedOf(s);
        for (int i = 0; i < OUTER_TONGUES.length; i++) {
            double[] fan = OUTER_TONGUES[i];
            double tip = length * fan[1] * (1 + 0.04 * TowerLifeArt.hash(seedOf(s) + s.flicker(), i));
            double side = fan[0] * spread * FAN;
            outer.append(tongue(fromX, fromY, fromX + cos * tip - sin * side, fromY + sin * tip + cos * side, width,
                    phase + fan[2] * 2, 1), false);
        }
        boolean white = s.middleHalfWidthRadians() > 0;
        boolean cored = s.coreHalfWidthRadians() > 0;
        double middleShare = white ? s.middleHalfWidthRadians() / half : cored ? CORED_MIDDLE_WIDTH : BARE_MIDDLE_WIDTH;
        double middleReach = length * (white ? MIDDLE_REACH : cored ? CORED_MIDDLE_REACH : BARE_MIDDLE_REACH);
        double coreShare = cored ? s.coreHalfWidthRadians() / half : BARE_CORE_WIDTH;
        double coreReach = length * (cored ? CORE_REACH : BARE_CORE_REACH);
        middle.append(tongue(fromX, fromY, fromX + cos * middleReach, fromY + sin * middleReach,
                width * middleShare * MIDDLE_WIDTH, phase + 0.5, 0.8), false);
        core.append(tongue(fromX, fromY, fromX + cos * coreReach, fromY + sin * coreReach, width * coreShare * CORE_WIDTH,
                phase, 0.5), false);
        return white;
    }

    private static int seedOf(FlameDraw.Stream s) {
        return (int) Math.round(s.x() * 7 + s.y() * 13);
    }

    /**
     * One tongue from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}), {@code width} at its widest, waving by
     * {@code phase} as far as {@code wave} lets it: a flat shape, pointed at both ends.
     */
    private static Path2D.Double tongue(double x0, double y0, double x1, double y1, double width, double phase,
            double wave) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double nx = -dy / length;
        double ny = dx / length;
        double[] left = new double[(TONGUE_POINTS + 1) * 2];
        double[] right = new double[(TONGUE_POINTS + 1) * 2];
        for (int i = 0; i <= TONGUE_POINTS; i++) {
            double s = i / (double) TONGUE_POINTS;
            double half = width * Math.sin(Math.PI * Math.pow(s, 0.65)) * (0.25 + 0.75 * s) * 0.5;
            double off = wave * length * 0.06 * Math.sin(phase + s * 5.5) * s;
            double cx = x0 + dx * s + nx * off;
            double cy = y0 + dy * s + ny * off;
            left[i * 2] = cx + nx * half;
            left[i * 2 + 1] = cy + ny * half;
            right[i * 2] = cx - nx * half;
            right[i * 2 + 1] = cy - ny * half;
        }
        Path2D.Double path = new Path2D.Double();
        path.moveTo(left[0], left[1]);
        for (int i = 1; i <= TONGUE_POINTS; i++) {
            path.lineTo(left[i * 2], left[i * 2 + 1]);
        }
        for (int i = TONGUE_POINTS; i >= 0; i--) {
            path.lineTo(right[i * 2], right[i * 2 + 1]);
        }
        path.closePath();
        return path;
    }

    /** A glow on its nozzle, embers flying along it and cooling, and smoke off its front. */
    private static void thrownOff(Graphics2D g2, FlameDraw.Stream s, Fire fire, int cell, double t, SceneLight light) {
        double cos = Math.cos(s.headingRadians());
        double sin = Math.sin(s.headingRadians());
        double fromX = s.x() + cos * s.inner();
        double fromY = s.y() + sin * s.inner();
        double length = s.reach() - s.inner();
        TowerLifeArt.glow(g2, fromX, fromY, cell * NOZZLE_GLOW_CELLS, core(fire, s.coreHeat(), false), NOZZLE_GLOW_ALPHA);
        double lift = BoardProjection.LIFT * cell;
        for (int i = 0; i < EMBERS; i++) {
            double life = t * EMBER_FLIGHTS_PER_SECOND + i * 0.27 + TowerLifeArt.hash(seedOf(s), i);
            double flown = life - Math.floor(life);
            double along = length * (0.3 + 0.7 * flown);
            double aside = (i % 2 == 0 ? -0.18 : 0.12) * flown * cell;
            BeingStamps.paint(g2, StandingMotif.BEAD, fire.ember, (int) Math.round(flown * (EffectLooks.TONE_STEPS - 1)),
                    (float) (fromX + cos * along - sin * aside), (float) (fromY + sin * along + cos * aside
                            - (0.1 + EMBER_RISE * flown) * lift), (float) (EMBER_CELLS * (1 - 0.5 * flown)), cell,
                    light, (float) Math.min(1, (1 - flown) * 4));
        }
        double endX = fromX + cos * length;
        double endY = fromY + sin * length;
        for (int i = 0; i < SMOKE.length; i++) {
            double[] puff = SMOKE[i];
            BeingStamps.paint(g2, StandingMotif.PUFF, fire.smoke, i * 2, (float) (endX + puff[0] * cell),
                    (float) (endY + (puff[1] - puff[2] * BoardProjection.LIFT) * cell), (float) puff[3], cell,
                    light, SMOKE_ALPHA, i % BeingStamps.POSES);
        }
    }
}
