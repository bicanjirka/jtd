package td.ui.tower;

import td.ui.enemy.EnemySprites;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.HexGlyph;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Paints what the Hexer's hexes show on the enemies that carry them: each hex's aura, and the Doom's bite. */
final class HexArt {

    private static final Color DEMON = new Color(0x2b1842);
    private static final Color DEMON_EYE = new Color(0xebc8ff);
    private static final Color FLARE_EDGE = new Color(0xffdce8);
    /** A hex's aura: how far it reaches out of the outline, in body radii, weakest to strongest, and in how many steps. */
    private static final float AURA_REACH_LEAST = 0.55f;
    private static final float AURA_REACH_MOST = 0.85f;
    private static final int AURA_REACH_STEPS = 2;
    /** How opaque the weakest aura is; the strongest is solid. */
    private static final float AURA_ALPHA_LEAST = 0.3f;
    /** A Backlash, whose strength is in its strikes, glows steadily this strong between them. */
    private static final float BACKLASH_STEADY = 0.45f;
    /** A full flare: how much further than the strongest aura it reaches, and its pale edge's reach. */
    private static final float FLARE_REACH_MORE = 0.8f;
    private static final float FLARE_EDGE_REACH = 0.3f;

    private HexArt() {
    }

    /**
     * The hexes on an enemy as a glow round its outline: each hex in its colour, wider and more solid the stronger it
     * is, an equal sector of it each when there are several; a Backlash flaring wider with a pale edge as it strikes.
     */
    static void aura(Graphics2D g2, HexAuraDraw aura) {
        EnemyBodyDraw body = aura.body();
        float seen = 1f - body.cloakProgress();
        List<HexAuraDraw.Glow> glows = aura.glows();
        if (seen <= 0f || glows.isEmpty()) {
            return;
        }
        Shape clip = g2.getClip();
        Rectangle2D box = glows.size() > 1 ? EnemySprites.silhouette(body).getBounds2D() : new Rectangle2D.Double();
        double reach = Math.max(box.getWidth(), box.getHeight()) * 2;
        for (int i = 0; i < glows.size(); i++) {
            HexAuraDraw.Glow glow = glows.get(i);
            if (glows.size() > 1) {
                g2.clip(new Arc2D.Double(box.getCenterX() - reach, box.getCenterY() - reach, reach * 2, reach * 2,
                        90 + 360.0 * i / glows.size(), 360.0 / glows.size(), Arc2D.PIE));
            }
            Color color = SpellArt.hexColor(glow.glyph());
            float strength = glow.glyph() == HexGlyph.BACKLASH ? BACKLASH_STEADY : glow.strength();
            float widest = AURA_REACH_LEAST + (AURA_REACH_MOST - AURA_REACH_LEAST)
                    * Math.round(strength * AURA_REACH_STEPS) / AURA_REACH_STEPS;
            EnemySprites.paintHalo(g2, body, color, widest, (AURA_ALPHA_LEAST + (1 - AURA_ALPHA_LEAST) * strength) * seen);
            if (glow.flare() > 0f) {
                EnemySprites.paintHalo(g2, body, color, AURA_REACH_MOST + FLARE_REACH_MORE * glow.flare(),
                        0.5f * glow.flare() * seen);
                EnemySprites.paintHalo(g2, body, FLARE_EDGE, FLARE_EDGE_REACH, glow.flare() * seen);
            }
            g2.setClip(clip);
        }
    }

