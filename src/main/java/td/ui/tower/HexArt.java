package td.ui.tower;

import td.ui.enemy.EnemySprites;
import td.ui.paint.Stamps;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EffigyDollDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.HexGlyph;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Paints what the Hexer's hexes show on the enemies that carry them: each hex's aura, and the Doom's bite. */
final class HexArt {

    private static final Color FLARE_EDGE = new Color(0xffdce8);
    /** The head's slit eyes, and as they flare at the bite. */
    private static final Color DEMON_EYE = new Color(0xebc8ff);
    private static final Color EYE_FLARING = new Color(0xf5e4ff);
    /** How far into the snap's flash its eyes flare. */
    private static final double EYES_FLARE = 0.3;
    /** The head's three flat tones, of the hex's dark: lighter, it is lost in the Hexer's own violet. */
    private static final Color FLAT_BODY = new Color(0x1d0e2e);
    private static final Color FLAT_LIT = new Color(0x5a3290);
    private static final Color FLAT_SHADE = new Color(0x0b0513);
    private static final Color JAW_LIT = new Color(0x9a5ad0);
    /** How deep the jaw's lit edge is, in the head's sizes. */
    private static final double JAW_EDGE = 0.09;
    /** The Effigy's doll: its sacking's tones; its size from its middle, how high it hovers and its veil, in cells. */
    private static final Color DOLL_BASE = new Color(0x6e5880);
    private static final Color DOLL_LIT = new Color(0xa18cb8);
    private static final Color DOLL_PIN = new Color(0xc8c8d0);
    private static final int DOLL_STITCHES = 4;
    /** Each pin from where it is in the doll to its head, in the doll's sizes. */
    private static final double[][] DOLL_PINS = {{-0.1, -0.7, -0.5, -1.05}, {0.12, -0.55, 0.55, -0.95}};
    private static final double DOLL_SIZE = 0.24;
    private static final double DOLL_LIFT = 0.55;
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
    /** How far under its place a head starts as it rises out of the rim, in body radii. */
    private static final double RISES_FROM = 0.5;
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

    /** One kept picture of the head: its size step, how far its jaw hangs in parts of its size, its eyes flaring. */
    private record HeadLook(int sizeStep, int gapParts, boolean flaring) {
    }

