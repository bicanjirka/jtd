package td.ui.tower;

import td.ui.enemy.EnemySprites;
import td.ui.paint.Stamps;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.HexGlyph;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Paints what the Hexer's hexes show on the enemies that carry them: each hex's aura, and the Doom's bite. */
final class HexArt {

    private static final Color FLARE_EDGE = new Color(0xffdce8);
    /** The head's tones: a near-black violet base, darker than any tower's purple; a dusky light plane; a shade. */
    private static final Color DEMON_BASE = new Color(0x1a0d29);
    private static final Color DEMON_LIT = new Color(0x543380);
    private static final Color DEMON_SHADE = new Color(0x0d0616);
    private static final Color DEMON_EYE = new Color(0xebc8ff);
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
    /** The tallest a head is drawn, in the body's heights: strength shows in the eyes and the flash, not in size. */
    private static final double HEAD_TALLEST = 1.6;
    /** How tall a shut head is against its size, horns left out: from its brow to the bottom of its jaw. */
    private static final double HEAD_HEIGHT = 0.92;
    /** A head's kept pictures: each size this much larger than the one before, its jaw open in so many steps. */
    private static final double SIZE_STEP = 1.06;
    private static final int JAW_STEPS = 4;
    /** How finely the open jaw's gap is kept, in parts of the head's size. */
    private static final int GAP_PARTS = 8;
    /** Where the head's picture reaches round its brow's edge, in its sizes; below, also as far as its jaw hangs. */
    private static final double HEAD_REACH_SIDE = 0.7;
    private static final double HEAD_REACH_UP = 1.15;
    private static final double HEAD_REACH_DOWN = 0.36;

    /** One kept picture of the head: its size step, how far its jaw hangs in parts of its size, how its eyes burn. */
    private record HeadLook(int sizeStep, int gapParts, Eyes eyes) {
    }

    /** How a head's eyes burn: a weak Doom's, a strong one's, flaring at the bite. */
    private enum Eyes {
        WEAK(0.55, 0.09, 0),
        STRONG(0.9, 0.11, 0),
        FLARING(1, 0.12, 0.5);

        private final double bright;
        private final double glow;
        private final double white;

