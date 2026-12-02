package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.GroundMarks;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastLook;
import td.ui.render.CastReleaseDraw;
import td.ui.render.ShovedDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * An enemy's ability on the board: the gathering on a caster winding up, the release in the colour of what it gave with
 * its family's ring growing to its reach, and an aura's breath. Every line lies on the ground as a hairline over a
 * faint halo of its colour; what stays the same from cast to cast is a kept picture.
 */
final class CastArt {

    /** Every growing ring walks this many radii from the caster to its reach. */
    private static final int GROWTH_STEPS = 16;
    /** The share of its beat a release ring takes to reach its reach: early, so the rest of the beat it fades there. */
    private static final float REACHED_BY = 0.4f;
    private static final int GATHER_STEPS = 8;
    private static final float RELEASE_ALPHA = 0.9f;
    /** Where a ring starts from, in cells: round the caster, not at a point. */
    private static final float RING_FROM = 0.3f;
    private static final float BLOOM_FROM = 0.3f;
    private static final float BLOOM_GROWTH = 0.3f;
    private static final float BLOOM_ALPHA = 0.55f;
    /** How much paler than its colour a ring's hairline is, so it reads over a field of the same colour. */
    private static final float HAIRLINE_PALE = 0.3f;
    private static final float HALO_WIDTH = 0.06f;
    private static final float HAIRLINE_WIDTH = 0.014f;
    private static final float HALO_LEAST = 2.5f;
    private static final float HAIRLINE_LEAST = 1f;
    private static final float HALO_ALPHA = 0.14f;
    private static final float HAIRLINE_ALPHA = 0.85f;
    private static final float PLUS_ARM = 0.07f;
    private static final float WARD_INNER = 0.82f;
    private static final int BOON_SPOKES = 8;
    private static final float SPOKE_FROM = 1.06f;
    private static final float SPOKE_TO = 1.25f;
    private static final float SUMMON_FROM = 1.2f;
    private static final float SUMMON_DRAW_IN = 0.8f;
    private static final int SUMMON_TICKS = 6;
    private static final float SUMMON_TICK_OUTER = 1.25f;
    private static final float SUMMON_TICK_INNER = 1.05f;
    private static final double SUMMON_TICK_TURN = 0.3;
    private static final int GUSTS = 3;
    private static final float GUST_FROM = 0.7f;
    private static final float GUST_STEP = 0.2f;
    private static final float GUST_DEGREES = 80f;
    private static final int REWIND_TICKS = 12;
    private static final double REWIND_TICK_RADIANS = 0.3;
    private static final double REWIND_TURN = 2.0;
    private static final int HEX_POINTS = 18;
    private static final float HEX_INNER = 0.86f;
    /** The gathering, in cells: under a cell wide, so a lane of casters stays calm. */
    private static final int MOTES = 5;
    private static final float MOTE_RADIUS = 0.025f;
    private static final float MOTE_FAR = 0.32f;
    private static final float MOTE_NEAR = 0.05f;
    private static final float MOTE_SQUASH = 0.5f;
    private static final float GATHER_GLOW_FROM = 0.1f;
    private static final float GATHER_GLOW_GROWTH = 0.12f;
    private static final float GATHER_GLOW_ALPHA = 0.6f;
    private static final float GATHER_REACH = MOTE_FAR + MOTE_NEAR + MOTE_RADIUS;
    private static final float MOTE_PALE = 0.45f;
    /** Well under a release ring's, so a lane of auras stays quiet. */
    private static final float BREATH_RING_ALPHA = 0.3f;

    /** A shoved enemy's streaks, in body radii. */
    private static final int STREAKS = 4;
    private static final float STREAK_ALPHA = 0.7f;
    private static final float STREAK_FROM = 0.9f;
    private static final float STREAK_DRIFT = 1.2f;
    private static final float STREAK_LENGTH = 1.3f;
    private static final float STREAK_SPREAD = 0.42f;
    private static final float STREAK_TAPER = 0.3f;
    private static final float STREAK_CURL = 0.12f;
    private static final float STREAK_WIDTH = 0.08f;
    private static final float STREAK_PALE = 0.4f;

    private record GatherLook(int rgb, int step, int scale) {
    }

    private CastArt() {
    }

