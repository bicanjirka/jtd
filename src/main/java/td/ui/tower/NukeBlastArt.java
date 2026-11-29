package td.ui.tower;

import td.ui.enemy.EnemyLooks;
import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.Tones;
import td.ui.render.BlastDraw;
import td.ui.render.BoardFlashDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.tower.ParticleArt.Bank;
import td.ui.tower.ParticleArt.Puff;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A nuke going off, slow and huge: its cloud, what it lays on the ground, and its flash over the whole board. Every
 * particle is a function of the blast's progress and seed; nothing is stored.
 */
public final class NukeBlastArt {

    static final Color NUKE_GLOW = new Color(0xc8f04a);
    private static final Color NUKE_SMOKE = new Color(0xc4c290);
    private static final Color NUKE_DUST = new Color(0xa8a27a);
    private static final Color NUKE_HEAT = new Color(0xffc860);
    private static final Color FLASH_LIGHT = new Color(0xfffdf0);
    private static final Color SILHOUETTE = new Color(0x1a140c);

    private static final int NUKE_CAP_RING = 14;
    private static final int NUKE_CAP_TOP = 7;
    private static final int NUKE_STEM = 10;
    private static final int NUKE_SKIRT = 7;
    private static final int NUKE_SURGE = 30;

    private NukeBlastArt() {
    }

