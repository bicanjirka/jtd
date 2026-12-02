package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingStamps;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.render.EffectLook;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.MarkerLook;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/**
 * Paints what rises off an enemy, or falls from it, while a status runs: flames, bubbles, hazard motes, drops, frost,
 * plus signs and the beads of a daze, few and large enough to find at 1x. Each is a small painted mass kept as a picture
 * and placed whole, a pure function of the clock and the enemy's seed, so nothing is stored. A wash or a light on the
 * body itself is not drawn here.
 */
final class EnemyRisingArt {

    private static final Color FIRE = new Color(0xf0, 0x7a, 0x2a);
    private static final Color FIRE_HOT = new Color(0xff, 0xb8, 0x4a);
    private static final Color FIRE_CORE = new Color(0xff, 0xf1, 0xc8);
    private static final Color SOUL = new Color(0x5a, 0x8c, 0xff);
    private static final Color SOUL_HOT = new Color(0xa8, 0xc8, 0xff);
    private static final Color SOUL_CORE = new Color(0xee, 0xf4, 0xff);
    private static final Color BLOOD = new Color(170, 30, 46);
    private static final Color SPLAT = BeingPainter.mix(BLOOD, Color.BLACK, 0.2);
    private static final float SPLAT_SQUASH = 0.45f;
    private static final float SPLAT_STEPS_PER_PIXEL = 2f;
    private static final Color RIME = BeingPainter.mix(MarkerLooks.color(MarkerLook.CHILL), Color.WHITE, 0.7);

    /** The tongues of one flame: where each stands across and toward the eye and how tall, as shares of the flame. */
    private static final double[][] TONGUES = {{0, 0, 1}, {-0.38, 0.05, 0.62}, {0.36, 0.04, 0.7}, {-0.12, 0.1, 0.5}};
    /** How many shapes a flame flickers through, and how many a second. */
    private static final int FLICKERS = 3;
    private static final double FLICKERS_PER_SECOND = 6;
    /** Up to this many flames on a burning body, as many as the fuel left calls for; each where it stands and its size. */
    private static final int MOST_FLAMES = 3;
    private static final float[][] FLAMES = {{-0.2f, -0.35f, 1.0f}, {0.55f, 0.05f, 0.65f}, {-0.7f, 0.0f, 0.58f}};
    private static final int MOST_BUBBLES = 4;
    private static final int MOST_PLUS_SIGNS = 3;
    private static final int MOST_FROST = 3;
    private static final int RIME_BEADS = 3;
    private static final int DAZE_BEADS = 3;
    private static final int MOTES = 2;

    /** Below this radius on screen a body emits the least, at {@link #TINY_BODY_EMISSION} of the full amount. */
    private static final float TINY_BODY_RADIUS = 5.5f;
    private static final float FULL_EMISSION_RADIUS = 7.9f;
    private static final float TINY_BODY_EMISSION = 0.4f;

    private EnemyRisingArt() {
    }

    private enum Mass {
        FLAME,
        SOUL_FLAME,
        EMBER,
        SOUL_EMBER,
        BUBBLE,
        DROP,
        MOTE,
        RIME,
        DAZE_BEAD
    }

    /** A drop that landed, flat on the ground, {@code steps} its radius. */
    private record Splat(int steps) {
    }

    /** One of {@code mass}'s shapes: a flame's flicker, else 0. */
    private record Look(Mass mass, int shape) {
    }

    /** How much of what it emits a body shows for its size, so a swarm of tiny bodies doesn't become noise. */
    private static float sizeShare(float r) {
        return Math.clamp(TINY_BODY_EMISSION + (r - TINY_BODY_RADIUS) / (FULL_EMISSION_RADIUS - TINY_BODY_RADIUS)
                * (1f - TINY_BODY_EMISSION), TINY_BODY_EMISSION, 1f);
    }

    /** How many of {@code most} show at {@code amount} (0 to 1) on a body of {@code r}: at least one. */
    private static int count(int most, float amount, float r) {
        return Math.max(1, Math.round((1 + (most - 1) * Math.clamp(amount, 0f, 1f)) * sizeShare(r)));
    }

    static void paintEmission(Graphics2D g2, EnemyEmissionDraw emission, SceneLight light) {
        float r = emission.scale();
        switch (emission.look()) {
            case BURN -> flames(g2, emission, r, false, light);
            case SOULFIRE -> flames(g2, emission, r, true, light);
            case POISON -> bubbles(g2, emission, r, light);
            case BLEED -> blood(g2, emission, r, light);
            case CHILL -> frost(g2, emission, r, light);
            case HEAL -> plusSigns(g2, emission, r);
            case DAZE -> dazeBeads(g2, emission, r, light);
            case IRRADIATED -> motes(g2, emission, r, light);
        }
    }

