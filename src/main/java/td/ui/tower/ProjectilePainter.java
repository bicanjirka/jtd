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
import td.ui.render.SmokeDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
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
    /** Stamps are sized in board pixels: a cell of one pixel. */
    private static final int PIXELS = 1;
    /** A stone's step down its tone's ramp: greyer than fresh. */
    private static final int STONE_TONE = 5;
    /** A painted puff covers less than a flat disc of its radius, so it is placed this much stronger. */
    private static final float SMOKE_STRENGTH = 1.8f;
    /** A charged stone's halo and its sparks, in the stone's radius. */
    private static final float CHARGE_HALO = 3.4f;
    private static final float CHARGE_HALO_ALPHA = 0.6f;
    private static final float CHARGE_SPARK = 0.22f;
    /** A missile's halo in flight, in its length. */
    private static final float MISSILE_HALO = 0.45f;
    private static final float MISSILE_HALO_ALPHA = 0.45f;
    /** A shell's shadow on the ground, as wide as this many of the shell's radius and this much as tall. */
    private static final float SHELL_SHADOW_WIDTH = 1.4f;
    private static final float SHELL_SHADOW_FLATTENING = 0.55f;

    public void paint(Graphics2D g2, ProjectileDraw projectile) {
        switch (projectile) {
            case CannonballDraw shell -> paintShell(g2, shell);
            case MissileDraw missile -> paintMissile(g2, missile);
            case SmokeDraw smoke -> paintSmoke(g2, smoke);
        }
    }

    /** The shadow on the ground, then the shell over it, lifted along its arc, in its kind's drawing if it has one. */
    void paintShell(Graphics2D g2, CannonballDraw shell) {
        float radius = PROJECTILE_SIZE * shell.size();
        float shadowX = radius * SHELL_SHADOW_WIDTH * shell.shadowScale();
        float shadowY = shadowX * SHELL_SHADOW_FLATTENING;
        g2.setColor(EffectLooks.color(EffectLook.SHELL_SHADOW));
        g2.fill(new Ellipse2D.Float(shell.x() - shadowX, shell.y() - shadowY, shadowX * 2, shadowY * 2));
        float x = shell.x();
        float y = shell.y() - shell.lift();
        shell.trail().ifPresent(trail -> ShellTrailArt.trail(g2, trail, PROJECTILE_SIZE));
        if (shell.tailX() != x || shell.tailY() != y) {
            streak(g2, shell, x, y, radius);
        }
        shell.kind().ifPresentOrElse(kind -> TowerSprites.paintShell(g2, kind, x, y, radius),
                () -> paintStone(g2, shell.look(), x, y, radius));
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
     * A thrown stone: a lit stone with a light top plane, so it reads on a grey floor; a charged one wears a blue halo
     * and two sparks.
     */
    private static void paintStone(Graphics2D g2, EffectLook look, float x, float y, float radius) {
        boolean charged = look == EffectLook.ARC;
        if (charged) {
            Glows.paint(g2, x, y, radius * CHARGE_HALO, EffectLooks.color(EffectLook.ARC), CHARGE_HALO_ALPHA);
        }
        BeingStamps.paint(g2, BeingStamps.Motif.CHIP, EffectLook.STONE, STONE_TONE, x, y, radius, PIXELS,
                SceneLight.none(), 1f);
        if (charged) {
            BeingStamps.paint(g2, BeingStamps.Motif.BEAD, EffectLook.ARC, 0, x + radius * 0.7f, y - radius * 0.6f,
                    radius * CHARGE_SPARK, PIXELS, SceneLight.none(), 1f);
            BeingStamps.paint(g2, BeingStamps.Motif.BEAD, EffectLook.ARC, 0, x - radius * 0.6f, y + radius * 0.5f,
                    radius * CHARGE_SPARK * 0.8f, PIXELS, SceneLight.none(), 1f);
        }
    }

    private static void paintMissile(Graphics2D g2, MissileDraw missile) {
        AffineTransform save = g2.getTransform();
        g2.translate(missile.x(), missile.y());
        g2.rotate(missile.facingRadians());
        Glows.paint(g2, 0, 0, missile.length() * MISSILE_HALO, EffectLooks.color(MissileArt.lookOf(missile.kind())),
                MISSILE_HALO_ALPHA);
        MissileArt.paint(g2, missile.kind(), missile.length(), false);
        g2.setTransform(save);
    }

    /** One puff of a missile's smoke: a painted puff, fading as it spreads. */
    private static void paintSmoke(Graphics2D g2, SmokeDraw smoke) {
        BeingStamps.paint(g2, BeingStamps.Motif.PUFF, smoke.look(), 0, smoke.x(), smoke.y(), smoke.radius(),
                PIXELS, SceneLight.none(), Math.clamp(smoke.alpha() * SMOKE_STRENGTH, 0f, 1f));
    }

    /** A flat disc in its colour: a splash's or a puff's. */
    void paintFilledCircle(Graphics2D g2, EffectLook look, float centerX, float centerY, float radius) {
        g2.setColor(EffectLooks.color(look));
        g2.fill(new Ellipse2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2));
    }
}
