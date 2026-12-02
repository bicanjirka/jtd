package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * A Nuke going off: a mushroom of fire drawn as a flame is, in flat layers from a deep red foot to a white-hot core. A
 * white bloom becomes the fireball; it rises on a stem of flame into a cap of large rolled puffs, each in three flat
 * tones, fire glowing in the gaps; a thin disc rings it while it rises; a mound of fire rolls out at its foot almost to
 * the blast's edge. It stays warm, gold on top and red beneath, and dies to a dull red.
 * <p>
 * What stands and what lies are each kept whole, one picture per step of its growth, walked in steps finer while it
 * grows fast; only its fade is set each frame, so a Nuke costs two placed pictures.
 */
final class NukeBlastArt {

    /** How many pictures the mushroom walks over its life, past the first. */
    static final int GROWTH_STEPS = 12;
    /** How much finer the early steps are than the late: the bloom and the rise change fastest. */
    private static final double EARLY_STEPS = 1.5;
    private static final int EDGE_STEPS_PER_CELL = 8;
    /** The cap's puffs round its rim and the size of each against the next, so the rim never reads as a ring. */
    private static final int RIM_PUFFS = 7;
    private static final int CROWN_PUFFS = 4;
    private static final double[] PUFF_SIZES = {1, 0.82, 1.12, 0.9, 1.05, 0.86, 1.15};
    private static final int DEBRIS = 12;
    private static final int MOUND_LOBES = 28;
    private static final int FRONT_LOBES = 9;
    /** The shock's ring: a hairline over a faint halo, each a share of a cell wide and least so many device pixels. */
    private static final float RING_HALO = 0.06f;
    private static final float RING_HALO_LEAST = 2.5f;
    private static final float RING_HALO_ALPHA = 0.14f;
    private static final float RING_LINE = 0.014f;
    private static final float RING_LINE_ALPHA = 0.85f;

    /** What a kept picture of a Nuke holds: what stands over the board, or what lies on it. */
    private enum Layer {
        STANDING,
        LYING
    }

    private record Look(Layer layer, int step, int edgeSteps, int scale) {
    }

    /** One rolled puff of the cap: where, how big, how high in the cloud (0 its foot, 1 its crown). */
    private record Puff(double x, double y, double r, double height) {
    }

    /** The mushroom's measures at {@code f} of its life, round its ground point, in pixels. */
    private record Growth(double f, double out, double cool, double heat, double rise, double edge, double cell) {

        static Growth at(double f, double edge, double cell) {
            return new Growth(f, Easing.out(f), Easing.clamp01((f - 0.22) / 0.55), 1 - Easing.clamp01(f / 0.2),
                    Easing.out((f - 0.02) / 0.42), edge, cell);
        }

        double lean() {
            return 0.22 * this.out * this.cell;
        }

        double capHeight() {
            return (0.35 + 3.1 * this.rise) * BeingPainter.LIFT * this.cell;
        }

        double capWidth() {
            return (0.24 + 0.8 * this.rise) * this.cell;
        }

        double capThickness() {
            return this.capWidth() * (0.75 - 0.15 * this.rise);
        }

        double surge() {
            return (0.15 + 0.7 * this.out) * this.edge;
        }

        double lobe() {
            return (0.14 + 0.2 * this.out) * this.cell * (1 - 0.35 * this.cool);
        }

        /** How much of the mound still lies on the ground: what lies widest goes well before the cap does. */
        double ground() {
            return Easing.clamp01(1 - (this.f - 0.4) / 0.3);
        }

        double debris() {
            return this.f / 0.3;
        }
    }

    private NukeBlastArt() {
    }

    /** What a Nuke throws up: the kept picture of its mushroom and its glows at its growth's step. */
    static void paint(Graphics2D g2, BlastDraw b) {
        Growth growth = growthOf(b);
        Rectangle2D box = extent(growth);
        place(g2, b, new Look(Layer.STANDING, stepOf(b.progress()), edgeStepsOf(b), scaleOf(b)), box,
                g -> mushroom(g, growth));
    }