    /** As many flames as the fuel left, each flickering through a few shapes, and an ember rising off them. */
    private static void flames(Graphics2D g2, EnemyEmissionDraw e, float r, boolean soul, SceneLight light) {
        int flames = count(MOST_FLAMES, e.amount(), r);
        Mass flame = soul ? Mass.SOUL_FLAME : Mass.FLAME;
        for (int i = 0; i < flames; i++) {
            int shape = Math.floorMod((int) Math.floor(e.seconds() * FLICKERS_PER_SECOND + e.seed() + i * 1.3), FLICKERS);
            float[] at = FLAMES[i];
            StatusMasses.paint(g2, new Look(flame, shape), () -> flame(shape, soul), e.x() + at[0] * r, e.y() + at[1] * r,
                    r * at[2], light, e.alpha());
        }
        double rise = EnemyEffects.frac(e.seconds() * 0.7 + e.seed());
        Mass ember = soul ? Mass.SOUL_EMBER : Mass.EMBER;
        StatusMasses.paint(g2, new Look(ember, 0), () -> bead(soul ? SOUL_HOT : FIRE_HOT), e.x() + r * 0.15f,
                (float) (e.y() - r * (0.9 + rise * 1.4)), r * 0.06, light, (float) (e.alpha() * (1 - rise)));
    }

    /** A few tongues of flame of different heights round a hot core, and a soft halo; {@code shape} flickers it. */
    private static Being flame(int shape, boolean soul) {
        Color outer = soul ? SOUL : FIRE;
        Color mid = soul ? SOUL_HOT : FIRE_HOT;
        Color core = soul ? SOUL_CORE : FIRE_CORE;
        StatusMasses.Sketch sketch = new StatusMasses.Sketch();
        for (int i = 0; i < TONGUES.length; i++) {
            double sway = -0.15 + 0.12 * Math.sin(shape * 5 + i * 1.7);
            double h = 1.1 * TONGUES[i][2] * (0.9 + 0.1 * Math.sin(shape * 7 + i));
            double x = TONGUES[i][0] * 0.42;
            double y = TONGUES[i][1];
            double w = 0.22 * (0.7 + 0.3 * TONGUES[i][2]);
            double lean = sway * h;
            sketch.flow(x, y, w * 0.4, w, x + lean, y, h, w * 0.06, outer);
            sketch.flow(x + lean * 0.08, y + 0.01, w * 0.35, w * 0.66, x + lean * 0.72, y + 0.01, h * 0.72, w * 0.05, mid);
            sketch.flow(x + lean * 0.1, y + 0.02, w * 0.3, w * 0.36, x + lean * 0.42, y + 0.02, h * 0.42, w * 0.05, core);
        }
        return sketch.halo(0, 0, 0.8, 0.9, mid, 0.35).done();
    }

    /** A bead of light: a lamp and a small halo of its colour. */
    private static Being bead(Color color) {
        return new StatusMasses.Sketch().lamp(0, 0, 0, 1, BeingPainter.mix(color, Color.WHITE, 0.35))
                .halo(0, 0, 0, 3.2, color, 0.55).done();
    }

    /** See-through bubbles rising slowly off the body and shrinking as they go, more as the poison is fuller. */
    private static void bubbles(Graphics2D g2, EnemyEmissionDraw e, float r, SceneLight light) {
        int bubbles = count(MOST_BUBBLES, e.amount(), r);
        Color poison = MarkerLooks.color(MarkerLook.POISON);
        for (int i = 0; i < bubbles; i++) {
            double rise = EnemyEffects.frac(e.seconds() * 0.45 + i / 3.0 + e.seed());
            double size = r * (0.15 + 0.06 * i) * (1 - 0.4 * rise);
            float x = e.x() + (float) ((i - 1) * r * 0.55 + Math.sin(e.seconds() * 2.4 + e.seed() + i) * r * 0.08);
            float y = (float) (e.y() - r * (0.2 + rise * 1.4));
            StatusMasses.paint(g2, new Look(Mass.BUBBLE, 0),
                    () -> new StatusMasses.Sketch().sheer(0, 0, 0, 1, poison, 0.75).done(), x, y, size, light,
                    (float) (e.alpha() * (1 - rise * 0.6)));
        }
    }

