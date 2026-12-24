package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.Coat;
import td.ui.being.Flat;
import td.ui.being.Placement;
import td.ui.being.Skin;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.CaptiveDraw;
import td.ui.render.CaptivePass;
import td.ui.render.CaptivePassDraw;
import td.ui.render.EffectLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * A captive passing into its element and out of it: it flashes in its fire's pale heart and falls in on itself, and
 * tongues of Soulfire, puffs of snow or sparks burst off it; out of its element it comes the other way round. On its
 * stand it forms again under the gun: Soulfire or snow rises over the stand and the body stands below it, or an ember
 * runs round the post and the Dragon's coils lie where it has been.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CaptivePassArt {

    /** By this share of a body's pass it is all flash, and falls in from there. */
    private static final double FLASHES = 0.3;
    private static final double FIRST_FLASH = 0.45;
    /** It draws itself up this much as it falls in, or as it comes. */
    private static final double STRETCH = 0.22;
    private static final float GLOW_CELLS = 0.75f;
    private static final double GLOW_ALPHA = 0.36;
    /** The Daemon's fire as it goes: how wide each side, how tall, how far under the body's middle its foot is. */
    private static final double FLARE_WIDE = 0.4;
    private static final double FLARE_TALL = 1.15;
    private static final double FLARE_FOOT = 0.4;
    private static final Beat FLARE_UP = new Beat(0.05, 0.5);
    private static final Beat FLARE_OUT = new Beat(0.42, 1);
    private static final int PUFFS = 7;
    private static final double PUFF_CELLS = 0.2;
    private static final Beat FLURRY_SWELLS = new Beat(0, 0.3);
    private static final Beat FLURRY_MELTS = new Beat(0.4, 1);
    private static final int SPARKS = 8;
    private static final double SPARK_CELLS = 0.045;
    private static final Beat SPARKS_FLY = new Beat(0.18, 1);
    private static final Beat SPARKS_DIE = new Beat(0.5, 1);
    private static final long BOARD_SEED = 5;

    /** Where a chained captive lies round the middle of its stand, in cells of the screen. */
    private static final double SEAT = 0.34;
    private static final double CROWN = -0.62;
    private static final double HALF_WIDE = 0.62;
    private static final double STAND_MIDDLE = -0.12;
    /** The front goes over the stand between these shares; it swells up first and burns out last. */
    private static final Beat RISES = new Beat(0.06, 0.86);
    private static final Beat SWELLS = new Beat(0, 0.16);
    private static final Beat BURNS_OUT = new Beat(0.74, 1);
    /** The silhouette is seen this far ahead of the body, in cells. */
    private static final double AHEAD = 0.13;
    private static final double LEAD_ALPHA = 0.85;
    private static final int FRONT_PUFFS = 5;
    private static final double FRONT_TALL = 0.56;
    private static final double FRONT_TOP = -0.4;
    private static final double FLICKERS = 34;
    /** The ember starts where the tail lies and ends where the head does, once round, in radians. */
    private static final double RUN_FROM = Math.toRadians(158);
    private static final double RUN_ROUND = 2 * Math.PI;
    private static final double ROUND_WIDE = 0.34;
    private static final double ROUND_DEEP = 0.24;
    private static final double ROUND_MIDDLE = 0;
    /** How much of a comet is its round head. */
    private static final double HEAD = 0.2;
    private static final double EMBER_CELLS = 0.12;
    private static final int TRAIL_STEPS = 16;
    private static final double TRAIL = Math.toRadians(95);

    /** A captive alone as it is chained at the last tier, where alone one breaks loose. */
    private static final Map<ScorcherBodies.Kind, Being> CHAINED = chained();

    /** A pass's tones: the edge of what burns or blows, its body, its heart; the heart is what a body flashes in. */
    private record Tones(Color edge, Color body, Color heart) {

        static Tones of(EffectLook edge, EffectLook body, EffectLook heart) {
            return new Tones(EffectLooks.color(edge), EffectLooks.color(body), EffectLooks.color(heart));
        }
    }

    private static final Tones SOUL = Tones.of(EffectLook.SOUL_FIRE, EffectLook.SOUL_HEAT, EffectLook.SOUL_FIRE_CORE);
    private static final Tones SNOW = Tones.of(EffectLook.COLD_BREATH, EffectLook.CRYO_BRIGHT, EffectLook.CRYO_BRIGHT);
    private static final Tones EMBER = Tones.of(EffectLook.DRAGON_FIRE, EffectLook.FIRE, EffectLook.BLAST_FIRE_HOT);

    private CaptivePassArt() {
    }

    private static Map<ScorcherBodies.Kind, Being> chained() {
        ScorcherCut cut = ScorcherCut.of(WorkPose.TIERS - 1, false, false, 0);
        Map<ScorcherBodies.Kind, Being> alone = new EnumMap<>(ScorcherBodies.Kind.class);
        for (ScorcherBodies.Kind kind : ScorcherBodies.Kind.values()) {
            alone.put(kind, ScorcherBodies.alone(kind, cut));
        }
        return alone;
    }

    private static Tones tonesOf(ScorcherBodies.Kind kind) {
        return switch (kind) {
            case DAEMON -> SOUL;
            case YETI -> SNOW;
            case DRAGON, OIL -> EMBER;
        };
    }

    private static ScorcherBodies.Kind kindOf(CaptiveDraw.Creature creature) {
        return switch (creature) {
            case DAEMON, SOUL_FLAME -> ScorcherBodies.Kind.DAEMON;
            case YETI -> ScorcherBodies.Kind.YETI;
            case DRAGON -> ScorcherBodies.Kind.DRAGON;
        };
    }

    /** A body placed in a coat, so much of its width and height, so opaque. */
    @FunctionalInterface
    private interface Body {
        void paint(float wide, float high, Coat coat, float alpha);
    }

    /** A captive out on the board. */
    static void onBoard(Graphics2D g2, CaptivePassDraw draw, SceneLight light) {
        CaptiveDraw captive = draw.captive();
        ScorcherBodies.Kind kind = kindOf(captive.creature());
        CaptiveArt.ground(g2, faded(captive, 1f - draw.pass().share()));
        float x = captive.x();
        float y = captive.y() - CaptiveArt.middle(captive);
        float unit = captive.unit() * captive.size();
        glow(g2, kind, draw.pass(), x, y, unit);
        // The Daemon comes out of its fire, and goes into it.
        boolean before = kind == ScorcherBodies.Kind.DAEMON && draw.pass().way() == CaptivePass.Way.APPEARING;
        Runnable body = () -> body(draw.pass(), kind,
                (wide, high, coat, alpha) -> CaptiveArt.body(g2, captive, wide, high, coat, light, alpha));
        if (!before) {
            body.run();
        }
        BlastPen.round(g2, x, y, unit, pen -> burst(pen, kind, draw.pass().share(), BOARD_SEED));
        if (before) {
            body.run();
        }
    }

    private static CaptiveDraw faded(CaptiveDraw of, float alpha) {
        return new CaptiveDraw(of.creature(), of.x(), of.y(), of.heading(), of.reach(), 0f, of.unit(), alpha);
    }

    /** The captive on its stand, under the gun, the bare stand at {@code stand} painted; {@code whole} is the stand with it. */
    static void onStand(Graphics2D g2, ScorcherBodies.Kind kind, CaptivePass pass, Being whole, Placement stand, long seed,
                        SceneLight light) {
        float cell = stand.scale();
        if (pass.way() == CaptivePass.Way.FORMING) {
            forming(g2, kind, pass.share(), whole, stand, light);
            return;
        }
        float middle = (float) STAND_MIDDLE * cell;
        glow(g2, kind, pass, stand.x(), stand.y() + middle, cell);
        body(pass, kind, (wide, high, coat, alpha) -> WorkSprites.place(g2, CHAINED.get(kind),
                stand.squashed(wide, high).slid(0, middle * (1 - high)), coat, light, alpha));
        BlastPen.round(g2, stand.x(), stand.y() + middle, cell, pen -> burst(pen, kind, pass.share(), seed));
    }

    /** Asks for what a captive about to go shows, before it does. */
    static void want(ScorcherBodies.Kind kind, Placement stand, SceneLight light) {
        WorkSprites.want(CHAINED.get(kind), stand, Skin.SOLID, light);
        WorkSprites.want(CHAINED.get(kind), stand, Flat.of(tonesOf(kind).heart()), light);
    }

    /** The light a body passes in, round its middle. */
    private static void glow(Graphics2D g2, ScorcherBodies.Kind kind, CaptivePass pass, float x, float y, float unit) {
        Glows.paint(g2, x, y, GLOW_CELLS * unit, tonesOf(kind).body(), GLOW_ALPHA * (1 - Easing.inOut(pass.share())));
    }

    /** A body flashing and falling in on itself, or coming out of the flash. */
    private static void body(CaptivePass pass, ScorcherBodies.Kind kind, Body body) {
        Coat flash = Flat.of(tonesOf(kind).heart());
        double t = Math.min(1, pass.share() / CaptivePasses.BODY_SHARE);
        if (pass.way() == CaptivePass.Way.APPEARING) {
            double grown = Easing.out(t);
            double wide = 0.25 + 0.75 * grown;
            double high = 0.25 + 0.75 * grown + STRETCH * Math.sin(Math.PI * grown);
            double left = 1 - Easing.inOut(FLASHES, 1, t);
            if (left < 1) {
                body.paint((float) wide, (float) high, Skin.SOLID, 1f);
            }
            if (left > 0) {
                body.paint((float) wide, (float) high, flash, (float) left);
            }
            return;
        }
        if (t < FLASHES) {
            body.paint(1f, 1f, Skin.SOLID, 1f);
            body.paint(1f, 1f, flash, (float) (FIRST_FLASH + (1 - FIRST_FLASH) * t / FLASHES));
        } else if (t < 1) {
            double in = (t - FLASHES) / (1 - FLASHES);
            body.paint((float) (1 - Math.pow(in, 1.4)), (float) ((1 - in * in * in) * (1 + STRETCH * Math.sin(Math.PI * in))),
                    flash, 1f);
        }
    }

    /** Its element bursting off a body, a cell a unit round the body's middle. */
    private static void burst(BlastPen pen, ScorcherBodies.Kind kind, double share, long seed) {
        switch (kind) {
            case DAEMON -> flare(pen, share);
            case YETI -> flurry(pen, share, seed);
            case DRAGON, OIL -> sparks(pen, share, seed);
        }
    }

    /** One flame that shoots up round the body and burns out from its foot. */
    private static void flare(BlastPen pen, double share) {
        double up = FLARE_UP.thrown(share);
        double left = FLARE_OUT.left(share);
        double wide = FLARE_WIDE * up * left;
        double foot = FLARE_FOOT - 0.3 * (1 - left);
        flame(pen, SOUL, 0, foot, wide, FLARE_TALL * up * (0.35 + 0.65 * left), share * FLICKERS * 0.5);
    }

    /** Snow thrown out low to both sides, each puff in its own hop, where it melts. */
    private static void flurry(BlastPen pen, double share, long seed) {
        for (int i = 0; i < PUFFS; i++) {
            double side = i % 2 == 0 ? -1 : 1;
            double far = 0.18 + 0.5 * TowerLifeArt.hash(seed, i);
            double late = 0.18 * TowerLifeArt.hash(seed, i + PUFFS);
            double t = Easing.clamp01((share - late) / (1 - late));
            double r = PUFF_CELLS * (1.3 - far) * FLURRY_SWELLS.gone(t) * FLURRY_MELTS.left(t);
            if (r > 0) {
                double hop = (0.1 + 0.25 * TowerLifeArt.hash(seed, i + 2 * PUFFS)) * Math.sin(Math.PI * Easing.out(t));
                FlatPuff.paint(pen.g(), side * far * (0.35 + 0.65 * Easing.out(t)), 0.36 - 0.12 * far - hop, r, SNOW.edge(),
                        SNOW.body(), Color.WHITE, 1);
            }
        }
    }

    /** Sparks shooting out every way, long and thin, the most of them up. */
    private static void sparks(BlastPen pen, double share, long seed) {
        double flown = SPARKS_FLY.thrown(share);
        if (flown <= 0) {
            return;
        }
        for (int i = 0; i < SPARKS; i++) {
            double angle = -Math.PI / 2 + Math.PI * 1.7 * ((i + TowerLifeArt.hash(seed, i)) / SPARKS - 0.5);
            double far = 0.2 + (0.35 + 0.4 * TowerLifeArt.hash(seed, i + SPARKS)) * flown;
            double r = SPARK_CELLS * (0.6 + 0.8 * TowerLifeArt.hash(seed, i + 2 * SPARKS)) * SPARKS_DIE.left(share);
            double tail = Math.max(0.1, far - (0.1 + r * 6) * (1 - 0.5 * flown));
            double drop = 0.12 * flown * flown;
            if (r > 0) {
                pen.fill(BlastShapes.drop(Math.cos(angle) * far, Math.sin(angle) * far + drop, Math.cos(angle) * tail, Math.sin(angle) * tail,
                        r), i % 2 == 0 ? EMBER.heart() : EMBER.body(), 1);
            }
        }
    }

    /** One fire of three tongues, {@code wide} each side of its foot, in its three tones. */
    private static void flame(BlastPen pen, Tones tones, double x, double y, double wide, double tall, double lick) {
        if (wide <= 0.01 || tall <= 0.01) {
            return;
        }
        pen.fill(BlastShapes.tongues(x, y, wide, tall, 0, lick, 0.72), tones.edge(), 1);
        pen.fill(BlastShapes.tongues(x, y, wide * 0.74, tall * 0.7, 0, lick + 0.6, 0.7), tones.body(), 1);
        pen.fill(BlastShapes.tongues(x, y, wide * 0.42, tall * 0.4, 0, lick + 1.2, 0.7), tones.heart(), 1);
    }

    /** The captive coming back onto its stand under its element. */
    private static void forming(Graphics2D g2, ScorcherBodies.Kind kind, double t, Being whole, Placement stand, SceneLight light) {
        double strength = SWELLS.gone(t) * BURNS_OUT.left(t);
        double gone = RISES.gone(t);
        double at = RUN_FROM - RUN_ROUND * gone;
        double line = SEAT + (CROWN - SEAT) * gone;
        boolean runs = kind == ScorcherBodies.Kind.DRAGON;
        Shape there = runs ? pie(at, RUN_FROM) : new Rectangle2D.Double(-1, line, 2, 1);
        within(g2, stand, there, () -> WorkSprites.place(g2, whole, stand, Skin.SOLID, light, 1f));
        if (strength > 0 && !runs) {
            within(g2, stand, new Rectangle2D.Double(-1, line - AHEAD, 2, AHEAD), () -> WorkSprites.place(g2, CHAINED.get(kind), stand,
                    Flat.of(tonesOf(kind).heart()), light, (float) (LEAD_ALPHA * strength)));
        }
        BlastPen.round(g2, stand.x(), stand.y(), stand.scale(), pen -> {
            if (runs) {
                ember(pen, at, strength);
            } else {
                front(pen, kind, line, gone, t, strength);
            }
        });
    }

    /** {@code painting} seen only within {@code window}, given in cells round the middle of {@code stand}. */
    private static void within(Graphics2D g2, Placement stand, Shape window, Runnable painting) {
        AffineTransform cells = AffineTransform.getTranslateInstance(stand.x(), stand.y());
        cells.scale(stand.scale(), stand.scale());
        Shape before = g2.getClip();
        g2.clip(cells.createTransformedShape(window));
        painting.run();
        g2.setClip(before);
    }

    /** The fire, or the row of snow, that rises with the line, as wide as what it goes over. */
    private static void front(BlastPen pen, ScorcherBodies.Kind kind, double line, double gone, double t, double strength) {
        // The gun hides what is still to come above this, so nothing is left burning in the air over it.
        double at = Math.max(line, FRONT_TOP);
        double half = HALF_WIDE * (0.55 + 0.45 * Math.sin(Math.PI * Math.min(1, 0.2 + gone * 0.75)));
        if (kind == ScorcherBodies.Kind.DAEMON) {
            flame(pen, SOUL, 0, at + 0.05, half * 0.8 * strength, FRONT_TALL * strength, t * FLICKERS);
            return;
        }
        for (int i = 0; i < FRONT_PUFFS; i++) {
            double across = (i + 0.5) / FRONT_PUFFS * 2 - 1;
            double beat = Math.sin(t * FLICKERS * 0.4 + i * 2.3);
            double r = 1.15 * half / FRONT_PUFFS * strength * (1.25 - 0.45 * across * across + 0.12 * beat);
            FlatPuff.paint(pen.g(), across * half * 0.86, at + 0.09 * across * across, r, SNOW.edge(), SNOW.body(), Color.WHITE, 1);
        }
    }

    /** A comet of embers at angle {@code at} of its way round the post, its trail tapering behind it. */
    private static void ember(BlastPen pen, double at, double strength) {
        if (strength <= 0) {
            return;
        }
        pen.fill(trail(at, EMBER_CELLS * strength, TRAIL), EMBER.edge(), 1);
        pen.fill(trail(at, EMBER_CELLS * 0.55 * strength, TRAIL * 0.6), EMBER.heart(), 1);
    }

    /** A drop {@code r} large at angle {@code at} of the way round, drawn out along {@code length} of it behind. */
    private static Path2D.Double trail(double at, double r, double length) {
        Path2D.Double p = new Path2D.Double();
        for (int i = -TRAIL_STEPS; i <= TRAIL_STEPS; i++) {
            // Out along one side from the round head to the point of the tail and back along the other.
            double back = 1 - Math.abs(i) / (double) TRAIL_STEPS;
            double thick = r * Math.sqrt(back < HEAD ? 1 - Math.pow(1 - back / HEAD, 2) : 1) * (back < HEAD ? 1 : (1 - back) / (1 - HEAD));
            double angle = at + length * back;
            double out = Math.signum(i) * thick;
            double x = Math.cos(angle) * (ROUND_WIDE + out);
            double y = ROUND_MIDDLE + Math.sin(angle) * (ROUND_DEEP + out);
            if (i == -TRAIL_STEPS) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        return p;
    }

    /** What lies between two angles round the post, as far out as a captive reaches. */
    private static Shape pie(double from, double to) {
        return new Arc2D.Double(-1.2, ROUND_MIDDLE - 1.2, 2.4, 2.4, -Math.toDegrees(from), -Math.toDegrees(to - from), Arc2D.PIE);
    }
}