    /** One kept picture of the doll, at a cell's size. */
    private record DollLook(int scale) {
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
     * An Effigy's doll: a small cloth figure hovering by its enemy's shoulder, clear of the crowd's row, lit along its
     * upper left, sewn up its front in gold, two gold-headed pins in its head. It is still: it lasts, among the enemies.
     */
    static void doll(Graphics2D g2, EffigyDollDraw doll) {
        double cell = doll.scale();
        if (doll.alpha() <= 0.01) {
            return;
        }
        Composite composite = g2.getComposite();
        if (doll.alpha() < 1) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, doll.alpha()));
        }
        double size = cell * DOLL_SIZE;
        Stamps.paint(g2, new DollLook(doll.scale()), doll.x(), (float) (doll.y() - cell * DOLL_LIFT), size * 1.1,
                g -> dollCut(g, size));
        g2.setComposite(composite);
    }

    private static void dollCut(Graphics2D g, double size) {
        Area figure = new Area(new Ellipse2D.Double(-0.4 * size, -0.98 * size, 0.8 * size, 0.8 * size));
        figure.add(new Area(new RoundRectangle2D.Double(-0.3 * size, -0.3 * size, 0.6 * size, 1.25 * size, 0.3 * size,
                0.3 * size)));
        for (int side = -1; side <= 1; side += 2) {
            AffineTransform arm = AffineTransform.getTranslateInstance(side * 0.3 * size, -0.12 * size);
            arm.rotate(side * -0.6);
            figure.add(new Area(arm.createTransformedShape(new RoundRectangle2D.Double(-0.1 * size, 0, 0.2 * size,
                    0.55 * size, 0.2 * size, 0.2 * size))));
        }
        g.setColor(DOLL_BASE);
        g.fill(figure);
        Area lit = new Area(figure);
        lit.subtract(figure.createTransformedArea(AffineTransform.getTranslateInstance(size * 0.12, size * 0.1)));
        g.setColor(DOLL_LIT);
        g.fill(lit);
        Color gold = SpellArt.hexColor(HexGlyph.EFFIGY);
        g.setColor(gold);
        g.setStroke(new BasicStroke((float) (size * 0.08), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.draw(new Line2D.Double(0, -0.2 * size, 0, 0.85 * size));
        for (int i = 0; i < DOLL_STITCHES; i++) {
            double y = -0.05 * size + i * size * 0.25;
            g.draw(new Line2D.Double(-size * 0.1, y, size * 0.1, y));
        }
        // Pins: it suffers what is done round it.
        for (double[] pin : DOLL_PINS) {
            g.setColor(DOLL_PIN);
            g.setStroke(new BasicStroke((float) (size * 0.07)));
            g.draw(new Line2D.Double(pin[0] * size, pin[1] * size, pin[2] * size, pin[3] * size));
            g.setColor(gold);
            g.fill(new Ellipse2D.Double((pin[2] - 0.11) * size, (pin[3] - 0.11) * size, 0.22 * size, 0.22 * size));
        }
    }

    /**
     * A Doom's bite: a demon's head cut flat, rising out of the rim round its enemy, its jaw opening as it comes so that
     * the enemy stands in its mouth, snapping shut over the body as the Doom pays out, its eyes flaring and a short
     * burst of light behind it, then fading; a quick bite only shows the shut head fading. A stronger Doom shows in a
     * bigger burst, hardly in its size.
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
        double rise = head.quick() ? 1 : Math.min(1, p / (bite - 0.1));
        double ease = 1 - Math.pow(1 - rise, 3);
        double full = Math.min(Math.max(box.getWidth(), r * 1.7) * (1 + 0.12 * level),
                HEAD_TALLEST * box.getHeight() / HEAD_HEIGHT);
        int sizeStep = (int) Math.round(Math.log(full * (0.55 + 0.45 * ease)) / Math.log(SIZE_STEP));
        double size = Math.pow(SIZE_STEP, sizeStep);
        double open = head.quick() ? 0 : Math.round(jawOpen(p, bite) * (JAW_STEPS - 1)) / (double) (JAW_STEPS - 1);
        int gapParts = (int) Math.round((box.getHeight() + r * 0.4) * open / size * GAP_PARTS);
        double gap = size * gapParts / GAP_PARTS;
        double cx = body.x();
        double meet = box.getCenterY();
        double cy = meet + (1 - ease) * r * RISES_FROM;
        double upper = cy - gap / 2;
        Color doom = SpellArt.hexColor(HexGlyph.DOOM);
        double burst = head.quick() ? Math.max(0, 1 - p / 0.3)
                : p >= bite - 0.02 && p < bite + 0.1 ? 1 - (p - bite + 0.02) / 0.12 : 0;
        if (burst > 0) {
            TowerLifeArt.glow(g2, cx, meet, r * (1.1 + 0.9 * level) * (1.25 - 0.25 * burst), doom,
                    (0.4 + 0.45 * level) * burst * fade);
        }
        boolean flaring = burst > EYES_FLARE;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, fade)));
        Stamps.paint(g2, new HeadLook(sizeStep, gapParts, flaring), (float) cx, (float) upper, -HEAD_REACH_SIDE * size,
                -HEAD_REACH_UP * size, HEAD_REACH_SIDE * size, gap + HEAD_REACH_DOWN * size,
                g -> flatHead(g, size, gap, flaring));
        g2.setComposite(composite);
    }

    /**
     * The head cut flat, {@code size} across round the middle of its brow's edge, its jaw hanging {@code gap} below:
     * its masses in a body tone, lit along their upper left and shaded along their lower right, and its slit eyes in
     * the hex's pale light.
     */
    private static void flatHead(Graphics2D g, double size, double gap, boolean flaring) {
        AffineTransform unit = AffineTransform.getScaleInstance(size, size);
        AffineTransform hung = AffineTransform.getTranslateInstance(0, gap);
        hung.scale(size, size);
        for (Area mass : List.of(new Area(unit.createTransformedShape(DoomHeadShapes.BROW)),
                new Area(unit.createTransformedShape(DoomHeadShapes.HORN_LEFT)),
                new Area(unit.createTransformedShape(DoomHeadShapes.HORN_RIGHT)),
                new Area(hung.createTransformedShape(DoomHeadShapes.JAW)))) {
            g.setColor(FLAT_BODY);
            g.fill(mass);
            Area shade = new Area(mass);
            shade.subtract(mass.createTransformedArea(AffineTransform.getTranslateInstance(-size * 0.06, -size * 0.07)));
            g.setColor(FLAT_SHADE);
            g.fill(shade);
            Area lit = new Area(mass);
            lit.subtract(mass.createTransformedArea(AffineTransform.getTranslateInstance(size * 0.07, size * 0.08)));
            g.setColor(FLAT_LIT);
            g.fill(lit);
        }
        // The jaw's upper edge lit in the hex's colour: without it the shut jaw is lost on the body, and the brow and
        // horns read as a hat.
        Area jaw = new Area(hung.createTransformedShape(DoomHeadShapes.JAW));
        Area edge = new Area(jaw);
        edge.subtract(jaw.createTransformedArea(AffineTransform.getTranslateInstance(0, size * JAW_EDGE)));
        g.setColor(JAW_LIT);
        g.fill(edge);
        g.setColor(flaring ? EYE_FLARING : DEMON_EYE);
        g.fill(unit.createTransformedShape(DoomHeadShapes.EYES));
    }

    /** How far the head's jaw is open at {@code p}: opening as it rises, wide just before the bite, shut at it. */
    private static double jawOpen(double p, double bite) {
        if (p < 0.4) {
            return p / 0.4 * 0.3;
        }
        if (p < bite - 0.1) {
            return 0.3 + (p - 0.4) / (bite - 0.5) * 0.7;
        }
        return p < bite ? (bite - p) / 0.1 : 0;
    }
}
