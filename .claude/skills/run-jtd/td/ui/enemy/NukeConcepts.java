package td.ui.enemy;

import td.ui.being.*;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.geom.Path2D;
import java.awt.Composite;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

import java.util.ArrayList;

import java.util.List;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's Nuke: a mushroom of a few masses rising and leaning with the wind, and its flash
 * as light falling off from the blast instead of a whiteout over the board. Lab code.
 */
final class NukeConcepts {

    static final Color HAZARD = new Color(0xc8f04a);
    static final Color HOT = new Color(0xfff0c0);

    private NukeConcepts() {
    }

    /** One rolled puff of the cloud: where, how big, how high in the cloud (0 its foot, 1 its crown). */
    private record Puff(double x, double y, double r, double height) {
    }

    /**
     * The mushroom at {@code f} (0 to 1) of its life. A white bloom becomes the fireball; it rises on a
     * stem of stacked puffs over a white-hot pillar into a cap of a dozen large rolled puffs, each in three flat tones
     * (a lit crescent, its body, a shadowed underside), fire glowing in the gaps between them; a wide thin disc rings
     * it half way up while it rises; a mound of fire rolls out at its foot almost to the blast's edge, dark puffs before
     * it. It stays warm, gold on top and red beneath, and dies to a dull red.
     */
    static void mushroom(Graphics2D g, double f, double cx, double cy, double cell, SceneLight light) {
        // the blast's edge in cells: a stand-in for the Nuke's own, which the game reads from the shell
        double edge = 3.35;
        double o = ImpactConcepts.out(f);
        double fade = f < 0.8 ? 1 : 1 - (f - 0.8) / 0.2;
        double cool = Math.clamp((f - 0.22) / 0.55, 0, 1);
        double heat = 1 - Math.clamp(f / 0.2, 0, 1);
        double rise = ImpactConcepts.out(Math.clamp((f - 0.02) / 0.42, 0, 1));
        double up = BeingPainter.LIFT * cell;
        double lean = 0.22 * o * cell;
        double capH = (0.35 + 3.1 * rise) * up;
        double capW = (0.24 + 0.8 * rise) * cell;
        double capT = capW * (0.75 - 0.15 * rise);
        double ccx = cx + lean;
        double ccy = cy - capH;
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, fade)));
        // the ground: scorched, the shock running out, the heat under it, the glow round the cloud
        EffectConcepts.scorch(g, cx, cy, 0.9 * edge * cell * Math.min(1, f * 3), new Color(0x1c1a14), 0.7);
        EffectConcepts.ring(g, cx, cy, cell * (0.3 + (edge - 0.3) * o), Color.WHITE, 0.9 * (1 - o));
        EffectConcepts.glow(g, cx, cy, cell * edge * (0.5 + 0.5 * o), EffectConcepts.FIRE_DEEP, 0.45 * (1 - cool));
        EffectConcepts.glow(g, ccx, ccy, capW * 2.4, EffectConcepts.FIRE, 0.5 * (1 - cool * 0.8));
        if (f < 0.14) {
            EffectConcepts.glow(g, cx, cy - capH, cell * 1.1, Color.WHITE, 0.95 * (1 - f / 0.14));
        }
        // debris and speed streaks thrown out in the first moments
        if (f < 0.3) {
            double k = f / 0.3;
            g.setStroke(new java.awt.BasicStroke((float) Math.max(1, 0.03 * cell), java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * (1.05 + 0.9 * ((i * 0.618) % 1));
                double d0 = (0.4 + 1.8 * k) * cell * (0.8 + 0.4 * ((i * 0.37) % 1));
                double d1 = d0 + 0.35 * cell * (1 - k);
                double sx = Math.cos(a);
                double sy = Math.sin(a) * 0.75;
                g.setColor(alpha(EffectConcepts.FIRE_CORE, 0.8 * (1 - k)));
                g.draw(new java.awt.geom.Line2D.Double(ccx + sx * d0, ccy + sy * d0, ccx + sx * d1, ccy + sy * d1));
                if (i % 3 == 0) {
                    g.setColor(alpha(new Color(0x3a2a24), 0.9 * (1 - k)));
                    double r = 0.03 * cell;
                    g.fill(new Ellipse2D.Double(ccx + sx * d1 * 1.1 - r, ccy + sy * d1 * 1.1 + k * k * up - r, r * 2, r * 2));
                }
            }
        }
        // the mound at its foot: fire rolling out
        double surge = (0.15 + 0.7 * o) * edge * cell;
        double lobe = (0.14 + 0.2 * o) * cell * (1 - 0.35 * cool);
        Color groundOuter = mix(EffectConcepts.FIRE_DEEP, new Color(0x4a2420), cool);
        Color groundMid = mix(EffectConcepts.FIRE, new Color(0x8a3020), cool);
        // the mound is what lies widest on the board, so it goes well before the cap does
        double ground = Math.clamp(1 - (f - 0.4) / 0.3, 0, 1);
        if (f > 0.04) {
            Path2D.Double mound = surgeRing(cx, cy, surge, lobe, 1, f * 40);
            mound.append(new Ellipse2D.Double(cx - surge, cy - surge * 0.55 - lobe * 0.4, surge * 2, surge * 1.1), false);
            fill(g, mound, groundOuter, 0.9 * ground);
            Path2D.Double inner = surgeRing(cx, cy - lobe * 0.3, surge * 0.62, lobe * 0.8, 1, f * 40 + 2);
            inner.append(new Ellipse2D.Double(cx - surge * 0.62, cy - surge * 0.34 - lobe * 0.6, surge * 1.24, surge * 0.68),
                    false);
            fill(g, inner, groundMid, 0.92 * ground);
            fill(g, new Ellipse2D.Double(cx - surge * 0.3, cy - surge * 0.18 - lobe * 0.7, surge * 0.6, surge * 0.36),
                    EffectConcepts.FIRE_HOT, 0.9 * (1 - cool) * ground);
        }
        // the pillar: a white-hot streak rising from the ground while the stem forms
        double pillar = Math.clamp(1 - Math.abs(f - 0.2) / 0.2, 0, 1);
        if (pillar > 0) {
            Path2D.Double streak = new Path2D.Double();
            tongue(streak, cx, cy, cx + lean * 0.3, cy - capH * 0.7, 0.07 * cell);
            fill(g, streak, EffectConcepts.FIRE_CORE, 0.9 * pillar);
            EffectConcepts.glow(g, cx, cy - capH * 0.2, 0.5 * cell, Color.WHITE, 0.5 * pillar);
        }
        // the stem: a column of flame in layers, from a wide foot to a narrow neck, flaring into the cap in two big puffs
        List<Puff> puffs = new ArrayList<>();
        if (rise > 0.12) {
            double foot = (0.2 + 0.14 * o) * cell;
            double neck = (0.09 + 0.05 * o) * cell;
            double top = capW * 0.45;
            Color stemOuter = tone(0.05, cool, heat);
            fill(g, stem(cx, cy, lean, capH - capT * 0.2, foot, neck, top), shade(stemOuter), 1);
            fill(g, stem(cx - neck * 0.15, cy - foot * 0.1, lean, capH - capT * 0.25, foot * 0.62, neck * 0.62, top * 0.6),
                    stemOuter, 1);
            fill(g, stem(cx - neck * 0.25, cy - foot * 0.2, lean, capH - capT * 0.3, foot * 0.25, neck * 0.3, top * 0.3),
                    EffectConcepts.FIRE_HOT, 1 - cool * 0.7);
            for (int side = -1; side <= 1; side += 2) {
                puffs.add(new Puff(ccx + side * capW * 0.22, ccy + capT * 0.62, capW * 0.3, 0.08));
            }
        }
        // the cap: the fire inside it first, so it glows through the gaps between the puffs
        fill(g, new Ellipse2D.Double(ccx - capW * 0.8, ccy - capT * 0.7, capW * 1.6, capT * 1.4), EffectConcepts.FIRE_HOT,
                0.95 * (1 - cool * 0.85));
        fill(g, new Ellipse2D.Double(ccx - capW * 0.45, ccy - capT * 0.4, capW * 0.9, capT * 0.75), EffectConcepts.FIRE_CORE,
                0.9 * Math.max(0, 1 - cool * 1.4));
        double[] vary = {1, 0.82, 1.12, 0.9, 1.05, 0.86, 1.15};
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.25;
            puffs.add(new Puff(ccx + Math.cos(a) * capW * 0.72, ccy + capT * 0.28 + Math.sin(a) * capT * 0.26,
                    capW * 0.34 * vary[i], 0.15));
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 2 / 4 + 0.6;
            puffs.add(new Puff(ccx + Math.cos(a) * capW * 0.42, ccy - capT * 0.18 + Math.sin(a) * capT * 0.2,
                    capW * 0.4 * vary[i + 2], 0.5));
        }
        puffs.add(new Puff(ccx - capW * 0.22, ccy - capT * 0.55, capW * 0.38, 0.82));
        puffs.add(new Puff(ccx + capW * 0.25, ccy - capT * 0.5, capW * 0.33, 0.8));
        puffs.add(new Puff(ccx, ccy - capT * 0.8, capW * 0.32, 1));
        // the disc: a wide thin ring half way up while it rises, its upper edge bright
        double disc = Math.clamp((rise - 0.45) / 0.25, 0, 1) * Math.clamp(1 - (f - 0.55) / 0.25, 0, 1);
        Ellipse2D.Double ring = new Ellipse2D.Double(cx + lean * 0.55 - capW * 1.55, cy - capH * 0.55 - capW * 0.16,
                capW * 3.1, capW * 0.32);
        Color pale = new Color(0xffd890);
        // the back half of the disc behind the cloud
        Shape back = new java.awt.geom.Area(ring);
        ((java.awt.geom.Area) back).intersect(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(ring.x, ring.y,
                ring.width, ring.height / 2)));
        fill(g, back, mix(pale, EffectConcepts.FIRE, 0.4), 0.55 * disc);
        // back to front: what is higher on screen is further back
        puffs.sort(java.util.Comparator.comparingDouble(Puff::y));
        for (Puff p : puffs) {
            Color body = tone(p.height(), cool, heat);
            Color lit = p.height() > 0.6 ? EffectConcepts.FIRE_CORE : EffectConcepts.FIRE_HOT;
            puff(g, p, body, shade(body), mix(body, lit, 0.6));
        }
        // the front half of the disc
        Shape front = new java.awt.geom.Area(ring);
        ((java.awt.geom.Area) front).subtract(new java.awt.geom.Area(back));
        fill(g, front, mix(pale, EffectConcepts.FIRE, 0.25), 0.8 * disc);
        g.setStroke(new java.awt.BasicStroke((float) Math.max(1, 0.02 * cell)));
        g.setColor(alpha(pale, 0.9 * disc));
        g.draw(new java.awt.geom.Arc2D.Double(ring.x, ring.y, ring.width, ring.height, 0, 180, java.awt.geom.Arc2D.OPEN));
        // a low dark silhouette before the mound, so it stands out against its own glow
        Path2D.Double before = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (0.15 + 0.7 * i / 8.0);
            double r = lobe * (1.1 + 0.5 * ((i * 0.53) % 1));
            before.append(new Ellipse2D.Double(cx + Math.cos(a) * surge * 0.9 - r * 1.4, cy + Math.sin(a) * surge * 0.5 - r * 0.7,
                    r * 2.8, r * 1.4), false);
        }
        fill(g, before, mix(groundOuter, new Color(0x1a1214), 0.5), 0.9 * ground);
        g.setComposite(was);
    }

    /** One puff in three flat tones: all of it in shadow, its body lit up and to the left, a dome of light on its top. */
    private static void puff(Graphics2D g, Puff p, Color body, Color shadow, Color light) {
        Ellipse2D.Double whole = new Ellipse2D.Double(p.x() - p.r(), p.y() - p.r() * 0.9, p.r() * 2, p.r() * 1.8);
        g.setColor(shadow);
        g.fill(whole);
        java.awt.geom.Area lit = new java.awt.geom.Area(whole);
        lit.intersect(new java.awt.geom.Area(new Ellipse2D.Double(p.x() - p.r() * 1.18, p.y() - p.r() * 1.2, p.r() * 2.1,
                p.r() * 1.85)));
        g.setColor(body);
        g.fill(lit);
        // the light on its top: a broad dome, not a thin edge
        java.awt.geom.Area crest = new java.awt.geom.Area(whole);
        crest.intersect(new java.awt.geom.Area(new Ellipse2D.Double(p.x() - p.r() * 1.05, p.y() - p.r() * 1.25, p.r() * 1.7,
                p.r() * 1.25)));
        g.setColor(light);
        g.fill(crest);
    }

    /** A puff's body: fire by its height (red beneath, gold on top), white in the first bloom, dull red as it cools. */
    private static Color tone(double height, double cool, double heat) {
        Color fire = height < 0.4 ? mix(EffectConcepts.FIRE_DEEP, EffectConcepts.FIRE, height / 0.4)
                : mix(EffectConcepts.FIRE, EffectConcepts.FIRE_HOT, Math.min(1, (height - 0.4) / 0.5));
        fire = mix(fire, EffectConcepts.FIRE_CORE, heat * 0.85);
        Color dull = mix(new Color(0x6a2420), new Color(0xa0502a), height);
        return mix(fire, dull, cool);
    }

    /** A puff's shadowed underside: deep red. */
    private static Color shade(Color body) {
        return mix(body, new Color(0x5a1418), 0.45);
    }

    private static void fill(Graphics2D g, Shape shape, Color c, double a) {
        if (a <= 0.01) {
            return;
        }
        g.setColor(alpha(c, a));
        g.fill(shape);
    }

    /** A cluster of rolled lobes round an ellipse, one shape: the outline of a layer of the cap. */
    private static Path2D.Double cap(double x, double y, double w, double t, double flicker, double bulge) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        p.append(new Ellipse2D.Double(x - w * 0.86, y - t * 0.8, w * 1.72, t * 1.55), false);
        int n = 11;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * (0.05 + 1.9 * i / (n - 1)) + Math.PI * 0.95;
            double lx = x + Math.cos(a) * w * 0.8;
            double ly = y + Math.sin(a) * t * 0.72;
            double r = w * (0.2 + 0.05 * Math.sin(flicker * 0.3 + i * 1.9)) * bulge;
            // the underside rolls in, flatter and smaller
            if (Math.sin(a) > 0.3) {
                r *= 0.75;
            }
            p.append(new Ellipse2D.Double(lx - r, ly - r * 0.85, r * 2, r * 1.7), false);
        }
        return p;
    }

    /** The stem: a tongue from a wide foot to a narrow neck, flaring into the cap. */
    private static Path2D.Double stem(double cx, double cy, double lean, double height, double foot, double neck, double top) {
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
    private static Path2D.Double surgeRing(double cx, double cy, double radius, double lobe, double share, double flicker) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        int n = 28;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.1;
            double r = lobe * share * (0.8 + 0.3 * Math.sin(flicker * 0.2 + i * 2.3));
            double x = cx + Math.cos(a) * radius;
            double y = cy + Math.sin(a) * radius * 0.55;
            p.append(new Ellipse2D.Double(x - r * 1.3, y - r * 1.1, r * 2.6, r * 1.6), false);
        }
        return p;
    }

    /** A flame tongue from a base to its tip, as the Scorcher's. */
    private static void tongue(Path2D.Double p, double bx, double by, double tx, double ty, double w) {
        double nx = -(ty - by);
        double ny = tx - bx;
        double len = Math.hypot(nx, ny);
        nx = nx / len * w;
        ny = ny / len * w;
        p.moveTo(bx + nx, by + ny);
        p.quadTo((bx + tx) / 2 + nx * 0.8, (by + ty) / 2 + ny * 0.8, tx, ty);
        p.quadTo((bx + tx) / 2 - nx * 0.8, (by + ty) / 2 - ny * 0.8, bx - nx, by - ny);
        p.closePath();
    }

    /** A strip of board with walkers and towers on it, as it looks while a Nuke goes off at ({@code bx}, {@code by}). */
    static void board(Graphics2D g, int x, int y, int w, int h, double cell, SceneLight light, double bx, double by,
            boolean today, double strength) {
        EffectConceptSheets.floor(g, x, y, w, h, EffectConceptSheets.IRON);
        double lane = y + h * 0.45;
        g.setColor(mix(EffectConceptSheets.IRON.floor(), Color.WHITE, 0.06));
        g.fillRect(x, (int) (lane - cell * 0.42), w, (int) (cell * 0.84));
        Being walker = EnemyBeings.of(EnemyLook.CIRCLE).drawn(BeingPose.standing(RankLook.GRUNT).withGait(0.2));
        double radius = EffectConceptSheets.WALKER * cell;
        int n = 9;
        double[][] enemies = new double[n][];
        for (int i = 0; i < n; i++) {
            enemies[i] = new double[] {x + 40 + i * (w - 80) / (double) (n - 1), lane + (i % 2) * 6};
        }
        double[][] towers = {{x + 90, y + h * 0.82}, {x + w * 0.38, y + h * 0.84}, {x + w * 0.7, y + h * 0.82},
                {x + w - 80, y + h * 0.84}};
        TowerConcepts.Pose pose = TowerConcepts.Pose.at(2).aiming(Math.toRadians(-90));
        Being[] designs = {TowerConcepts.sniper(pose), TowerConcepts.burst(pose), TowerConcepts.obelisk(pose),
                TowerConcepts.mortar(pose)};
        if (!today && strength > 0) {
            // a shadow thrown away from the blast by everything standing
            for (double[] p : enemies) {
                shadowAway(g, p[0], p[1], bx, by, cell * 0.5, strength);
            }
            for (double[] p : towers) {
                shadowAway(g, p[0], p[1], bx, by, cell * 0.9, strength);
            }
        }
        for (int i = 0; i < towers.length; i++) {
            AffineTransform before = g.getTransform();
            g.translate(towers[i][0], towers[i][1]);
            BeingPainter.paint(g, designs[i], 0, cell, light, 11 + i);
            g.setTransform(before);
        }
        for (double[] p : enemies) {
            AffineTransform before = g.getTransform();
            g.translate(p[0], p[1]);
            BeingPainter.paint(g, walker, Math.PI, radius, light, 77);
            if (!today && strength > 0) {
                Shape outline = BeingPainter.contour(walker, Math.PI, radius, 77);
                double d = Math.hypot(p[0] - bx, p[1] - by);
                double lit = strength * Math.max(0.25, 1 - d / (w * 0.7));
                double toward = Math.atan2(by - p[1], bx - p[0]);
                java.awt.Shape clip = g.getClip();
                g.clip(outline);
                g.translate(-Math.cos(toward) * 0.08 * cell, -Math.sin(toward) * 0.08 * cell);
                java.awt.geom.Area rim = new java.awt.geom.Area(outline);
                g.translate(Math.cos(toward) * 0.08 * cell, Math.sin(toward) * 0.08 * cell);
                java.awt.geom.Area inner = new java.awt.geom.Area(outline);
                inner.transform(AffineTransform.getTranslateInstance(-Math.cos(toward) * 0.07 * cell,
                        -Math.sin(toward) * 0.07 * cell));
                rim.subtract(inner);
                g.setColor(alpha(HOT, 0.9 * lit));
                g.fill(rim);
                g.setClip(clip);
            }
            g.setTransform(before);
        }
        if (today) {
            g.setColor(alpha(new Color(0xfffdf0), 0.88 * strength));
            g.fillRect(x, y, w, h);
            EffectConcepts.glow(g, bx, by, Math.max(w, h) * 0.6, Color.WHITE, 0.6 * strength);
            for (double[] p : enemies) {
                AffineTransform before = g.getTransform();
                g.translate(p[0], p[1]);
                g.setColor(alpha(new Color(0x202020), 0.85 * strength));
                g.fill(BeingPainter.contour(walker, Math.PI, radius, 77));
                g.setTransform(before);
            }
        } else if (strength > 0) {
            // light falling off from the blast: white-hot a few cells round it, a gentle brightening at most a quarter
            float far = (float) Math.min(1, w * 0.9 / Math.max(1, cell));
            g.setPaint(new RadialGradientPaint(new Point2D.Double(bx, by), (float) (w * 0.9), new float[] {0f, 0.08f, 0.3f, 1f},
                    new Color[] {alpha(Color.WHITE, 0.85 * strength), alpha(HOT, 0.55 * strength), alpha(HOT, 0.22 * strength),
                            alpha(HOT, 0.08 * strength)}));
            g.fillRect(x, y, w, h);
            EffectConcepts.paint(g, bx, by, cell, light, 3, strength, wk -> EffectConcepts.flash(wk, 0, 0, 0.3, 0.9, HOT));
        }
        g.setStroke(new BasicStroke(1f));
    }

    private static void shadowAway(Graphics2D g, double x, double y, double bx, double by, double size, double strength) {
        double away = Math.atan2(y - by, x - bx);
        double len = size * 1.8;
        AffineTransform before = g.getTransform();
        g.translate(x, y);
        g.rotate(away);
        g.setColor(alpha(new Color(0x0a0c14), 0.45 * strength));
        g.fill(new Ellipse2D.Double(0, -size * 0.32, len, size * 0.64));
        g.setTransform(before);
    }

    /** The board's brightening over time at each speed: today's whiteout and the softened light. */
    static void chart(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0x1a1c20));
        g.fillRect(x, y, w, h);
        double seconds = 1.5;
        String[] speeds = {"normal (20 ticks/s)", "fast (x3.3)", "super-fast (x16.7)"};
        double[] factor = {1, 50.0 / 15, 50.0 / 3};
        Color[] tones = {new Color(0xe0e0e0), new Color(0xffb060), new Color(0xff5a4a)};
        int ch = (h - 40) / 2;
        EffectConceptSheets.label(g, "Today: 88% white over the whole board for 0.3 s of game time; three Nukes in a row", x + 8,
                y + 14);
        EffectConceptSheets.label(g, "Proposed: at most a quarter, eased over 0.6 s of wall time, one a second however many Nukes; the same curve at every speed",
                x + 8, y + 26 + ch);
        for (int panel = 0; panel < 2; panel++) {
            int top = y + 18 + panel * (ch + 12);
            int base = top + ch - 4;
            g.setColor(new Color(0x34363c));
            g.drawLine(x + 8, base, x + w - 8, base);
            g.drawLine(x + 8, top + 8, x + 8, base);
            for (int s = 0; s < speeds.length; s++) {
                g.setColor(tones[s]);
                java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
                for (int px = 0; px <= w - 16; px++) {
                    double t = px / (double) (w - 16) * seconds;
                    double v;
                    if (panel == 0) {
                        double length = 0.3 / factor[s];
                        double gap = 0.45 / factor[s];
                        v = 0;
                        for (int k = 0; k < 3; k++) {
                            double t0 = 0.1 + k * gap;
                            if (t >= t0 && t < t0 + length) {
                                v = 0.88 * (1 - (t - t0) / length);
                            }
                        }
                    } else {
                        double t0 = 0.1;
                        double d = (t - t0) / 0.6;
                        v = d < 0 || d > 1 ? 0 : 0.25 * Math.sin(Math.PI * d);
                    }
                    double py = base - v * (ch - 14);
                    if (px == 0) {
                        path.moveTo(x + 8 + px, py);
                    } else {
                        path.lineTo(x + 8 + px, py);
                    }
                }
                g.setStroke(new BasicStroke(1.4f));
                g.draw(path);
                if (panel == 0) {
                    g.drawString(speeds[s], x + w - 150, top + 22 + s * 13);
                }
            }
        }
        g.setStroke(new BasicStroke(1f));
    }
}