        Eyes(double bright, double glow, double white) {
            this.bright = bright;
            this.glow = glow;
            this.white = white;
        }
    }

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
     * A Doom's bite: a demon's head painted as a being is, diving from above, its jaw opening as it comes so that the
     * enemy stands in its mouth, snapping shut over the body as the Doom pays out, its eyes flaring and a short burst
     * of light behind it, then fading; a quick bite has no dive, only the shut head fading. A stronger Doom shows in
     * brighter eyes and a bigger burst, hardly in its size.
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
        double full = Math.min(Math.max(box.getWidth(), r * 1.7) * (1 + 0.12 * level),
                HEAD_TALLEST * box.getHeight() / HEAD_HEIGHT);
        int sizeStep = (int) Math.round(Math.log(full * (0.55 + 0.45 * ease)) / Math.log(SIZE_STEP));
        double size = Math.pow(SIZE_STEP, sizeStep);
        double open = head.quick() ? 0 : Math.round(jawOpen(p, bite) * (JAW_STEPS - 1)) / (double) (JAW_STEPS - 1);
        int gapParts = (int) Math.round((box.getHeight() + r * 0.4) * open / size * GAP_PARTS);
        double gap = size * gapParts / GAP_PARTS;
        double cx = body.x();
        double meet = box.getCenterY();
        double cy = meet - (1 - ease) * r * 4.5;
        double upper = cy - gap / 2;
        double lower = cy + gap / 2;
        Color doom = SpellArt.hexColor(HexGlyph.DOOM);
        // a breath from the jaw and the mouth, none round the brow or the horns; nearly the same for every Doom, since
        // the burst carries the strength
        double glow = 0.55 * fade;
        double reach = 1 + 0.25 * level;
        TowerLifeArt.glow(g2, cx, cy + size * 0.1, (size * 0.3 + gap * 0.25) * reach, doom, 0.2 * glow);
        TowerLifeArt.glow(g2, cx + size * 0.04, lower + size * 0.18, size * 0.36 * reach, doom, 0.5 * glow);
        double burst = head.quick() ? Math.max(0, 1 - p / 0.3)
                : p >= bite - 0.02 && p < bite + 0.1 ? 1 - (p - bite + 0.02) / 0.12 : 0;
        if (burst > 0) {
            TowerLifeArt.glow(g2, cx, meet, r * (1.1 + 0.9 * level) * (1.25 - 0.25 * burst), doom,
                    (0.4 + 0.45 * level) * burst * fade);
        }
        Eyes eyes = burst > 0.3 ? Eyes.FLARING : level >= 0.5 ? Eyes.STRONG : Eyes.WEAK;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, fade)));
        Stamps.paint(g2, new HeadLook(sizeStep, gapParts, eyes), (float) cx, (float) upper, -HEAD_REACH_SIDE * size,
                -HEAD_REACH_UP * size, HEAD_REACH_SIDE * size, gap + HEAD_REACH_DOWN * size,
                g -> paintHead(g, size, gap, eyes, doom));
        g2.setComposite(composite);
    }

    /**
     * The head {@code size} across round the middle of its brow's edge, its jaw hanging {@code gap} below: a dark base,
     * a lit plane on the brow and the top-left of each horn, a shade along each horn's underside and bottom right on
     * the jaw, the jaw's upper edge lit so an open jaw reads as a solid mass, and its eyes.
     */
    private static void paintHead(Graphics2D g, double size, double gap, Eyes eyes, Color doom) {
        AffineTransform unit = AffineTransform.getScaleInstance(size, size);
        AffineTransform hung = AffineTransform.getTranslateInstance(0, gap);
        hung.scale(size, size);
        Shape upper = unit.createTransformedShape(DoomHeadShapes.HEAD);
        Shape jaw = hung.createTransformedShape(DoomHeadShapes.JAW);
        g.setColor(DEMON_BASE);
        g.fill(upper);
        g.fill(jaw);
        Shape clip = g.getClip();
        for (int side = -1; side <= 1; side += 2) {
            Shape horn = unit.createTransformedShape(DoomHeadShapes.horn(side));
            g.clip(horn);
            g.setColor(TowerLifeArt.faded(DEMON_SHADE, 0.85));
            g.fill(outsideOf(horn, -size * 0.05, -size * 0.07));
            // the left horn faces the light: its lit plane wide, the right one's a sliver
            g.setColor(side < 0 ? DEMON_LIT : TowerLifeArt.faded(DEMON_LIT, 0.7));
            g.fill(outsideOf(horn, size * (side < 0 ? 0.07 : 0.035), size * (side < 0 ? 0.06 : 0.03)));
            g.setClip(clip);
        }
        g.clip(unit.createTransformedShape(DoomHeadShapes.BROW));
        g.setColor(DEMON_LIT);
        g.fill(lump(-size * 0.275, -size * 0.72, size * 0.52, size * 0.3, 3));
        g.setColor(ParticleArt.mix(DEMON_LIT, doom, 0.18));
        g.fill(lump(-size * 0.31, -size * 0.78, size * 0.2, size * 0.1, 5));
        g.setClip(clip);
        g.clip(jaw);
        g.setColor(ParticleArt.mix(DEMON_LIT, doom, 0.4));
        g.fill(outsideOf(jaw, size * 0.02, size * 0.06));
        g.setColor(DEMON_SHADE);
        g.fill(lump(size * 0.25, gap + size * 0.3, size * 0.48, size * 0.24, 7));
        g.setClip(clip);
        g.clip(upper);
        g.setColor(TowerLifeArt.faded(DEMON_SHADE, 0.7));
        g.fill(lump(size * 0.425, -size * 0.02, size * 0.3, size * 0.2, 9));
        g.setClip(clip);
        for (int side = -1; side <= 1; side += 2) {
            TowerLifeArt.glow(g, side * size * 0.19, -size * 0.27, size * eyes.glow, doom, eyes.bright);
        }
        g.setColor(ParticleArt.mix(DEMON_EYE, Color.WHITE, eyes.white));
        g.fill(unit.createTransformedShape(DoomHeadShapes.EYES));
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

    /** {@code shape} less itself moved by {@code dx, dy}: the plane of it on the side away from the move. */
    private static Shape outsideOf(Shape shape, double dx, double dy) {
        Area rest = new Area(shape);
        rest.subtract(new Area(AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(shape)));
        return rest;
    }

    /** An uneven lump of paint round {@code x, y}, {@code k} choosing its unevenness. */
    private static Shape lump(double x, double y, double rx, double ry, int k) {
        Path2D.Double path = new Path2D.Double();
        int n = 24;
        for (int i = 0; i <= n; i++) {
            double a = 2 * Math.PI * i / n;
            double l = 1 + 0.08 * (Math.sin(2 * a + k) + Math.sin(3 * a + 2 * k));
            double px = x + rx * l * Math.cos(a);
            double py = y + ry * l * Math.sin(a);
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }
}