    /** A drop or two falling from the body to the ground, and the drops it left there. */
    private static void blood(Graphics2D g2, EnemyEmissionDraw e, float r, SceneLight light) {
        float ground = e.y() + r;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, e.alpha() * 0.95f)));
        for (int i = 0; i < 2; i++) {
            int steps = Math.max(1, Math.round(r * (0.32f - 0.08f * i) * SPLAT_STEPS_PER_PIXEL));
            float radius = steps / SPLAT_STEPS_PER_PIXEL;
            Stamps.paint(g2, new Splat(steps), e.x() - r * (0.65f + 0.9f * i), ground + r * (i == 0 ? 0.12f : -0.06f),
                    radius + 1, g -> {
                        g.setColor(SPLAT);
                        g.fill(new Ellipse2D.Float(-radius, -radius * SPLAT_SQUASH, radius * 2, radius * 2 * SPLAT_SQUASH));
                    });
        }
        g2.setComposite(composite);
        double fall = EnemyEffects.frac(e.seconds() * 1.1 + e.seed());
        StatusMasses.paint(g2, new Look(Mass.DROP, 0), EnemyRisingArt::drop, e.x() - r * 0.6f,
                (float) (e.y() + (ground - e.y()) * fall * fall), r * 0.16, light, e.alpha());
    }

    /** A drop: a ball with its tail drawn up behind it. */
    private static Being drop() {
        return new StatusMasses.Sketch().ball(0, 0, 0, 1, BLOOD).limb(0, 0, 0.25, 0.9, 0, 0, 2.5, 0.15, BLOOD).done();
    }

    /** Frost shards falling round the body, more as the slow is deeper, and rime on its feet. */
    private static void frost(Graphics2D g2, EnemyEmissionDraw e, float r, SceneLight light) {
        int shards = count(MOST_FROST, e.amount(), r);
        for (int i = 0; i < shards; i++) {
            double fall = EnemyEffects.frac(e.seconds() * 0.35 + i / 3.0 + e.seed());
            float x = e.x() + (i - 1) * r * 1.15f;
            float y = (float) (e.y() + r * (-1.1 + 1.9 * fall));
            float fade = (float) Math.sin(fall * Math.PI);
            BeingStamps.paint(g2, BeingStamps.Motif.SHARD, EffectLook.FROST, 0, x, y, r * 0.45f, 1,
                    light, e.alpha() * fade, Math.floorMod(i + (int) e.seed(), BeingStamps.POSES));
        }
        for (int i = 0; i < RIME_BEADS; i++) {
            double angle = Math.PI * (0.2 + 0.3 * i);
            StatusMasses.paint(g2, new Look(Mass.RIME, 0), () -> new StatusMasses.Sketch().lamp(0, 0, 0, 1, RIME).done(),
                    e.x() + (float) (Math.cos(angle) * r * 0.8), e.y() + r * 0.85f + (float) (Math.sin(angle) * r * 0.2),
                    r * 0.13, light, e.alpha());
        }
    }

    /** Plus signs rising and fading, more as it heals faster; symbols, flat in their own light. */
    private static void plusSigns(Graphics2D g2, EnemyEmissionDraw e, float r) {
        int signs = count(MOST_PLUS_SIGNS, e.amount(), r);
        Color heal = MarkerLooks.color(MarkerLook.HEAL);
        float h = Math.max(5f, r * 0.55f);
        for (int i = 0; i < signs; i++) {
            double rise = EnemyEffects.frac(e.seconds() * 0.4 + (double) i / signs + e.seed());
            float x = e.x() + (i - (signs - 1) / 2f) * r * 0.8f;
            float y = (float) (e.y() - r * (0.5 + rise * 1.3));
            Symbols.plus(g2, heal, x, y, h, (float) (e.alpha() * (1 - rise * rise)));
        }
    }

    /** Beads of light circling over its head. */
    private static void dazeBeads(Graphics2D g2, EnemyEmissionDraw e, float r, SceneLight light) {
        Color daze = MarkerLooks.color(MarkerLook.DAZED);
        for (int i = 0; i < DAZE_BEADS; i++) {
            double angle = e.seconds() * 2.4 + i * EnemyEffects.TAU / DAZE_BEADS;
            float x = e.x() + (float) (Math.cos(angle) * r * 0.9);
            float y = e.y() - r * 1.35f + (float) (Math.sin(angle) * r * 0.25);
            StatusMasses.paint(g2, new Look(Mass.DAZE_BEAD, 0), () -> bead(daze), x, y, r * 0.14, light,
                    e.alpha());
        }
    }

    /** A mote or two of the hazard colour rising slowly, as many as the dose left, each a lamp in a soft halo. */
    private static void motes(Graphics2D g2, EnemyEmissionDraw e, float r, SceneLight light) {
        Color hazard = MarkerLooks.color(MarkerLook.IRRADIATED);
        int motes = count(MOTES, e.amount(), r);
        for (int i = 0; i < motes; i++) {
            double rise = EnemyEffects.frac(e.seconds() * 0.3 + i / 2.0 + e.seed());
            float x = e.x() + (float) ((i == 0 ? -0.6 : 0.55) * r + Math.sin(e.seconds() * 2 + i) * r * 0.1);
            float y = (float) (e.y() - r * (0.4 + rise * 1.1));
            StatusMasses.paint(g2, new Look(Mass.MOTE, 0), () -> mote(hazard), x, y, r * 0.16, light,
                    (float) (e.alpha() * (1 - 0.5 * rise)));
        }
    }

    private static Being mote(Color hazard) {
        return new StatusMasses.Sketch().lamp(0, 0, 0, 1, BeingPainter.mix(hazard, Color.WHITE, 0.35))
                .halo(0, 0, 0, 5, hazard, 0.75).done();
    }
}
