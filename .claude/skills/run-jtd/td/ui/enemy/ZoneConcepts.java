package td.ui.enemy;

import td.ui.being.*;
import td.ui.paint.SceneLight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's ground zones: every field keeps the board's rule (fainter in its middle, a
 * hairline at its soft edge) and what stands on it is painted. Lab code: {@code r} the zone's radius in cells.
 */
final class ZoneConcepts {

    /** Every zone the sheet draws. */
    enum Zone {
        BURNING("Burning ground", "Napalm: flames standing, lit like the board"),
        TAR("Tar", "a dark glossy pool, a slow bubble swelling and popping"),
        FROST("Frost ground", "Cryo: rime, a few ice shards standing, a low mist"),
        FALLOUT("Fallout", "Nuke: motes of the hazard colour rising slowly; no trefoil"),
        FLARE("Flare", "a flare stuck in the ground, burning, its pool of light"),
        HEALING("Healing ground", "Mender: threads of green light rising off it"),
        HASTE("Haste ground", "Runner: streaks of wind running along it"),
        WARD("Ward mine  (R34)", "Knight: a rune stone glowing slow, today's blue"),
        BLINDING("Blinding field  (R34)", "Juggernaut: a few big magenta-white glints over a quiet field; a tower in it gutters"),
        FIELD("Obelisk's field", "a field round each stone"),
        BURDEN("Burden", "denser and lower: a weight on it"),
        GRAVITY("Gravity", "darker toward the stone, motes drawn in"),
        UMBRA("Umbra  (R38)", "the Sundial's shadow, darker inside the field"),
        KNELL("Knell", "the stone's ring runs out to the field's edge"),
        WARD_OUTLINE("Ward (Obelisk)", "a hairline ring, a faint halo, runes on it"),
        ICE_WAKE("Ice Wake", "a hairline of frost round the block, specks of ice"),
        LIGHT("Beacon's light", "a pool of warm light, a hairline edge where it stirs"),
        LIT("Lit enemies", "a warm rim toward the Beacon, a pool at their feet");

        final String title;
        final String note;

        Zone(String title, String note) {
            this.title = title;
            this.note = note;
        }
    }

    static final Color OBELISK = new Color(0x8f86b8);
    /** Frost lying on the ground: a value step under the ice, as a lasting state stays calm. */
    static final Color FROST = new Color(0x7ca4b8);

    private ZoneConcepts() {
    }

