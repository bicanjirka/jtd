package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.CannonballDraw;
import td.ui.render.EffectLook;
import td.ui.render.MissileDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.ShellTrail;
import td.ui.render.SmokeDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Paints what flies: shells and stones with their shadows, trails and streaks, missiles, and the smoke they leave. */
public final class ProjectilePainter {

    private static final float PROJECTILE_SIZE = 5f;
    private static final float SHELL_STREAK_ALPHA = 0.5f;
    /** A streak's soft band and its paler thread, in the shell's radius, and how faint the band is against the thread. */
    private static final float STREAK_BAND_WIDTH = 1.6f;
    private static final float STREAK_BAND_ALPHA = 0.35f;
    private static final float STREAK_CORE_WIDTH = 0.5f;
    private static final float STREAK_PALER = 0.4f;
    /** A stone's step down its tone's ramp: greyer than fresh. */
    private static final int STONE_TONE = 5;
    /** A painted puff covers less than a flat disc of its radius, so it is placed this much stronger. */
    private static final float SMOKE_STRENGTH = 2.4f;
    /** A charged stone's halo and its sparks, in the stone's radius. */
    private static final float CHARGE_HALO = 3.4f;
    private static final float CHARGE_HALO_ALPHA = 0.6f;
    private static final float CHARGE_SPARK = 0.22f;
    /** A flint shard, a hard stone and a stone's spikes, in a plain stone's radius. */
    private static final float FLINT_SIZE = 4.4f;
    private static final float HARD_SIZE = 1.3f;
    private static final float SPIKE_SIZE = 2.2f;
    private static final int SPIKES = 3;
    /** A missile's halo in flight, in its length. */
    private static final float MISSILE_HALO = 0.45f;
    private static final float MISSILE_HALO_ALPHA = 0.45f;
    /** A shell's shadow on the ground, as wide as this many of the shell's radius and this much as tall. */
    private static final float SHELL_SHADOW_WIDTH = 1.4f;
    private static final float SHELL_SHADOW_FLATTENING = 0.55f;

    /** Paints {@code projectile} on a board of {@code scale} pixels a cell under its level's {@code light}. */
    public void paint(Graphics2D g2, ProjectileDraw projectile, int scale, SceneLight light) {
        switch (projectile) {
            case CannonballDraw shell -> paintShell(g2, shell, scale, light);
            case MissileDraw missile -> paintMissile(g2, missile);
            case SmokeDraw smoke -> paintSmoke(g2, smoke, scale, light);
        }
    }

    /** The shadow on the ground, then the shell over it, lifted along its arc, in its kind's drawing if it has one. */
    void paintShell(Graphics2D g2, CannonballDraw shell, int scale, SceneLight light) {
        float radius = PROJECTILE_SIZE * shell.size();
        float shadowX = radius * SHELL_SHADOW_WIDTH * shell.shadowScale();
        float shadowY = shadowX * SHELL_SHADOW_FLATTENING;
        g2.setColor(EffectLooks.color(EffectLook.SHELL_SHADOW));
        g2.fill(new Ellipse2D.Float(shell.x() - shadowX, shell.y() - shadowY, shadowX * 2, shadowY * 2));
        float x = shell.x();
        float y = shell.y() - shell.lift();
        shell.trail().ifPresent(trail -> ShellTrailArt.trail(g2, trail, PROJECTILE_SIZE, scale, light));
        if (shell.tailX() != x || shell.tailY() != y) {
            streak(g2, shell, x, y, radius);
        }
        if (shell.kind().isPresent()) {
            ShellArt.paint(g2, shell.kind().get(), x, y, radius, headingOf(shell, x, y), light);
        } else {
            paintStone(g2, shell.look(), x, y, radius, scale, light);
        }
    }

    /**
     * Which way a shell drawn at {@code x, y} points on screen: from where its tail or its trail had it a moment ago; up,
     * as it leaves the barrel, before it has moved.
     */
    private static double headingOf(CannonballDraw shell, float x, float y) {
        float fromX = shell.tailX();
        float fromY = shell.tailY();
        if (shell.trail().isPresent() && shell.trail().get().points().size() > 1) {
            ShellTrail.Point behind = shell.trail().get().points().get(1);
            fromX = behind.x();
            fromY = behind.y();
        }
        return fromX == x && fromY == y ? -Math.PI / 2 : Math.atan2(y - fromY, x - fromX);
    }

