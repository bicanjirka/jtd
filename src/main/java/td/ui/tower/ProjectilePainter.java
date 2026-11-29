package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Tones;
import td.ui.render.CannonballDraw;
import td.ui.render.EffectLook;
import td.ui.render.MissileDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.SmokeDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Paints what flies: shells and stones with their shadows and streaks, missiles, and the smoke they leave. */
public final class ProjectilePainter {

    private static final float PROJECTILE_SIZE = 5f;
    private static final float SHELL_STREAK_ALPHA = 0.5f;
    /** How much of a shell's radius the lit part keeps; the rest is its shaded edge, bottom right. */
    private static final float SHELL_LIT_SHARE = 0.78f;
    private static final float SHELL_GLINT_SHARE = 0.28f;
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
            Stroke defaultStroke = g2.getStroke();
            g2.setColor(ColorAlpha.scaleAlpha(EffectLooks.color(shell.look()), SHELL_STREAK_ALPHA));
            g2.setStroke(new BasicStroke(radius, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(shell.tailX(), shell.tailY(), x, y));
            g2.setStroke(defaultStroke);
        }
        shell.kind().ifPresentOrElse(kind -> TowerSprites.paintShell(g2, kind, x, y, radius),
                () -> paintBall(g2, shell, x, y, radius));
    }

    /** A shell of no kind of its own: a lit ball in its colour. */
    private static void paintBall(Graphics2D g2, CannonballDraw shell, float x, float y, float radius) {
        Tones tones = Tones.of(EffectLooks.color(shell.look()));
        g2.setColor(tones.shade());
        g2.fill(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
        float lit = radius * SHELL_LIT_SHARE;
        float shift = radius - lit;
        g2.setColor(tones.body());
        g2.fill(new Ellipse2D.Float(x - radius, y - radius, lit * 2 + shift, lit * 2 + shift));
        float glint = radius * SHELL_GLINT_SHARE;
        g2.setColor(tones.highlight());
        g2.fill(new Ellipse2D.Float(x - radius * 0.62f, y - radius * 0.62f, glint * 2, glint * 2));
    }

    private static void paintMissile(Graphics2D g2, MissileDraw missile) {
        AffineTransform save = g2.getTransform();
        g2.translate(missile.x(), missile.y());
        g2.rotate(missile.facingRadians());
        MissileArt.paint(g2, missile.kind(), missile.length(), false);
        g2.setTransform(save);
    }

    private void paintSmoke(Graphics2D g2, SmokeDraw smoke) {
        Composite save = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(smoke.alpha(), 0f, 1f)));
        this.paintFilledCircle(g2, smoke.look(), smoke.x(), smoke.y(), smoke.radius());
        g2.setComposite(save);
    }

    /** A flat disc in its colour: a splash's or a puff's. */
    void paintFilledCircle(Graphics2D g2, EffectLook look, float centerX, float centerY, float radius) {
        g2.setColor(EffectLooks.color(look));
        g2.fill(new Ellipse2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2));
    }
}