    static void paint(Graphics2D g, Zone zone, double cx, double cy, double r, double cell, SceneLight light, double t) {
        double px = r * cell;
        switch (zone) {
            case BURNING -> FireConcepts.ground(g, cx, cy, r, cell, light, FireConcepts.FLAME, t);
            case TAR -> {
                EffectConcepts.field(g, cx, cy, px, new Color(0x2a2236), 0.95);
                EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx - px * 0.55, cy - px * 0.5, px * 0.6, px * 0.14),
                        new Color(0xa898c0), 0.28);
                EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx + px * 0.1, cy + px * 0.25, px * 0.3, px * 0.07),
                        new Color(0xa898c0), 0.2);
                double swell = (t * 0.4) % 1;
                EffectConcepts.paint(g, cx, cy, cell, light, 90, swell < 0.85 ? 1 : (1 - swell) / 0.15, w -> {
                    w.sheer(0.25 * r, -0.1 * r, 0.02, 0.04 + 0.08 * swell, new Color(0x4a3a5a), 0.85);
                    w.sheer(-0.3 * r, 0.2 * r, 0.01, 0.05, new Color(0x4a3a5a), 0.85);
                });
            }
            case FROST -> {
                EffectConcepts.field(g, cx, cy, px, FROST, 0.5);
                EffectConcepts.paint(g, cx, cy, cell, light, 91, 0.22, w -> {
                    for (int i = 0; i < 3; i++) {
                        double a = i * 2.1 + t * 0.2;
                        EffectConcepts.puff(w, Math.cos(a) * r * 0.5, Math.sin(a) * r * 0.3, 0, 0.12, new Color(0xeef8ff));
                    }
                });
                EffectConcepts.paint(g, cx, cy, cell, light, 92, 1, w -> {
                    double[][] at = {{-0.4, -0.2, 0.32}, {0.1, -0.45, 0.22}, {0.45, 0.1, 0.28}, {-0.1, 0.35, 0.2}, {0.2, 0.05, 0.4}};
                    for (double[] p : at) {
                        EffectConcepts.shard(w, p[0] * r, p[1] * r * 0.8, 0, p[2], 0.055, 0.25, p[0] * 4, new Color(0x9fdcf2));
                    }
                });
            }
            case FALLOUT -> {
                Color hazard = new Color(0xb8d850);
                EffectConcepts.field(g, cx, cy, px, mix(hazard, new Color(0x304020), 0.3), 0.5);
                EffectConcepts.paint(g, cx, cy, cell, light, 93, 1, w -> {
                    for (int i = 0; i < 7; i++) {
                        double rise = (t * 0.25 + i / 7.0) % 1;
                        double a = i * 2.4;
                        double d = r * (0.2 + 0.6 * ((i * 0.37) % 1));
                        EffectConcepts.bead(w, Math.cos(a) * d, Math.sin(a) * d * 0.7, 0.05 + rise * 0.7, 0.016 * (1 - rise * 0.5),
                                hazard);
                    }
                });
            }
            case FLARE -> {
                Color light2 = new Color(0xfff0b0);
                EffectConcepts.glow(g, cx, cy, px * 1.1, light2, 0.3 + 0.03 * Math.sin(t * 5));
                EffectConcepts.ring(g, cx, cy, px, light2, 0.35);
                EffectConcepts.paint(g, cx, cy, cell, light, 94, 1, w -> {
                    w.limb(0, 0, 0, 0.02, 0.05, 0, 0.22, 0.018, new Color(0xc84030));
                    w.lamp(0.055, 0, 0.25, 0.03, new Color(0xfffbe8));
                    w.halo(0.055, 0, 0.25, 0.35, light2, 0.8);
                    EffectConcepts.puff(w, 0.12, -0.05, 0.4, 0.06, new Color(0xd8d0c8));
                });
            }
            case HEALING -> {
                Color c = new Color(150, 222, 96);
                EffectConcepts.field(g, cx, cy, px, c, 0.45);
                EffectConcepts.paint(g, cx, cy, cell, light, 95, 1, w -> {
                    for (int i = 0; i < 6; i++) {
                        double rise = (t * 0.35 + i / 6.0) % 1;
                        double a = i * 2.2;
                        double d = r * (0.15 + 0.55 * ((i * 0.41) % 1));
                        double x = Math.cos(a) * d;
                        double y = Math.sin(a) * d * 0.7;
                        w.flow(x, y, 0.05 + rise * 0.5, 0.022, x, y, 0.35 + rise * 0.55, 0.004, mix(c, Color.WHITE, 0.45));
                        w.halo(x, y, 0.2 + rise * 0.5, 0.08, c, 0.4 * (1 - rise));
                    }
                });
            }
            case HASTE -> {
                Color c = new Color(120, 230, 230);
                EffectConcepts.field(g, cx, cy, px, c, 0.4);
                g.setStroke(new BasicStroke((float) Math.max(1, 0.02 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 4; i++) {
                    double run = (t * 0.8 + i * 0.27) % 1;
                    double y = cy + (i - 1.5) * px * 0.32;
                    double x0 = cx - px * 0.8 + run * px * 0.8;
                    Path2D.Double streak = new Path2D.Double();
                    streak.moveTo(x0, y);
                    streak.quadTo(x0 + px * 0.25, y - px * 0.06, x0 + px * 0.55, y);
                    g.setColor(alpha(mix(c, Color.WHITE, 0.4), 0.7 * Math.sin(run * Math.PI)));
                    g.draw(streak);
                }
            }
            case WARD -> {
                Color c = new Color(120, 190, 255);
                EffectConcepts.field(g, cx, cy, px, c, 0.35);
                double pulse = 0.6 + 0.4 * Math.sin(t * 1.6);
                EffectConcepts.paint(g, cx, cy, cell, light, 96, 1, w -> {
                    w.stone(0, 0, 0.1, 0.18, new Color(0x6a6a78));
                    w.lamp(0, 0.16, 0.14, 0.05, mix(c, Color.WHITE, 0.5 * pulse));
                    w.halo(0, 0.16, 0.14, 0.28, c, 0.55 * pulse);
                });
            }
            case BLINDING -> {
                // the enemies' strike at towers: the disruption colour, as a jam and the hex casts, apart from the player's violets
                Color c = mix(SignalConcepts.DISRUPTION, Color.WHITE, 0.7);
                // the disc is only the background, quiet and in the band; the dazzle of a few big glints is the sign
                Color field = mix(SignalConcepts.DISRUPTION, new Color(0x8a7a88), 0.4);
                EffectConcepts.field(g, cx, cy, px, field, 0.2);
                EffectConcepts.paint(g, cx, cy, cell, light, 97, 1, w -> {
                    for (int i = 0; i < 4; i++) {
                        double a = i * Math.PI / 2 + 0.6;
                        double d = r * (0.66 + 0.12 * ((i * 0.53) % 1));
                        double tw = 0.55 + 0.45 * Math.sin(t * 2.2 + i * 1.7);
                        double s = 0.12 + 0.05 * tw;
                        double x = Math.cos(a) * d;
                        double y = Math.sin(a) * d * 0.7;
                        double z = 0.22 + 0.1 * (i % 2);
                        w.halo(x, y, z, s * 1.8, c, 0.8 * tw);
                        w.plate(x, y, z, new double[] {s * 0.22, 0, 0}, new double[] {0, 0, s}, 2, Color.WHITE, Color.WHITE);
                        w.plate(x, y, z, new double[] {s * 0.7, 0, 0}, new double[] {0, 0, s * 0.12}, 2, Color.WHITE, Color.WHITE);
                    }
                });
            }
            case FIELD, BURDEN, GRAVITY, UMBRA, KNELL, WARD_OUTLINE -> obelisk(g, zone, cx, cy, r, cell, light, t);
            case ICE_WAKE -> {
                Color c = new Color(0x9fdcf2);
                SignConcepts.ice(g, cx, cy + EffectConcepts.up(0.32, cell), 0.36 * cell, new Color(150, 220, 255), 1);
                EffectConcepts.ring(g, cx, cy, px, c, 0.8);
                EffectConcepts.paint(g, cx, cy, cell, light, 98, 1, w -> {
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + 0.2;
                        EffectConcepts.shard(w, Math.cos(a) * r, Math.sin(a) * r, 0, 0.07, 0.025, 0.3, a, c);
                    }
                });
            }
            case LIGHT, LIT -> beacon(g, zone, cx, cy, r, cell, light, t);
        }
    }

    private static void obelisk(Graphics2D g, Zone zone, double cx, double cy, double r, double cell, SceneLight light, double t) {
        double px = r * cell;
        Color c = switch (zone) {
            case BURDEN -> new Color(0xa08a60);
            case GRAVITY -> new Color(0x6a7ac0);
            case UMBRA -> new Color(0x7a70a8);
            default -> OBELISK;
        };
        EffectConcepts.field(g, cx, cy, px, c, zone == Zone.BURDEN ? 0.7 : 0.45);
        if (zone == Zone.GRAVITY) {
            g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(cx, cy), (float) (px * 0.7),
                    new float[] {0f, 1f}, new Color[] {alpha(new Color(0x101830), 0.55), alpha(new Color(0x101830), 0)}));
            g.fill(new java.awt.geom.Ellipse2D.Double(cx - px * 0.7, cy - px * 0.7, px * 1.4, px * 1.4));
        }
        if (zone == Zone.UMBRA) {
            sundial(g, cx, cy, 0.35, r * 1.4, px, cell, 1, true);
        }
        if (zone == Zone.KNELL) {
            double run = (t * 0.7) % 1;
            EffectConcepts.ring(g, cx, cy, px * (0.2 + 0.8 * run), mix(c, Color.WHITE, 0.4), 1 - run);
        }
        if (zone == Zone.WARD_OUTLINE) {
            Color v = new Color(170, 120, 255);
            EffectConcepts.ring(g, cx, cy, px * 0.85, v, 0.9);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + t * 0.3;
                EffectConcepts.glow(g, cx + Math.cos(a) * px * 0.85, cy + Math.sin(a) * px * 0.85, 0.05 * cell, v, 0.8);
            }
        }
        EffectConceptSheets.tower(g, TowerConcepts.obelisk(TowerConcepts.Pose.at(2).after(t)), cx, cy, 0, 0, cell, light);
        if (zone == Zone.BURDEN) {
            EffectConcepts.paint(g, cx, cy, cell, light, 99, 0.9, w -> {
                for (int i = 0; i < 3; i++) {
                    double a = i * 2.1 + 0.5;
                    w.stone(Math.cos(a) * r * 0.6, Math.sin(a) * r * 0.4, 0.03, 0.06, new Color(0x8a7a5a));
                }
            });
        }
        if (zone == Zone.GRAVITY) {
            EffectConcepts.paint(g, cx, cy, cell, light, 99, 1, w -> {
                for (int i = 0; i < 6; i++) {
                    double s = (t * 0.3 + i / 6.0) % 1;
                    double a = i * 1.05 + s * 2.5;
                    double d = r * (0.95 - 0.8 * s);
                    EffectConcepts.bead(w, Math.cos(a) * d, Math.sin(a) * d * 0.7, 0.05, 0.014, mix(c, Color.WHITE, 0.4));
                }
            });
        }
    }

    private static void beacon(Graphics2D g, Zone zone, double cx, double cy, double r, double cell, SceneLight light, double t) {
        double px = r * cell;
        Color warm = new Color(0xffe0a0);
        EffectConcepts.glow(g, cx, cy, px, warm, 0.22);
        if (zone == Zone.LIGHT) {
            double stir = 0.5 + 0.5 * Math.sin(t * 1.4);
            EffectConcepts.ring(g, cx, cy, px * 0.97, warm, 0.25 + 0.45 * stir);
        }
        EffectConceptSheets.tower(g, TowerConcepts.beacon(TowerConcepts.Pose.at(2).after(t)), cx, cy, 0, 0, cell, light);
        if (zone == Zone.LIT) {
            double[][] at = {{-1.0, 0.1}, {0.95, -0.2}, {0.6, 0.45}};
            for (double[] p : at) {
                double ex = cx + p[0] * cell;
                double ey = cy + p[1] * cell;
                EffectConcepts.glow(g, ex, ey, 0.32 * cell, warm, 0.35);
                java.awt.geom.AffineTransform before = g.getTransform();
                g.translate(ex, ey);
                Being body = EnemyBeings.of(td.ui.render.EnemyLook.CIRCLE).drawn(BeingPose.standing(td.ui.render.RankLook.GRUNT)
                        .withGait(0.2));
                double radius = EffectConceptSheets.WALKER * cell;
                java.awt.Shape outline = BeingPainter.contour(body, Math.PI, radius, 77);
                double toward = Math.atan2(-p[1], -p[0]);
                g.setStroke(new BasicStroke((float) (0.05 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(alpha(warm, 0.6));
                g.translate(Math.cos(toward) * 0.012 * cell, Math.sin(toward) * 0.012 * cell);
                g.draw(outline);
                g.setTransform(before);
                g.translate(ex, ey);
                BeingPainter.paint(g, body, Math.PI, radius, light, 77);
                g.setTransform(before);
            }
        }
    }

    // ------------------------------------------------------------------ the Sundial (R38)

    private static final Color SUNDIAL_UMBRA = new Color(0x6a58b0);

    /**
     * The Sundial's shadow while the stone casts it, heading {@code heading} (radians, 0 east) and {@code reach} cells
     * long, past the field: a band of sun-lit ground in the stone's colour, the dark shadow down its middle, soft at its
     * sides, and a lit hairline along its leading side, where the hit lands; on Umbra the band darker inside the field.
     * {@code a} fades it as the stone's share of shadow runs out.
     */
    static void sundial(Graphics2D g, double cx, double cy, double heading, double reach, double field, double cell, double a,
            boolean umbra) {
        if (a <= 0.01) {
            return;
        }
        java.awt.geom.AffineTransform before = g.getTransform();
        java.awt.Shape clip = g.getClip();
        g.translate(cx, cy);
        g.rotate(heading);
        double end = reach * cell;
        for (int i = 0; i < 4; i++) {
            double k = 1 - 0.2 * i;
            g.setPaint(new java.awt.GradientPaint(0, 0, alpha(OBELISK, 0.16 * a), (float) end, 0, alpha(OBELISK, 0.03 * a)));
            g.fill(wedge(end, 0.26 * cell * k, 0.56 * cell * k));
        }
        if (umbra) {
            g.clip(new java.awt.geom.Ellipse2D.Double(-field, -field, field * 2, field * 2));
            for (int i = 0; i < 4; i++) {
                double k = 1 - 0.2 * i;
                g.setPaint(new java.awt.GradientPaint(0, 0, alpha(SUNDIAL_UMBRA, 0.24 * a), (float) end, 0,
                        alpha(SUNDIAL_UMBRA, 0.06 * a)));
                g.fill(wedge(end, 0.26 * cell * k, 0.56 * cell * k));
            }
            java.awt.geom.AffineTransform turned = g.getTransform();
            g.setTransform(before);
            g.setClip(clip);
            g.setTransform(turned);
        }
        for (int i = 0; i < 5; i++) {
            double k = i / 4.0;
            g.setPaint(new java.awt.GradientPaint(0, 0, alpha(new Color(0x050309), 0.3 * a), (float) end, 0,
                    alpha(new Color(0x050309), 0.08 * a)));
            g.fill(wedge(end, cell * (0.10 + 0.03 * k), cell * (0.04 + 0.3 * k)));
        }
        Color lit = mix(OBELISK, Color.WHITE, 0.6);
        java.awt.geom.Line2D.Double lead = new java.awt.geom.Line2D.Double(0.12 * cell, -0.115 * cell, end, -0.19 * cell);
        g.setStroke(new BasicStroke((float) (0.06 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new java.awt.GradientPaint(0, 0, alpha(lit, 0.22 * a), (float) end, 0, alpha(lit, 0)));
        g.draw(lead);
        g.setStroke(new BasicStroke((float) Math.max(1.1, 0.016 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new java.awt.GradientPaint(0, 0, alpha(lit, 0.9 * a), (float) end, 0, alpha(lit, 0.1 * a)));
        g.draw(lead);
        g.setTransform(before);
    }

    /** A wedge along +x from 0 to {@code reach}, {@code root} either side at its foot and {@code tip} at its end. */
    private static java.awt.Shape wedge(double reach, double root, double tip) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(0, -root);
        p.lineTo(reach, -tip);
        p.quadTo(reach + tip * 0.6, 0, reach, tip);
        p.lineTo(0, root);
        p.quadTo(-root * 0.6, 0, 0, -root);
        p.closePath();
        return p;
    }

    /** An Obelisk on its plain field at ({@code cx}, {@code cy}), with or without the Sundial casting. */
    static void sundialFrame(Graphics2D g, double cx, double cy, double r, double cell, SceneLight light, double t,
            double heading, double share, boolean casting) {
        double px = r * cell;
        EffectConcepts.field(g, cx, cy, px, OBELISK, 0.45);
        if (casting) {
            // the shadow fades over the last part of the stone's share
            sundial(g, cx, cy, heading, r * 1.4, px, cell, Math.min(1, share / 0.3), false);
        }
        EffectConceptSheets.tower(g, TowerConcepts.obelisk(TowerConcepts.Pose.at(2).after(t)), cx, cy, 0, 0, cell, light);
    }

    // ------------------------------------------------------------------ silencing fields merged (R41)

    private static final Color SILENCE = new Color(170, 120, 255);

    /**
     * Two warded stones whose fields overlap: each field its own patch, and one rune line traced round both together,
     * a hairline over a faint halo with runes along it.
     */
    static void mergedWards(Graphics2D g, double[][] stones, double r, double cell, SceneLight light, double t) {
        double px = r * cell;
        java.awt.geom.Area union = new java.awt.geom.Area();
        for (double[] s : stones) {
            EffectConcepts.field(g, s[0], s[1], px, OBELISK, 0.45);
            double w = px * 0.88;
            union.add(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(s[0] - w, s[1] - w, w * 2, w * 2)));
        }
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(SILENCE, 0.14));
        g.draw(union);
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(SILENCE, 0.85));
        g.draw(union);
        java.util.List<double[]> points = new java.util.ArrayList<>();
        java.awt.geom.PathIterator it = union.getPathIterator(null, 0.5);
        double[] c = new double[6];
        double[] last = null;
        double run = 0;
        double step = 0.62 * px;
        while (!it.isDone()) {
            int type = it.currentSegment(c);
            if (type == java.awt.geom.PathIterator.SEG_MOVETO) {
                last = new double[] {c[0], c[1]};
            } else if (type == java.awt.geom.PathIterator.SEG_LINETO && last != null) {
                run += Math.hypot(c[0] - last[0], c[1] - last[1]);
                if (run >= step) {
                    points.add(new double[] {c[0], c[1]});
                    run = 0;
                }
                last = new double[] {c[0], c[1]};
            }
            it.next();
        }
        for (double[] q : points) {
            EffectConcepts.glow(g, q[0], q[1], 0.05 * cell, SILENCE, 0.8);
        }
        for (double[] s : stones) {
            EffectConceptSheets.tower(g, TowerConcepts.obelisk(TowerConcepts.Pose.at(2).after(t)), s[0], s[1], 0, 0, cell, light);
        }
    }

    // ------------------------------------------------------------------ the Prism (R33)

    /** A Lit tower: its bearing and distance from the Beacon, its type's colour, the mark it lends the light, its look. */
    record LitTower(double bearing, double distance, Color type, Color mark,
            java.util.function.Function<TowerConcepts.Pose, Being> design) {
    }

    /** The warm light's colour at {@code angle}, leaning toward each Lit tower's mark the nearer it is to its bearing. */
    private static Color prismAt(double angle, java.util.List<LitTower> lit, Color warm) {
        double minShare = 0.35;
        double r = warm.getRed() * minShare;
        double gr = warm.getGreen() * minShare;
        double b = warm.getBlue() * minShare;
        double weight = minShare;
        for (LitTower tower : lit) {
            double d = Math.abs(Math.atan2(Math.sin(angle - tower.bearing()), Math.cos(angle - tower.bearing())));
            double k = Math.exp(-Math.pow(d / 0.62, 2));
            r += tower.mark().getRed() * k;
            gr += tower.mark().getGreen() * k;
            b += tower.mark().getBlue() * k;
            weight += k;
        }
        return new Color((int) (r / weight), (int) (gr / weight), (int) (b / weight));
    }

    /**
     * A Prism Beacon's light as it stirs: the pool, and its edge leaning toward each Lit tower's mark colour at that
     * tower's bearing, a hairline over a faint halo.
     */
    static void prismEdge(Graphics2D g, double cx, double cy, double r, double cell, SceneLight light, double t,
            java.util.List<LitTower> lit) {
        double px = r * cell;
        Color warm = new Color(255, 205, 120);
        EffectConcepts.glow(g, cx, cy, px, new Color(0xffe0a0), 0.2);
        int segments = 96;
        double step = 2 * Math.PI / segments;
        for (int pass = 0; pass < 2; pass++) {
            g.setStroke(new BasicStroke(pass == 0 ? (float) (0.16 * cell) : 1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < segments; i++) {
                double a0 = step * i;
                g.setColor(alpha(prismAt(a0 + step / 2, lit, warm), pass == 0 ? 0.16 : 0.9));
                g.draw(new java.awt.geom.Arc2D.Double(cx - px, cy - px, 2 * px, 2 * px, -Math.toDegrees(a0),
                        -Math.toDegrees(step) * 1.15, java.awt.geom.Arc2D.OPEN));
            }
        }
        java.util.List<Color> types = lit.stream().map(LitTower::type).toList();
        for (LitTower tower : lit) {
            double tx = cx + Math.cos(tower.bearing()) * tower.distance() * cell;
            double ty = cy + Math.sin(tower.bearing()) * tower.distance() * cell;
            EffectConceptSheets.tower(g, tower.design().apply(TowerConcepts.Pose.at(1)), tx, ty, 0, 0, cell, light);
        }
        TowerConcepts.Pose pose = TowerConcepts.Pose.at(2).after(t).with(TowerConcepts.Pick.PRISM)
                .lit(types.toArray(new Color[0]));
        EffectConceptSheets.tower(g, TowerConcepts.beacon(pose), cx, cy, 0, 0, cell, light);
    }

    /**
     * An enemy standing in a Prism Beacon's light at ({@code ex}, {@code ey}): the light falls on it from the top left
     * like the board's, a beam and a pool at its feet, its brightness {@code k}; the beam's lower edge and the pool's far
     * side split into the marks the light carries.
     */
    static void prismLit(Graphics2D g, double ex, double ey, double cell, SceneLight light, double k,
            java.util.List<Color> marks) {
        Color warm = new Color(255, 205, 120);
        Color high = new Color(255, 238, 195);
        double dx = 0.57;
        double dy = 0.82;
        double length = 1.56 * cell;
        double ox = ex - dx * length;
        double oy = ey - dy * length;
        double nx = -dy;
        double ny = dx;
        double footX = ex + 0.05 * cell;
        double footY = ey + 0.18 * cell;
        if (k > 0) {
            Path2D.Double beam = new Path2D.Double();
            beam.moveTo(ox + nx * 0.07 * cell, oy + ny * 0.07 * cell);
            beam.lineTo(ox - nx * 0.07 * cell, oy - ny * 0.07 * cell);
            beam.lineTo(footX - nx * 0.25 * cell, footY - ny * 0.25 * cell);
            beam.lineTo(footX + nx * 0.25 * cell, footY + ny * 0.25 * cell);
            beam.closePath();
            g.setPaint(new java.awt.GradientPaint((float) ox, (float) oy, alpha(high, 0), (float) ex, (float) ey,
                    alpha(high, 0.2 * k)));
            g.fill(beam);
            g.setStroke(new BasicStroke((float) Math.max(1, 0.018 * cell)));
            for (int i = 0; i < marks.size(); i++) {
                double off = (0.25 + i * 0.03) * cell;
                double topOff = (0.07 + i * 0.008) * cell;
                g.setColor(alpha(marks.get(i), 0.3 * k));
                g.draw(new java.awt.geom.Line2D.Double(ox + nx * topOff, oy + ny * topOff, footX + nx * off, footY + ny * off));
            }
            for (int layer = 0; layer < 3; layer++) {
                double share = 1 - layer / 3.0;
                double rx = 0.375 * cell * share;
                double ry = 0.135 * cell * share;
                g.setColor(alpha(layer == 2 ? high : warm, 0.16 * k));
                g.fill(new java.awt.geom.Ellipse2D.Double(footX - rx, footY - ry, rx * 2, ry * 2));
            }
            double span = 360.0 / (Math.max(1, marks.size()) * 3);
            g.setStroke(new BasicStroke((float) Math.max(1.2, 0.03 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < marks.size(); i++) {
                g.setColor(alpha(marks.get(i), 0.9 * k));
                g.draw(new java.awt.geom.Arc2D.Double(footX - 0.35 * cell, footY - 0.125 * cell, 0.7 * cell, 0.25 * cell,
                        -62 + i * (span + 2), span, java.awt.geom.Arc2D.OPEN));
            }
        }
        EffectConceptSheets.walker(g, ex, ey, 0, 0, cell, light);
        if (k > 0) {
            double body = 0.22 * cell;
            g.setStroke(new BasicStroke((float) Math.max(1.1, 0.02 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(high, 0.6 * k));
            g.draw(new java.awt.geom.Arc2D.Double(ex - body, ey - 0.3 * cell - body, 2 * body, 2 * body, 98, 84,
                    java.awt.geom.Arc2D.OPEN));
        }
    }
}