    /** What a Nuke lays on the ground, kept at its growth's step: its scorch, the heat under it and the shock running out. */
    static void ground(Graphics2D g2, BlastDraw b) {
        Growth growth = growthOf(b);
        double reach = growth.edge() + growth.cell() * 0.2;
        place(g2, b, new Look(Layer.LYING, stepOf(b.progress()), edgeStepsOf(b), scaleOf(b)),
                new Rectangle2D.Double(-reach, -reach, reach * 2, reach * 2), g -> lying(g, growth, scaleOf(b)));
    }

    private static void place(Graphics2D g2, BlastDraw b, Look look, Rectangle2D box, Consumer<Graphics2D> drawing) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeOf(b.progress())));
        Stamps.paint(g2, look, b.x(), b.y(), box.getMinX(), box.getMinY(), box.getMaxX(), box.getMaxY(), drawing);
        g2.setComposite(composite);
    }

    private static Growth growthOf(BlastDraw b) {
        return Growth.at(progressOf(stepOf(b.progress())), edgeStepsOf(b) * b.unit() / EDGE_STEPS_PER_CELL, b.unit());
    }

    private static int edgeStepsOf(BlastDraw b) {
        return Math.max(1, Math.round(b.edge() / b.unit() * EDGE_STEPS_PER_CELL));
    }

    private static int scaleOf(BlastDraw b) {
        return Math.max(1, Math.round(b.unit()));
    }

    /** The scorch, the shock's ring and the heat's glow, round the ground point at the origin. */
    private static void lying(Graphics2D g, Growth w, int scale) {
        double cell = w.cell();
        double edge = w.edge();
        softGlow(g, 0, 0, 0.9 * edge * Math.min(1, w.f() * 3), color(EffectLook.NUKE_SCORCH), 0.7);
        double ring = 1 - w.out();
        if (ring > 0.01) {
            float radius = (float) (cell * 0.3 + (edge - cell * 0.3) * w.out());
            double device = Math.max(1e-6, g.getTransform().getScaleX());
            Ellipse2D.Float circle = new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2);
            g.setStroke(new BasicStroke((float) Math.max(RING_HALO_LEAST / device, scale * RING_HALO)));
            g.setColor(alpha(Color.WHITE, 0.9 * ring * RING_HALO_ALPHA));
            g.draw(circle);
            g.setStroke(new BasicStroke((float) Math.max(1 / device, scale * RING_LINE)));
            g.setColor(alpha(Color.WHITE, 0.9 * ring * RING_LINE_ALPHA));
            g.draw(circle);
        }
        softGlow(g, 0, 0, edge * (0.5 + 0.5 * w.out()), color(EffectLook.NUKE_FIRE_DEEP), 0.45 * (1 - w.cool()));
    }

    /** The step of the mushroom's growth nearest {@code progress}. */
    static int stepOf(double progress) {
        return (int) Math.round(Math.pow(Easing.clamp01(progress), 1 / EARLY_STEPS) * GROWTH_STEPS);
    }

    /** The progress the picture of {@code step} is drawn at. */
    static double progressOf(int step) {
        return Math.pow((double) step / GROWTH_STEPS, EARLY_STEPS);
    }

    private static float fadeOf(double progress) {
        return (float) (progress < 0.8 ? 1 : Math.max(0, 1 - (progress - 0.8) / 0.2));
    }

    /** The box round the ground point the mushroom at {@code g} draws within. */
    private static Rectangle2D extent(Growth g) {
        double pad = g.cell() * 0.15;
        double debris = g.debris() < 1 ? (0.4 + 1.8 * g.debris()) * g.cell() * 1.2 + 0.4 * g.cell() : 0;
        double wide = Math.max(Math.max(g.surge() + g.lobe() * 2.2, g.capWidth() * 1.6), debris) + pad;
        double glow = g.capWidth() * 2.4;
        wide = Math.max(wide, glow + g.lean() + pad);
        double high = Math.max(Math.max(g.capHeight() + g.capThickness() + g.capWidth() * 0.6, g.capHeight() + debris * 0.8),
                g.capHeight() + Math.max(glow, g.f() < 0.14 ? g.cell() * 1.1 : 0)) + pad;
        double low = g.surge() * 0.6 + g.lobe() * 1.6 + pad;
        return new Rectangle2D.Double(-wide, -high, wide * 2 + g.lean(), high + low);
    }

    /** The mushroom at {@code g}, round its ground point at the origin, in flat layers back to front. */
    private static void mushroom(Graphics2D g, Growth w) {
        double cell = w.cell();
        double lean = w.lean();
        double capH = w.capHeight();
        double capW = w.capWidth();
        double capT = w.capThickness();
        double ccx = lean;
        double ccy = -capH;
        softGlow(g, ccx, ccy, capW * 2.4, color(EffectLook.NUKE_FIRE), 0.5 * (1 - w.cool() * 0.8));
        if (w.f() < 0.14) {
            softGlow(g, 0, ccy, cell * 1.1, Color.WHITE, 0.95 * (1 - w.f() / 0.14));
        }
        if (w.debris() < 1) {
            debris(g, w, ccx, ccy);
        }
        double surge = w.surge();
        double lobe = w.lobe();
        Color groundOuter = mix(color(EffectLook.NUKE_FIRE_DEEP), color(EffectLook.NUKE_MOUND_COOLED), w.cool());
        double ground = w.ground();
        if (w.f() > 0.04) {
            Path2D.Double mound = surgeRing(0, 0, surge, lobe, w.f() * 40);
            mound.append(new Ellipse2D.Double(-surge, -surge * 0.55 - lobe * 0.4, surge * 2, surge * 1.1), false);
            fill(g, mound, groundOuter, 0.9 * ground);
            Path2D.Double inner = surgeRing(0, -lobe * 0.3, surge * 0.62, lobe * 0.8, w.f() * 40 + 2);
            inner.append(new Ellipse2D.Double(-surge * 0.62, -surge * 0.34 - lobe * 0.6, surge * 1.24, surge * 0.68), false);
            fill(g, inner, mix(color(EffectLook.NUKE_FIRE), color(EffectLook.NUKE_MOUND_MID_COOLED), w.cool()),
                    0.92 * ground);
            fill(g, new Ellipse2D.Double(-surge * 0.3, -surge * 0.18 - lobe * 0.7, surge * 0.6, surge * 0.36),
                    color(EffectLook.NUKE_FIRE_HOT), 0.9 * (1 - w.cool()) * ground);
        }
        double pillar = Easing.clamp01(1 - Math.abs(w.f() - 0.2) / 0.2);
        if (pillar > 0) {
            fill(g, tongue(0, 0, lean * 0.3, -capH * 0.7, 0.07 * cell), color(EffectLook.NUKE_FIRE_CORE), 0.9 * pillar);
            softGlow(g, 0, -capH * 0.2, 0.5 * cell, Color.WHITE, 0.5 * pillar);
        }
        List<Puff> puffs = new ArrayList<>();
        if (w.rise() > 0.12) {
            stem(g, w, puffs);
        }
        fill(g, new Ellipse2D.Double(ccx - capW * 0.8, ccy - capT * 0.7, capW * 1.6, capT * 1.4),
                color(EffectLook.NUKE_FIRE_HOT), 0.95 * (1 - w.cool() * 0.85));
        fill(g, new Ellipse2D.Double(ccx - capW * 0.45, ccy - capT * 0.4, capW * 0.9, capT * 0.75),
                color(EffectLook.NUKE_FIRE_CORE), 0.9 * Math.max(0, 1 - w.cool() * 1.4));
        capPuffs(puffs, ccx, ccy, capW, capT);
        double disc = Easing.clamp01((w.rise() - 0.45) / 0.25) * Easing.clamp01(1 - (w.f() - 0.55) / 0.25);
        Ellipse2D.Double ring = new Ellipse2D.Double(lean * 0.55 - capW * 1.55, -capH * 0.55 - capW * 0.16, capW * 3.1,
                capW * 0.32);
        Color pale = color(EffectLook.NUKE_DISC);
        Area back = new Area(ring);
        back.intersect(new Area(new Rectangle2D.Double(ring.x, ring.y, ring.width, ring.height / 2)));
        fill(g, back, mix(pale, color(EffectLook.NUKE_FIRE), 0.4), 0.55 * disc);
        puffs.sort(Comparator.comparingDouble(Puff::y));
        for (Puff p : puffs) {
            Color body = tone(p.height(), w.cool(), w.heat());
            Color lit = color(p.height() > 0.6 ? EffectLook.NUKE_FIRE_CORE : EffectLook.NUKE_FIRE_HOT);
            puff(g, p, body, shade(body), mix(body, lit, 0.6));
        }
        if (disc > 0.01) {
            Area front = new Area(ring);
            front.subtract(back);
            fill(g, front, mix(pale, color(EffectLook.NUKE_FIRE), 0.25), 0.8 * disc);
            g.setStroke(new BasicStroke((float) Math.max(1 / g.getTransform().getScaleX(), 0.02 * cell)));
            g.setColor(alpha(pale, 0.9 * disc));
            g.draw(new Arc2D.Double(ring.x, ring.y, ring.width, ring.height, 0, 180, Arc2D.OPEN));
        }
        Path2D.Double before = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < FRONT_LOBES; i++) {
            double a = Math.PI * (0.15 + 0.7 * i / (FRONT_LOBES - 1.0));
            double r = lobe * (1.1 + 0.5 * ((i * 0.53) % 1));
            before.append(new Ellipse2D.Double(Math.cos(a) * surge * 0.9 - r * 1.4, Math.sin(a) * surge * 0.5 - r * 0.7,
                    r * 2.8, r * 1.4), false);
        }
        fill(g, before, mix(groundOuter, color(EffectLook.NUKE_MOUND_FRONT), 0.5), 0.9 * ground);
    }

    /** Speed streaks and dark bits thrown up and out in the first moments. */
    private static void debris(Graphics2D g, Growth w, double ccx, double ccy) {
        double k = w.debris();
        double cell = w.cell();
        double up = BeingPainter.LIFT * cell;
        g.setStroke(new BasicStroke((float) Math.max(1 / g.getTransform().getScaleX(), 0.03 * cell), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        for (int i = 0; i < DEBRIS; i++) {
            double a = Math.PI * (1.05 + 0.9 * ((i * 0.618) % 1));
            double d0 = (0.4 + 1.8 * k) * cell * (0.8 + 0.4 * ((i * 0.37) % 1));
            double d1 = d0 + 0.35 * cell * (1 - k);
            double sx = Math.cos(a);
            double sy = Math.sin(a) * 0.75;
            g.setColor(alpha(color(EffectLook.NUKE_FIRE_CORE), 0.8 * (1 - k)));
            g.draw(new Line2D.Double(ccx + sx * d0, ccy + sy * d0, ccx + sx * d1, ccy + sy * d1));
            if (i % 3 == 0) {
                g.setColor(alpha(color(EffectLook.NUKE_DEBRIS), 0.9 * (1 - k)));
                double r = 0.03 * cell;
                g.fill(new Ellipse2D.Double(ccx + sx * d1 * 1.1 - r, ccy + sy * d1 * 1.1 + k * k * up - r, r * 2, r * 2));
            }
        }
    }

    /** The stem: a column of flame in layers from a wide foot to a narrow neck, flaring into the cap in two puffs. */
    private static void stem(Graphics2D g, Growth w, List<Puff> puffs) {
        double cell = w.cell();
        double lean = w.lean();
        double capH = w.capHeight();
        double capW = w.capWidth();
        double capT = w.capThickness();
        double foot = (0.2 + 0.14 * w.out()) * cell;
        double neck = (0.09 + 0.05 * w.out()) * cell;
        double top = capW * 0.45;
        Color outer = tone(0.05, w.cool(), w.heat());
        fill(g, stem(0, 0, lean, capH - capT * 0.2, foot, neck, top), shade(outer), 1);
        fill(g, stem(-neck * 0.15, -foot * 0.1, lean, capH - capT * 0.25, foot * 0.62, neck * 0.62, top * 0.6), outer, 1);
        fill(g, stem(-neck * 0.25, -foot * 0.2, lean, capH - capT * 0.3, foot * 0.25, neck * 0.3, top * 0.3),
                color(EffectLook.NUKE_FIRE_HOT), 1 - w.cool() * 0.7);
        for (int side = -1; side <= 1; side += 2) {
            puffs.add(new Puff(lean + side * capW * 0.22, -capH + capT * 0.62, capW * 0.3, 0.08));
        }
    }

    /** The cap's puffs: a rim of seven, four over them, and a crown of three. */
    private static void capPuffs(List<Puff> puffs, double ccx, double ccy, double capW, double capT) {
        for (int i = 0; i < RIM_PUFFS; i++) {
            double a = i * Math.PI * 2 / RIM_PUFFS + 0.25;
            puffs.add(new Puff(ccx + Math.cos(a) * capW * 0.72, ccy + capT * 0.28 + Math.sin(a) * capT * 0.26,
                    capW * 0.34 * PUFF_SIZES[i], 0.15));
        }
        for (int i = 0; i < CROWN_PUFFS; i++) {
            double a = i * Math.PI * 2 / CROWN_PUFFS + 0.6;
            puffs.add(new Puff(ccx + Math.cos(a) * capW * 0.42, ccy - capT * 0.18 + Math.sin(a) * capT * 0.2,
                    capW * 0.4 * PUFF_SIZES[i + 2], 0.5));
        }
        puffs.add(new Puff(ccx - capW * 0.22, ccy - capT * 0.55, capW * 0.38, 0.82));
        puffs.add(new Puff(ccx + capW * 0.25, ccy - capT * 0.5, capW * 0.33, 0.8));
        puffs.add(new Puff(ccx, ccy - capT * 0.8, capW * 0.32, 1));
    }

    /** One puff in three flat tones: all of it in shadow, its body lit up and to the left, a dome of light on its top. */
    private static void puff(Graphics2D g, Puff p, Color body, Color shadow, Color light) {
        Ellipse2D.Double whole = new Ellipse2D.Double(p.x() - p.r(), p.y() - p.r() * 0.9, p.r() * 2, p.r() * 1.8);
        g.setColor(shadow);
        g.fill(whole);
        Area lit = new Area(whole);
        lit.intersect(new Area(new Ellipse2D.Double(p.x() - p.r() * 1.18, p.y() - p.r() * 1.2, p.r() * 2.1, p.r() * 1.85)));
        g.setColor(body);
        g.fill(lit);
        Area crest = new Area(whole);
        crest.intersect(new Area(new Ellipse2D.Double(p.x() - p.r() * 1.05, p.y() - p.r() * 1.25, p.r() * 1.7,
                p.r() * 1.25)));
        g.setColor(light);
        g.fill(crest);
    }

    /** A puff's body: fire by its height (red beneath, gold on top), white in the first bloom, dull red as it cools. */
    private static Color tone(double height, double cool, double heat) {
        Color fire = height < 0.4
                ? mix(color(EffectLook.NUKE_FIRE_DEEP), color(EffectLook.NUKE_FIRE), height / 0.4)
                : mix(color(EffectLook.NUKE_FIRE), color(EffectLook.NUKE_FIRE_HOT), Math.min(1, (height - 0.4) / 0.5));
        fire = mix(fire, color(EffectLook.NUKE_FIRE_CORE), heat * 0.85);
        Color dull = mix(color(EffectLook.NUKE_COOLED_FOOT), color(EffectLook.NUKE_COOLED_CROWN), height);
        return mix(fire, dull, cool);
    }

    /** A puff's shadowed underside: deep red. */
    private static Color shade(Color body) {
        return mix(body, color(EffectLook.NUKE_UNDERSIDE), 0.45);
    }

    /** The stem: a tongue from a wide foot to a narrow neck, flaring into the cap. */
    private static Path2D.Double stem(double cx, double cy, double lean, double height, double foot, double neck,
            double top) {
        double mx = cx + lean * 0.45;
        double my = cy - height * 0.5;
        double tx = cx + lean;
        double ty = cy - height;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx - foot, cy);
        p.curveTo(cx - foot * 0.45, cy - height * 0.12, mx - neck, my + height * 0.1, mx - neck, my);
        p.curveTo(mx - neck, my - height * 0.25, tx - top * 0.6, ty + height * 0.1, tx - top, ty);
        p.lineTo(tx + top, ty);
        p.curveTo(tx + top * 0.6, ty + height * 0.1, mx + neck, my - height * 0.25, mx + neck, my);
        p.curveTo(mx + neck, my + height * 0.1, cx + foot * 0.45, cy - height * 0.12, cx + foot, cy);
        p.quadTo(cx, cy + foot * 0.25, cx - foot, cy);
        p.closePath();
        return p;
    }

    /** A ring of low lobes on the ground round the blast, flattened by the board's angle. */
    private static Path2D.Double surgeRing(double cx, double cy, double radius, double lobe, double flicker) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < MOUND_LOBES; i++) {
            double a = i * Math.PI * 2 / MOUND_LOBES + 0.1;
            double r = lobe * (0.8 + 0.3 * Math.sin(flicker * 0.2 + i * 2.3));
            double x = cx + Math.cos(a) * radius;
            double y = cy + Math.sin(a) * radius * 0.55;
            p.append(new Ellipse2D.Double(x - r * 1.3, y - r * 1.1, r * 2.6, r * 1.6), false);
        }
        return p;
    }

    /** A flame tongue from a base to its tip. */
    private static Path2D.Double tongue(double bx, double by, double tx, double ty, double w) {
        double nx = -(ty - by);
        double ny = tx - bx;
        double len = Math.hypot(nx, ny);
        nx = nx / len * w;
        ny = ny / len * w;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(bx + nx, by + ny);
        p.quadTo((bx + tx) / 2 + nx * 0.8, (by + ty) / 2 + ny * 0.8, tx, ty);
        p.quadTo((bx + tx) / 2 - nx * 0.8, (by + ty) / 2 - ny * 0.8, bx - nx, by - ny);
        p.closePath();
        return p;
    }

    /** A soft glow drawn into the kept picture, brightest in its middle. */
    private static void softGlow(Graphics2D g, double x, double y, double r, Color c, double a) {
        if (r <= 0.5 || a <= 0.01) {
            return;
        }
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r, new float[] {0f, 0.4f, 1f},
                new Color[] {alpha(c, a), alpha(c, a * 0.45), alpha(c, 0)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    private static void fill(Graphics2D g, Shape shape, Color c, double a) {
        if (a > 0.01) {
            g.setColor(alpha(c, a));
            g.fill(shape);
        }
    }

    private static Color color(EffectLook look) {
        return EffectLooks.color(look);
    }

    private static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(255 * Easing.clamp01(a)));
    }

    private static Color mix(Color a, Color b, double t) {
        double s = Easing.clamp01(t);
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * s),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * s),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * s));
    }
}