    /** A fast shell's soft streak along its arc: a faint wide band round a thinner, paler one. */
    private static void streak(Graphics2D g2, CannonballDraw shell, float x, float y, float radius) {
        Stroke defaultStroke = g2.getStroke();
        Line2D.Float line = new Line2D.Float(shell.tailX(), shell.tailY(), x, y);
        Color color = EffectLooks.color(shell.look());
        g2.setColor(ColorAlpha.scaleAlpha(color, SHELL_STREAK_ALPHA * STREAK_BAND_ALPHA));
        g2.setStroke(new BasicStroke(radius * STREAK_BAND_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
        g2.setColor(ColorAlpha.scaleAlpha(ParticleArt.mix(color, Color.WHITE, STREAK_PALER), SHELL_STREAK_ALPHA));
        g2.setStroke(new BasicStroke(radius * STREAK_CORE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
        g2.setStroke(defaultStroke);
    }

    /**
     * A thrown stone: a lit stone with a light top plane, so it reads on a grey floor, or the stone its node made it (a
     * dark shard, a stone set with spikes, a larger darker one); a charged one wears a blue halo and two sparks.
     */
    private static void paintStone(Graphics2D g2, EffectLook look, float x, float y, float radius, int scale,
                                   SceneLight light) {
        boolean charged = look == EffectLook.ARC;
        if (charged) {
            Glows.paint(g2, x, y, radius * CHARGE_HALO, EffectLooks.color(EffectLook.ARC), CHARGE_HALO_ALPHA);
        }
        if (look == EffectLook.FLINT_STONE) {
            BeingStamps.paint(g2, BeingStamps.Motif.SHARD, look, 0, x, y, radius * FLINT_SIZE / scale,
                    scale, light, 1f);
        } else if (look == EffectLook.HARD_STONE || look == EffectLook.SHARP_STONE) {
            BeingStamps.paint(g2, BeingStamps.Motif.CHIP, look, 0, x, y,
                    radius * (look == EffectLook.HARD_STONE ? HARD_SIZE : 1) / scale, scale, light, 1f);
        } else {
            BeingStamps.paint(g2, BeingStamps.Motif.CHIP, EffectLook.STONE, STONE_TONE, x, y, radius / scale, scale,
                    light, 1f);
        }
        if (look == EffectLook.SHARP_STONE) {
            for (int i = 0; i < SPIKES; i++) {
                double a = Math.toRadians(-90 + 360.0 * i / SPIKES);
                BeingStamps.paint(g2, BeingStamps.Motif.SHARD, look, 0, (float) (x + radius * 0.7 * Math.cos(a)),
                        (float) (y + radius * 0.7 * Math.sin(a)), radius * SPIKE_SIZE / scale, scale, light, 1f, i);
            }
        }
        if (charged) {
            BeingStamps.paint(g2, BeingStamps.Motif.BEAD, EffectLook.ARC, 0, x + radius * 0.7f, y - radius * 0.6f,
                    radius * CHARGE_SPARK / scale, scale, light, 1f);
            BeingStamps.paint(g2, BeingStamps.Motif.BEAD, EffectLook.ARC, 0, x - radius * 0.6f, y + radius * 0.5f,
                    radius * CHARGE_SPARK * 0.8f / scale, scale, light, 1f);
        }
    }

    private static void paintMissile(Graphics2D g2, MissileDraw missile) {
        Glows.paint(g2, missile.x(), missile.y(), missile.length() * MISSILE_HALO,
                EffectLooks.color(MissileArt.lookOf(missile.kind())), MISSILE_HALO_ALPHA);
        MissileArt.place(g2, missile.kind(), missile.x(), missile.y(), missile.facingRadians(), missile.length(), false);
    }

    /** One puff of a missile's smoke: a painted puff, fading as it spreads. */
    private static void paintSmoke(Graphics2D g2, SmokeDraw smoke, int scale, SceneLight light) {
        BeingStamps.paint(g2, BeingStamps.Motif.PUFF, smoke.look(), 0, smoke.x(), smoke.y(), smoke.radius() / scale,
                scale, light, Math.clamp(smoke.alpha() * SMOKE_STRENGTH, 0f, 1f));
    }

    /** A flat disc in its colour: a splash's or a puff's. */
    void paintFilledCircle(Graphics2D g2, EffectLook look, float centerX, float centerY, float radius) {
        g2.setColor(EffectLooks.color(look));
        g2.fill(new Ellipse2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2));
    }
}