    /**
     * A Doom's bite: a demon's head diving from above, its jaw opening as it comes so that the enemy stands in its
     * mouth, snapping shut over the body as the Doom pays out, flashing, then fading; a quick bite has no dive, only
     * the closed head fading. The stronger the Doom, the bigger the head, the brighter its eyes and the flash.
     */
    static void doomHead(Graphics2D g2, DoomHeadDraw head) {
        EnemyBodyDraw body = head.body();
        double p = head.progress();
        double bite = DoomHeadDraw.BITE;
        double fade = (1 - body.cloakProgress()) * (head.quick() ? 1 - p
                : p > bite + 0.04 ? Math.max(0, 1 - (p - bite - 0.04) / (1 - bite - 0.04)) : Math.min(1, p / 0.25));
        if (fade <= 0) {
            return;
        }
        Rectangle2D box = EnemySprites.silhouette(body).getBounds2D();
        double r = body.scale();
        double level = head.strength();
        double dive = head.quick() ? 1 : Math.min(1, p / (bite - 0.1));
        double ease = 1 - Math.pow(1 - dive, 3);
        double size = Math.max(box.getWidth(), r * 1.7) * (0.95 + 0.35 * level) * (0.55 + 0.45 * ease);
        double cx = body.x();
        double meet = box.getCenterY();
        double cy = meet - (1 - ease) * r * 4.5;
        double gap = (box.getHeight() + r * 0.4) * (head.quick() ? 0 : jawOpen(p, bite));
        double upper = cy - gap / 2;
        Area shape = new Area(demonHead(cx, upper, size));
        shape.add(new Area(demonJaw(cx, cy + gap / 2, size)));
        Color doom = SpellArt.hexColor(HexGlyph.DOOM);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (r * 0.5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(doom, 0.16 * fade * (0.5 + 0.5 * level)));
        g2.draw(shape);
        g2.setStroke(new BasicStroke((float) (r * 0.26), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(doom, 0.35 * fade * (0.5 + 0.5 * level)));
        g2.draw(shape);
        g2.setStroke(stroke);
        g2.setColor(TowerLifeArt.faded(DEMON, 0.94 * fade));
        g2.fill(shape);
        double hw = size * 0.5;
        for (int side = -1; side <= 1; side += 2) {
            double ex = cx + side * hw * 0.38;
            double ey = upper - size * 0.27;
            Path2D.Double eye = new Path2D.Double();
            eye.moveTo(ex - side * hw * 0.22, ey - size * 0.07);
            eye.lineTo(ex + side * hw * 0.2, ey + size * 0.02);
            eye.lineTo(ex - side * hw * 0.12, ey + size * 0.05);
            eye.closePath();
            TowerLifeArt.glow(g2, ex, ey, size * 0.22, doom, (0.5 + 0.5 * level) * fade);
            g2.setColor(TowerLifeArt.faded(DEMON_EYE, fade));
            g2.fill(eye);
        }
        boolean flash = head.quick() ? p < 0.35 : p >= bite - 0.02 && p < bite + 0.1;
        if (flash) {
            TowerLifeArt.glow(g2, cx, meet, r * (0.8 + 0.7 * level), doom, (0.45 + 0.35 * level) * fade);
        }
    }

    /** How far the head's jaw is open at {@code p}: opening as it dives, wide just before the bite, shut at it. */
    private static double jawOpen(double p, double bite) {
        if (p < 0.4) {
            return p / 0.4 * 0.3;
        }
        if (p < bite - 0.1) {
            return 0.3 + (p - 0.4) / (bite - 0.5) * 0.7;
        }
        return p < bite ? (bite - p) / 0.1 : 0;
    }

    /** A demon's head {@code size} across, its upper teeth along {@code upper}: a broad brow and two horns swept up. */
    private static Shape demonHead(double cx, double upper, double size) {
        double hw = size * 0.5;
        double top = upper - size * 0.62;
        Path2D.Double head = new Path2D.Double();
        head.moveTo(cx - hw * 0.84, upper);
        head.curveTo(cx - hw * 1.05, upper - size * 0.25, cx - hw * 0.8, top, cx, top);
        head.curveTo(cx + hw * 0.8, top, cx + hw * 1.05, upper - size * 0.25, cx + hw * 0.84, upper);
        int teeth = 4;
        double half = hw * 0.84 / teeth;
        for (int i = teeth - 1; i >= 0; i--) {
            double x = cx - hw * 0.84 + 2 * half * (i + 0.5);
            head.lineTo(x + half, upper);
            head.lineTo(x, upper + size * (i == 0 || i == teeth - 1 ? 0.2 : 0.12));
            head.lineTo(x - half, upper);
        }
        head.closePath();
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * hw * 0.55;
            double by = top + size * 0.12;
            Path2D.Double horn = new Path2D.Double();
            horn.moveTo(bx - side * hw * 0.15, by + size * 0.04);
            horn.quadTo(bx + side * hw * 0.55, by - size * 0.05, bx + side * hw * 0.62, by - size * 0.36);
            horn.quadTo(bx + side * hw * 0.35, by - size * 0.12, bx + side * hw * 0.3, by + size * 0.1);
            horn.closePath();
            head.append(horn, false);
        }
        return head;
    }

    /** A demon's lower jaw hanging from {@code lower}: a shallow bowl with three teeth up. */
    private static Shape demonJaw(double cx, double lower, double size) {
        double jw = size * 0.42;
        int teeth = 3;
        Path2D.Double jaw = new Path2D.Double();
        jaw.moveTo(cx - jw, lower);
        jaw.quadTo(cx, lower + size * 0.5, cx + jw, lower);
        for (int i = teeth - 1; i >= 0; i--) {
            double x = cx - jw + 2 * jw * (i + 0.5) / teeth;
            jaw.lineTo(x + jw / (2 * teeth), lower);
            jaw.lineTo(x, lower - size * 0.14);
            jaw.lineTo(x - jw / (2 * teeth), lower);
        }
        jaw.closePath();
        return jaw;
    }
}