    /** A caster gathering its cast: motes of its colour drawn in, a glow growing in its middle. */
    static void paintGather(Graphics2D g2, CastGatherDraw gather, int scale) {
        int step = Math.round(Math.clamp(gather.progress(), 0f, 1f) * GATHER_STEPS);
        if (step == 0 || gather.alpha() <= 0f) {
            return;
        }
        Color color = EnemyLooks.castColor(gather.look(), gather.color());
        Composite composite = g2.getComposite();
        if (gather.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, gather.alpha()));
        }
        Stamps.paint(g2, new GatherLook(color.getRGB() & 0xffffff, step, scale), gather.centerX(), gather.centerY(),
                scale * GATHER_REACH, g -> drawGather(g, (float) step / GATHER_STEPS, scale, color));
        g2.setComposite(composite);
    }

    private static void drawGather(Graphics2D g, float windUp, int scale, Color color) {
        float glow = scale * (GATHER_GLOW_FROM + GATHER_GLOW_GROWTH * windUp);
        g.setPaint(new RadialGradientPaint(0f, 0f, glow, new float[] {0f, 1f},
                new Color[] {ColorAlpha.withAlpha(color, Math.round(255 * GATHER_GLOW_ALPHA * windUp)),
                        ColorAlpha.withAlpha(color, 0)}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fill(new Ellipse2D.Float(-glow, -glow, glow * 2, glow * 2));
        g.setColor(pale(color, MOTE_PALE));
        float far = scale * (MOTE_FAR * (1f - windUp) + MOTE_NEAR);
        float mote = scale * MOTE_RADIUS;
        for (int i = 0; i < MOTES; i++) {
            double angle = i * 2 * Math.PI / MOTES + windUp * Math.PI;
            float x = (float) Math.cos(angle) * far;
            float y = (float) Math.sin(angle) * far * MOTE_SQUASH;
            g.fill(new Ellipse2D.Float(x - mote, y - mote, mote * 2, mote * 2));
        }
    }

    /**
     * A release: a bloom in the colour of what it gave and its family's ring, grown to its reach early in the beat and
     * gone by its end, so no ring lingers over what the cast did. A summons' ring draws in instead, from its reach
     * toward the caster.
     */
    static void paintRelease(Graphics2D g2, CastReleaseDraw release, int scale) {
        float progress = Math.clamp(release.progress(), 0f, 1f);
        float strength = RELEASE_ALPHA * (1f - progress) * release.alpha();
        if (strength <= 0f) {
            return;
        }
        Color color = EnemyLooks.castColor(release.look(), release.color());
        float x = release.centerX();
        float y = release.centerY();
        float grown = eased(progress);
        Glows.paint(g2, x, y, scale * (BLOOM_FROM + BLOOM_GROWTH * grown), color,
                BLOOM_ALPHA * (1f - progress) * release.alpha());
        // In steps, so a ring that grows walks a few kept pictures.
        float reaching = Math.min(1f, progress / REACHED_BY);
        float stepped = eased((float) Math.round(reaching * GROWTH_STEPS) / GROWTH_STEPS);
        float from = Math.min(release.radius(), scale * RING_FROM);
        float radius = from + (release.radius() - from) * stepped;
        Color line = pale(color, HAIRLINE_PALE);
        Path2D marks = new Path2D.Float();
        switch (release.look()) {
            case HEAL -> {
                ring(g2, x, y, radius, scale, line, strength);
                for (int i = 0; i < 4; i++) {
                    double angle = i * Math.PI / 2 + Math.PI / 4;
                    plus(marks, x + (float) Math.cos(angle) * radius, y + (float) Math.sin(angle) * radius, scale * PLUS_ARM);
                }
            }
            case WARD -> {
                ring(g2, x, y, radius, scale, line, strength);
                ring(g2, x, y, radius * WARD_INNER, scale, line, strength);
            }
            case BOON -> {
                ring(g2, x, y, radius, scale, line, strength);
                spokes(marks, x, y, radius * SPOKE_FROM, radius * SPOKE_TO, BOON_SPOKES, 0.0);
            }
            case SUMMON -> {
                float in = release.radius() * (SUMMON_FROM - SUMMON_DRAW_IN * stepped);
                ring(g2, x, y, in, scale, line, strength);
                spokes(marks, x, y, in * SUMMON_TICK_OUTER, in * SUMMON_TICK_INNER, SUMMON_TICKS, SUMMON_TICK_TURN);
            }
            case SHOVE -> {
                for (int i = 0; i < GUSTS; i++) {
                    float r = radius * (GUST_FROM + GUST_STEP * i);
                    marks.append(new Arc2D.Float(x - r, y - r, r * 2, r * 2, -GUST_DEGREES / 2, GUST_DEGREES, Arc2D.OPEN), false);
                    marks.append(new Arc2D.Float(x - r, y - r, r * 2, r * 2, 180 - GUST_DEGREES / 2, GUST_DEGREES, Arc2D.OPEN),
                            false);
                }
            }
            case REWIND -> {
                for (int i = 0; i < REWIND_TICKS; i++) {
                    double start = i * 2 * Math.PI / REWIND_TICKS - stepped * REWIND_TURN;
                    marks.moveTo(x + Math.cos(start) * radius, y + Math.sin(start) * radius);
                    double to = start + REWIND_TICK_RADIANS;
                    marks.lineTo(x + Math.cos(to) * radius, y + Math.sin(to) * radius);
                }
            }
            case HEX -> jagged(marks, x, y, radius);
        }
        stroke(g2, marks, scale, line, strength);
    }

    /**
     * An aura swelling from its caster to its reach: a hairline going out, quiet beside a release. No field under it: a
     * lane of auras would fill the board with it.
     */
    static void paintBreath(Graphics2D g2, AuraBreathDraw breath, int scale) {
        float swell = Math.clamp(breath.progress(), 0f, 1f);
        float stepped = (float) Math.round(swell * GROWTH_STEPS) / GROWTH_STEPS;
        if (stepped <= 0f || stepped >= 1f) {
            return;
        }
        Color color = MarkerLooks.color(breath.color());
        GroundMarks.ring(g2, breath.centerX(), breath.centerY(), breath.radius() * stepped / scale, scale, color,
                BREATH_RING_ALPHA * (float) Math.sin(stepped * Math.PI) * breath.alpha());
    }

    /**
     * Wind behind an enemy a gust carried: a few curled streaks up its body, drifting back from it as they fade.
     */
    static void paintShoved(Graphics2D g2, ShovedDraw shoved) {
        float progress = Math.clamp(shoved.progress(), 0f, 1f);
        float strength = STREAK_ALPHA * (1f - progress);
        if (strength <= 0f) {
            return;
        }
        float r = shoved.scale();
        float backX = (float) -Math.cos(shoved.heading());
        float backY = (float) -Math.sin(shoved.heading());
        float drift = r * (STREAK_FROM + STREAK_DRIFT * progress);
        float length = r * STREAK_LENGTH;
        Path2D streaks = new Path2D.Float();
        for (int i = 0; i < STREAKS; i++) {
            float up = r * STREAK_SPREAD * (i - (STREAKS - 1) / 2f);
            // The streaks nearest the middle trail furthest, as wind closes behind a body.
            float trail = length * (1f - STREAK_TAPER * Math.abs(i - (STREAKS - 1) / 2f));
            float x0 = shoved.x() + backX * drift;
            float y0 = shoved.y() + up + backY * drift;
            float x1 = x0 + backX * trail;
            float y1 = y0 + backY * trail;
            streaks.moveTo(x0, y0);
            streaks.quadTo((x0 + x1) / 2 - backY * r * STREAK_CURL, (y0 + y1) / 2 + backX * r * STREAK_CURL, x1, y1);
        }
        double device = Math.max(1e-6, g2.getTransform().getScaleX());
        Stroke saved = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(HAIRLINE_LEAST / device, r * STREAK_WIDTH), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(pale(EnemyLooks.castColor(CastLook.SHOVE), STREAK_PALE),
                Math.round(255 * strength)));
        g2.draw(streaks);
        g2.setStroke(saved);
    }

    /** The share of the way out a ring is {@code progress} through its beat: fast at first, settling at its reach. */
    private static float eased(float progress) {
        return 1f - (1f - progress) * (1f - progress);
    }

    private static void ring(Graphics2D g2, float x, float y, float radius, int scale, Color color, float alpha) {
        GroundMarks.ring(g2, x, y, radius / scale, scale, color, alpha);
    }

    /** The marks a ring's circle doesn't hold, stroked as the circle is: a hairline over a faint halo. */
    private static void stroke(Graphics2D g2, Path2D marks, int scale, Color color, float alpha) {
        if (marks.getCurrentPoint() == null) {
            return;
        }
        double device = Math.max(1e-6, g2.getTransform().getScaleX());
        Stroke saved = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(HALO_LEAST / device, scale * HALO_WIDTH), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(color, Math.round(255 * alpha * HALO_ALPHA)));
        g2.draw(marks);
        g2.setStroke(new BasicStroke((float) Math.max(HAIRLINE_LEAST / device, scale * HAIRLINE_WIDTH), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(color, Math.round(255 * alpha * HAIRLINE_ALPHA)));
        g2.draw(marks);
        g2.setStroke(saved);
    }

    private static void plus(Path2D marks, float x, float y, float arm) {
        marks.moveTo(x - arm, y);
        marks.lineTo(x + arm, y);
        marks.moveTo(x, y - arm);
        marks.lineTo(x, y + arm);
    }

    private static void spokes(Path2D marks, float x, float y, float from, float to, int count, double turn) {
        for (int i = 0; i < count; i++) {
            double angle = turn + i * 2 * Math.PI / count;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            marks.moveTo(x + cos * from, y + sin * from);
            marks.lineTo(x + cos * to, y + sin * to);
        }
    }

    private static void jagged(Path2D marks, float x, float y, float radius) {
        for (int i = 0; i <= HEX_POINTS; i++) {
            double angle = i * 2 * Math.PI / HEX_POINTS;
            float r = i % 2 == 0 ? radius : radius * HEX_INNER;
            double px = x + Math.cos(angle) * r;
            double py = y + Math.sin(angle) * r;
            if (i == 0) {
                marks.moveTo(px, py);
            } else {
                marks.lineTo(px, py);
            }
        }
    }

    private static Color pale(Color color, float share) {
        return new Color(Math.round(color.getRed() + (255 - color.getRed()) * share),
                Math.round(color.getGreen() + (255 - color.getGreen()) * share),
                Math.round(color.getBlue() + (255 - color.getBlue()) * share));
    }
}