    /**
     * A nuclear blast, slow and huge: a fireball on the ground that lifts off and rolls into a mushroom cloud on a stem
     * of dust, a shock ring and a base surge running out across the ground, a ring of cloud round the stem as the
     * shock passes. It cools from white heat through fire to the dusty yellow-green of its fallout, and thins away.
     */
    static void paint(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double x = b.x();
        double y = b.y();
        double vanish = 1 - Easing.inOut(0.72, 1, p);
        double heat = 1 - Easing.clamp01(p / 0.4);
        Color fire = ParticleArt.ramp(heat, NUKE_SMOKE, ParticleArt.ORANGE_FIRE, ParticleArt.YELLOW_FIRE,
                ParticleArt.WHITE_HOT);
        double capR = Math.min(b.edge() * 0.5, u * 1.25) * (0.6 + 0.4 * Easing.outStrong(p / 0.45)) * (1 + 0.12 * p);
        double lift = u * (0.2 + 3.9 * Easing.outStrong((p - 0.04) / 0.6));
        double capY = y - lift;
        double roll = p * 2.4;
        double cloudIn = Easing.inOut(0.03, 0.1, p);

        double surgeOut = Easing.outStrong(p / 0.5);
        double surgeShow = 0.85 * Easing.inOut(0, 0.05, p) * (1 - Easing.inOut(0.4, 0.7, p));
        Bank surge = new Bank(b, b.edge() * (0.3 + 0.5 * surgeOut), u * 0.6 * (0.5 + 0.5 * surgeOut)
                * (1 - 0.5 * Easing.inOut(0.3, 0.7, p)), ParticleArt.mix(NUKE_DUST, fire, heat * 0.5), surgeShow);
        ParticleArt.bank(g2, surge, true);
        if (p < 0.14) {
            double ball = b.edge() * 0.55 * Easing.outStrong(p / 0.05);
            TowerLifeArt.glow(g2, x, y - ball * 0.5, ball * 2, ParticleArt.YELLOW_FIRE, 0.8 * (1 - p / 0.14));
            ParticleArt.puff(g2, new Puff(x, y - ball * 0.55, ball * (1 - 0.4 * cloudIn), ParticleArt.ramp(heat,
                    ParticleArt.ORANGE_FIRE, ParticleArt.YELLOW_FIRE, ParticleArt.WHITE_HOT), 1 - cloudIn, 0));
        }
        double stemShow = cloudIn * vanish;
        List<Puff> cloud = new ArrayList<>();
        for (int i = 0; i < NUKE_SKIRT; i++) {
            double h = ParticleArt.hash(b.seed(), 220 + i);
            double angle = i * 2 * Math.PI / NUKE_SKIRT + h;
            double gx = x + Math.cos(angle) * u * 0.4;
            double gy = y + Math.sin(angle) * u * 0.25;
            double r = u * (0.3 + 0.1 * h);
            cloud.add(new Puff(gx, gy - r * 0.6, r, ParticleArt.mix(NUKE_DUST, fire, heat * 0.4), stemShow, -1e6 + gy));
        }
        double stemTop = capY + capR * 0.15;
        if (stemShow > 0) {
            stem(g2, x, y, stemTop, u, ParticleArt.mix(ParticleArt.mix(NUKE_DUST, NUKE_SMOKE, 0.5), fire, heat * 0.6),
                    stemShow);
        }
        for (int i = 0; i < NUKE_STEM; i++) {
            double t = (i + 0.5) / NUKE_STEM;
            double h = ParticleArt.hash(b.seed(), 30 + i);
            int side = i % 2 == 0 ? -1 : 1;
            double half = u * (0.42 - 0.14 * t);
            double r = u * (0.24 + 0.08 * h) * (1 - 0.25 * t);
            double cy = y + (stemTop - y) * t;
            Color color = ParticleArt.mix(ParticleArt.mix(NUKE_DUST, NUKE_SMOKE, t), fire, heat * (0.3 + 0.6 * t));
            cloud.add(new Puff(x + side * half * (0.35 + 0.2 * h), cy, r, color, stemShow, -1e5 + i));
        }
        if (p > 0.08 && p < 0.4) {
            double wilson = (p - 0.08) / 0.32;
            double rx = capR * (0.7 + 1.0 * wilson);
            double wy = y - lift * 0.5;
            Stroke stroke = g2.getStroke();
            g2.setStroke(new BasicStroke((float) (u * 0.1)));
            g2.setColor(ParticleArt.faded(Color.WHITE, 0.5 * Math.sin(Math.PI * wilson) * vanish));
            g2.draw(new Ellipse2D.Double(x - rx, wy - rx * 0.26, rx * 2, rx * 0.52));
            g2.setStroke(stroke);
        }
        Color cap = ParticleArt.mix(NUKE_SMOKE, fire, heat);
        for (int i = 0; i < NUKE_CAP_RING; i++) {
            double h = ParticleArt.hash(b.seed(), 50 + i);
            double angle = i * 2 * Math.PI / NUKE_CAP_RING + roll;
            double cx = x + Math.cos(angle) * capR * 0.7;
            double cy = capY + Math.sin(angle) * capR * 0.24 + capR * 0.1;
            double r = capR * (0.34 + 0.08 * h);
            double under = (1 - Math.sin(angle)) / 2;
            cloud.add(new Puff(cx, cy, r, ParticleArt.mix(cap, Tones.of(cap).shade(), 0.25 * under), stemShow,
                    Math.sin(angle) * 10));
        }
        for (int i = 0; i < NUKE_CAP_TOP; i++) {
            double h = ParticleArt.hash(b.seed(), 70 + i);
            double angle = i * 2 * Math.PI / NUKE_CAP_TOP + roll * 0.5 + 0.4;
            double cx = x + Math.cos(angle) * capR * 0.38;
            double cy = capY - capR * (0.25 + 0.12 * h) + Math.sin(angle) * capR * 0.12;
            double r = capR * (0.36 + 0.08 * h);
            cloud.add(new Puff(cx, cy, r, ParticleArt.mix(cap, Color.WHITE, 0.08), stemShow, -5 + Math.sin(angle)));
        }
        ParticleArt.puffs(g2, cloud);
        if (heat > 0) {
            TowerLifeArt.glow(g2, x, capY + capR * 0.25, capR * 0.9, ParticleArt.YELLOW_FIRE, 0.55 * heat * cloudIn);
            TowerLifeArt.glow(g2, x, capY, capR * 1.7, NUKE_GLOW, 0.35 * heat * cloudIn);
        }
        ParticleArt.bank(g2, surge, false);
    }

    /** A nuke's heat, scorch, shock and dust rings. */
    static void ground(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double x = b.x();
        double y = b.y();
        double vanish = 1 - Easing.inOut(0.72, 1, p);
        TowerLifeArt.glow(g2, x, y, b.edge() * 1.3, NUKE_HEAT, 0.75 * (1 - Easing.inOut(0, 0.35, p)));
        TowerLifeArt.glow(g2, x, y, b.edge(), ParticleArt.SCORCH, 0.6 * Easing.inOut(0.1, 0.35, p) * vanish);
        double shock = p / 0.2;
        ParticleArt.ring(g2, x, y, b.edge() * 1.6 * Easing.outStrong(shock), u * 0.12 * (1 - Easing.clamp01(shock)),
                ParticleArt.SHOCK, 0.9 * (1 - Easing.clamp01(shock)));
        double dust = p / 0.55;
        ParticleArt.ring(g2, x, y, b.edge() * 2.1 * Easing.outStrong(dust), u * 0.35, NUKE_DUST,
                0.22 * (1 - Easing.clamp01(dust)));
    }

    /** A nuke's stem: a column of dust narrowing up to the cloud, lit down its left side. */
    private static void stem(Graphics2D g2, double x, double foot, double top, double unit, Color color,
                             double alpha) {
        double bottom = unit * 0.55;
        double upper = unit * 0.32;
        Tones tones = Tones.of(color);
        g2.setColor(ParticleArt.faded(tones.shade(), alpha));
        g2.fill(trapezoid(x, foot, top, bottom, upper));
        g2.setColor(ParticleArt.faded(color, alpha));
        g2.fill(trapezoid(x - unit * 0.04, foot, top, bottom * 0.8, upper * 0.8));
        g2.setColor(ParticleArt.faded(tones.highlight(), alpha));
        g2.fill(trapezoid(x - bottom * 0.45, foot, top, bottom * 0.3, upper * 0.3));
    }

    private static Shape trapezoid(double x, double foot, double top, double bottomHalf, double topHalf) {
        Path2D.Double t = new Path2D.Double();
        t.moveTo(x - bottomHalf, foot);
        t.curveTo(x - bottomHalf * 0.6, (foot + top) / 2, x - topHalf, top + (foot - top) * 0.2, x - topHalf, top);
        t.lineTo(x + topHalf, top);
        t.curveTo(x + topHalf, top + (foot - top) * 0.2, x + bottomHalf * 0.6, (foot + top) / 2, x + bottomHalf, foot);
        t.closePath();
        return t;
    }

    /** Below this strength the flash no longer hides the enemies' colours. */
    private static final double SILHOUETTE_FROM = 0.4;
    private static final double FLASH_ALPHA = 0.88;

    /**
     * A nuke's flash over the whole board: a white wash, whitest round the blast, and while it is strong every enemy
     * shows only as a dark silhouette, its shadow thrown away from the flash.
     */
    public static void whiteOut(Graphics2D g2, BoardFlashDraw flash, List<EnemyDraw> enemies, int width, int height) {
        double s = flash.strength();
        g2.setColor(ParticleArt.faded(FLASH_LIGHT, FLASH_ALPHA * s));
        g2.fillRect(0, 0, width + 1, height + 1);
        TowerLifeArt.glow(g2, flash.x(), flash.y(), Math.max(width, height) * 0.6, Color.WHITE, 0.6 * s);
        double show = Easing.clamp01((s - SILHOUETTE_FROM) / 0.25);
        if (show <= 0) {
            return;
        }
        for (EnemyDraw enemy : enemies) {
            switch (enemy) {
                case EnemyBodyDraw body -> silhouette(g2, flash, body, show * (1 - body.cloakProgress()));
                case EnemyFadeDraw _, EnemyEmissionDraw _ -> {
                }
            }
        }
    }

    private static void silhouette(Graphics2D g2, BoardFlashDraw flash, EnemyBodyDraw body, double alpha) {
        if (alpha <= 0) {
            return;
        }
        EnemyLooks.Row row = EnemyLooks.of(body.look());
        float lift = EnemySprites.lift(body.look(), body.x(), body.y(), body.scale());
        float side = row.form().height() * body.scale();
        double away = Math.atan2(body.y() - flash.y(), body.x() - flash.x());
        double reach = body.scale() * 3;
        double endX = body.x() + Math.cos(away) * reach;
        double endY = body.y() + Math.sin(away) * reach;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(body.scale() * 0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(new GradientPaint(body.x(), body.y(), ParticleArt.faded(SILHOUETTE, 0.7 * alpha), (float) endX,
                (float) endY, ParticleArt.faded(SILHOUETTE, 0)));
        g2.draw(new Line2D.Double(body.x(), body.y(), endX, endY));
        g2.setStroke(stroke);
        AffineTransform place = AffineTransform.getTranslateInstance(body.x(), body.y() - lift);
        place.rotate(body.facingRadians());
        Shape top = place.createTransformedShape(row.body().at(body.scale()));
        g2.setColor(ParticleArt.faded(SILHOUETTE, alpha));
        g2.fill(AffineTransform.getTranslateInstance(0, side).createTransformedShape(top));
        g2.fill(AffineTransform.getTranslateInstance(0, side / 2).createTransformedShape(top));
        g2.fill(top);
    }
}
