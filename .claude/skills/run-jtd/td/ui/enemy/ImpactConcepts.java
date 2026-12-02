package td.ui.enemy;

import td.ui.being.*;
import td.ui.enemy.TowerConcepts.Works;
import td.ui.paint.SceneLight;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import static td.ui.enemy.EffectConcepts.CHAR;
import static td.ui.enemy.EffectConcepts.DUST;
import static td.ui.enemy.EffectConcepts.FIRE;
import static td.ui.enemy.EffectConcepts.FIRE_CORE;
import static td.ui.enemy.EffectConcepts.FIRE_DEEP;
import static td.ui.enemy.EffectConcepts.FIRE_HOT;
import static td.ui.enemy.EffectConcepts.SMOKE;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's impacts: a flash shape, a few painted puffs and thrown pieces, then a flat mark
 * on the ground; each kind its own. Lab code: {@code f} runs 0 to 1 through the moment, positions in cells round the
 * blast's ground point.
 */
final class ImpactConcepts {

    /** Every impact the sheet draws, in its order. */
    enum Kind {
        STONE("Stone", "cracks into chunks that bounce out, dust, a hairline ring for its reach"),
        NORMAL("Shell (Normal, Flare)", "a flash, a fireball of puffs going grey, clods thrown, a scorch.   R31: a bright "
                + "ring round the full-damage core, a faint one round the edge"),
        HEAVY("Heavy shell", "a white flash, more fire turning to smoke.   R31: the shock ring runs out to the core, a "
                + "fainter wave on to the edge"),
        SHRAPNEL("Shrapnel", "a flash and slivers of iron thrown wide"),
        CONCUSSION("Concussion", "a low wall of dust rolling out, two rings"),
        NAPALM("Napalm", "fire splashes out and stands, black smoke rolls up.   R31: core and edge rings; the fire reaches "
                + "the edge"),
        TAR("Tar", "a crown of tar thrown up falls into a glossy pool.   R31: core and edge rings; the pool reaches the edge"),
        CRYO("Cryo", "ice spikes up in a ring, a bank of frost vapour.   R31: core and edge rings; the frost reaches the edge"),
        STORM("Stormcaller's blast", "a white flash shape with a few short forks.   R31: one ring runs out to the core and "
                + "fades, a second runs on from the core to the edge"),
        HEX("Hexer's blast", "a soft bloom in the hex's colour, its motes rising once.   R31: a ring out to the core, then "
                + "one from the core to the edge"),
        SHOCK("Shock (a chain's hit, a Shockwave)", "the body goes dark, a lit rim, arcs crawling.   R37: no bones"),
        SHOCK_CRIT("Shock on a crit or a Thunderstrike", "the same, and the cartoon skeleton shows.   R37: bones only here"),
        EXECUTION("Execution", "a blade's crescent, then the body breaks as its material dies"),
        CRIT("Crit", "four shards of light burst off the hit, gone in a beat"),
        MISS("Miss", "the shot whips past, a puff of dust where it lands, the enemy leans away"),
        SHIELD_POP("Shield breaks", "the bubble cracks into a few panes that fall and fade"),
        THAW("Ice thaws, Frost", "the block splits into shards that drop and melt.   R25: pale blue, as the Frost ice"),
        THAW_RUBY("Ice thaws, Ruby", "R25: the Ruby ice thaws into red shards"),
        THAW_SHADE("Ice thaws, Shade", "R25: the Shade ice thaws into dark slate shards, pale green glints on them");

        final String title;
        final String note;

        Kind(String title, String note) {
            this.title = title;
            this.note = note;
        }
    }

    private static final Color CLOD = new Color(0x5a4a3c);
    private static final Color IRON = new Color(0x8a90a0);
    private static final Color STONE = new Color(0x8a8070);
    /** The full-damage core's share of a blast's reach, as the sheet draws it. */
    static final double CORE = 0.5;

    private ImpactConcepts() {
    }

    static double out(double f) {
        return 1 - (1 - f) * (1 - f);
    }

    /** Paints the moment {@code kind} at {@code f} round ({@code cx}, {@code cy}). */
    static void paint(Graphics2D g, Kind kind, double f, double cx, double cy, double cell, SceneLight light, double reach,
            Color hex) {
        double o = out(f);
        double fade = 1 - f;
        switch (kind) {
            case STONE -> {
                EffectConcepts.ring(g, cx, cy, reach * cell * (0.6 + 0.4 * o), new Color(0xd8d0c0), 0.7 * fade);
                EffectConcepts.paint(g, cx, cy, cell, light, 1, 0.7 * fade, w -> EffectConcepts.puff(w, 0, 0, 0.02 + 0.1 * o,
                        0.12 + 0.12 * o, DUST));
                EffectConcepts.paint(g, cx, cy, cell, light, 2, 1, w -> {
                    for (int i = 0; i < 4; i++) {
                        double a = i * 1.7 + 0.4;
                        double d = 0.06 + 0.4 * o;
                        double z = Math.abs(Math.sin(o * Math.PI * 1.6)) * 0.22 * (1 - o) + 0.03;
                        EffectConcepts.chip(w, Math.cos(a) * d, Math.sin(a) * d * 0.6, z, 0.035 - 0.004 * i, STONE);
                    }
                });
            }
            case NORMAL, HEAVY -> {
                boolean heavy = kind == Kind.HEAVY;
                double k = heavy ? 1.35 : 1;
                EffectConcepts.scorch(g, cx, cy, reach * cell * 0.55 * Math.min(1, f * 3), CHAR, 0.6);
                if (heavy) {
                    double toCore = Math.min(1, f / 0.5);
                    if (toCore < 1) {
                        EffectConcepts.ring(g, cx, cy, reach * CORE * cell * out(toCore), Color.WHITE, 0.95 * (1 - toCore * 0.6));
                    }
                    double wave = Math.max(0, (f - 0.1) / 0.9);
                    if (wave > 0) {
                        EffectConcepts.ring(g, cx, cy, reach * cell * (CORE + (1 - CORE) * out(wave)), Color.WHITE,
                                0.4 * (1 - wave));
                    }
                } else {
                    reachRings(g, f, cx, cy, reach * cell, mix(FIRE_HOT, Color.WHITE, 0.65));
                }
                if (f < 0.35) {
                    double flash = 1 - f / 0.35;
                    EffectConcepts.paint(g, cx, cy, cell, light, 3, flash,
                            w -> EffectConcepts.flash(w, 0, 0, 0.15, 0.22 * k, heavy ? Color.WHITE : FIRE_HOT));
                }
                EffectConcepts.paint(g, cx, cy, cell, light, 4, Math.min(1, 1.6 * fade), w -> {
                    double grey = Math.min(1, f * 1.6);
                    double[][] lumps = {{0, 0, 1.0, 1.0}, {-0.6, 0.2, 0.45, 0.62}, {0.65, 0.15, 0.35, 0.55}};
                    for (int i = 0; i < lumps.length; i++) {
                        double d = (0.05 + 0.16 * o) * k;
                        Color tone = mix(mix(FIRE_HOT, FIRE, i / 3.0), SMOKE, grey);
                        EffectConcepts.puff(w, lumps[i][0] * d, lumps[i][1] * d, 0.04 + 0.3 * o * k * lumps[i][2],
                                (0.06 + 0.1 * o) * k * lumps[i][3] * 1.4, tone);
                    }
                });
                EffectConcepts.paint(g, cx, cy, cell, light, 5, 1, w -> {
                    for (int i = 0; i < 5; i++) {
                        double a = i * 1.26 + 0.2;
                        double d = (0.1 + 0.45 * o) * k;
                        double z = 0.4 * o * (1 - o) * 4 * 0.25 * k + 0.02;
                        EffectConcepts.chip(w, Math.cos(a) * d, Math.sin(a) * d * 0.6, z, 0.025, CLOD);
                    }
                });
            }
            case SHRAPNEL -> {
                EffectConcepts.scorch(g, cx, cy, reach * cell * 0.4, CHAR, 0.5 * Math.min(1, f * 3));
                if (f < 0.3) {
                    EffectConcepts.paint(g, cx, cy, cell, light, 3, 1 - f / 0.3,
                            w -> EffectConcepts.flash(w, 0, 0, 0.12, 0.18, FIRE_HOT));
                }
                EffectConcepts.paint(g, cx, cy, cell, light, 6, Math.min(1, 2 * fade), w -> {
                    for (int i = 0; i < 9; i++) {
                        double a = i * Math.PI * 2 / 9 + 0.2;
                        double d = 0.12 + reach * 0.9 * o;
                        double x = Math.cos(a) * d;
                        double y = Math.sin(a) * d * 0.6;
                        EffectConcepts.sliver(w, x, y, 0.12, x + Math.cos(a) * 0.1, y + Math.sin(a) * 0.06, 0.13, 0.016, IRON);
                    }
                });
            }
            case CONCUSSION -> {
                EffectConcepts.ring(g, cx, cy, reach * cell * (0.3 + 0.7 * o), Color.WHITE, 0.8 * fade);
                EffectConcepts.ring(g, cx, cy, reach * cell * (0.15 + 0.55 * o), new Color(0xd8d0c0), 0.6 * fade);
                // one low wall of dust: a flat band on the ground, and puffs along it close enough to join, never lumps
                double d = reach * (0.2 + 0.75 * o);
                double band = (0.12 + 0.06 * o) * cell;
                g.setStroke(new java.awt.BasicStroke((float) band, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND));
                g.setColor(EffectConcepts.alpha(mix(DUST, Color.BLACK, 0.2), 0.6 * fade));
                g.draw(new java.awt.geom.Ellipse2D.Double(cx - d * cell, cy - d * cell, d * cell * 2, d * cell * 2));
                EffectConcepts.paint(g, cx, cy, cell, light, 7, 0.7 * fade, w -> {
                    int n = 28;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        double r = 0.055 + 0.03 * o;
                        w.ball(Math.cos(a) * d, Math.sin(a) * d, r * 0.1, r, mix(DUST, Color.WHITE, 0.1));
                    }
                });
            }
            case NAPALM -> {
                EffectConcepts.scorch(g, cx, cy, reach * cell * Math.min(1, f * 2), new Color(0x5a2410), 0.55);
                EffectConcepts.glow(g, cx, cy, reach * cell, FIRE, 0.35 * (0.5 + 0.5 * fade));
                reachRings(g, f, cx, cy, reach * cell, FIRE_CORE);
                if (f < 0.3) {
                    EffectConcepts.paint(g, cx, cy, cell, light, 3, 1 - f / 0.3, w -> EffectConcepts.flash(w, 0, 0, 0.1, 0.22, FIRE_HOT));
                }
                EffectConcepts.paint(g, cx, cy, cell, light, 8, Math.min(1, 0.4 + f), w -> {
                    for (int i = 0; i < 3; i++) {
                        double a = i * 2.1 + 0.3;
                        EffectConcepts.puff(w, Math.cos(a) * 0.08, Math.sin(a) * 0.04 - 0.05, 0.2 + 0.45 * o, 0.07 + 0.07 * o,
                                mix(FIRE_DEEP, new Color(0x1e1a1a), Math.min(1, f * 2)));
                    }
                });
                EffectConcepts.paint(g, cx, cy, cell, light, 9, 1, w -> {
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI * 2 / 8 + 0.25;
                        double d = reach * (i % 2 == 0 ? 0.82 : 0.45) * Math.min(1, o * 1.3);
                        double size = (0.1 + 0.08 * (i % 2)) * Math.min(1, f * 4);
                        EffectConcepts.fire(w, Math.cos(a) * d, Math.sin(a) * d, 0, size, -0.1, f * 3 + i, FIRE, FIRE_HOT,
                                FIRE_CORE);
                    }
                });
            }
            case TAR -> {
                Color tar = new Color(0x3a2f48);
                double pool = reach * cell * Math.min(1, f * 1.8);
                EffectConcepts.field(g, cx, cy, pool, new Color(0x2a2236), 0.95);
                EffectConcepts.scorch(g, cx, cy, pool * 0.8, new Color(0x1a1420), 0.85);
                reachRings(g, f, cx, cy, reach * cell, new Color(0xc8b8e0));
                if (f > 0.3) {
                    EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx - pool * 0.55, cy - pool * 0.42, pool * 0.6,
                            pool * 0.16), new Color(0xa898c0), 0.45);
                    EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx + pool * 0.15, cy - pool * 0.2, pool * 0.25,
                            pool * 0.08), new Color(0xa898c0), 0.35);
                }
                EffectConcepts.paint(g, cx, cy, cell, light, 10, 1, w -> {
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI * 2 / 6 + 0.4;
                        double d = 0.12 + 0.3 * o;
                        double z = Math.max(0, 0.55 * Math.sin(Math.min(1, f * 1.4) * Math.PI)) * (0.7 + 0.3 * (i % 2));
                        w.ball(Math.cos(a) * d, Math.sin(a) * d * 0.6, z + 0.03, 0.05, tar);
                        w.lamp(Math.cos(a) * d - 0.015, Math.sin(a) * d * 0.6, z + 0.06, 0.01, new Color(0xb8a8d0));
                        if (z > 0.08) {
                            w.limb(Math.cos(a) * d * 0.6, Math.sin(a) * d * 0.36, 0.02, 0.045, Math.cos(a) * d, Math.sin(a) * d * 0.6,
                                    z, 0.02, tar);
                        }
                    }
                });
            }
            case CRYO -> {
                EffectConcepts.field(g, cx, cy, reach * cell * Math.min(1, f * 2.5), new Color(0x62869a), 0.5);
                reachRings(g, f, cx, cy, reach * cell, Color.WHITE);
                EffectConcepts.paint(g, cx, cy, cell, light, 11, 1, w -> {
                    for (int i = 0; i < 7; i++) {
                        double a = i * Math.PI * 2 / 7 + 0.3;
                        double d = reach * 0.6;
                        double grown = Math.min(1, f * 3) * (1 - Math.max(0, f - 0.7) / 0.3 * 0.5);
                        EffectConcepts.shard(w, Math.cos(a) * d, Math.sin(a) * d * 0.6, 0, 0.32 * grown * (0.7 + 0.3 * (i % 3)),
                                0.05, 0.3, a, new Color(0x9fdcf2));
                    }
                    EffectConcepts.shard(w, 0, 0, 0, 0.45 * Math.min(1, f * 3), 0.07, 0.05, 0, new Color(0xbfeaff));
                });
                EffectConcepts.paint(g, cx, cy, cell, light, 12, 0.45 * fade, w -> {
                    for (int i = 0; i < 4; i++) {
                        double a = i * 1.57 + 0.8;
                        EffectConcepts.puff(w, Math.cos(a) * reach * 0.5 * o, Math.sin(a) * reach * 0.3 * o, 0.05, 0.1 + 0.06 * o,
                                new Color(0xe8f6ff));
                    }
                });
            }
            case STORM -> {
                Color c = new Color(0x8496ff);
                EffectConcepts.glow(g, cx, cy, reach * cell * 0.8, c, 0.4 * fade);
                spellRings(g, f, cx, cy, reach * cell, c);
                if (f < 0.6) {
                    double a = 1 - f / 0.6;
                    for (int i = 0; i < 4; i++) {
                        double ang = i * Math.PI / 2 + 0.5;
                        double d = reach * cell * (0.35 + 0.35 * o);
                        ShotConcepts.lightning(g, cx, cy + EffectConcepts.up(0.15, cell), cx + Math.cos(ang) * d,
                                cy + Math.sin(ang) * d * 0.6, c, 0.02 * cell, 20 + i, a);
                    }
                    EffectConcepts.paint(g, cx, cy, cell, light, 13, a, w -> EffectConcepts.flash(w, 0, 0, 0.15, 0.25, c));
                }
            }
            case HEX -> {
                EffectConcepts.glow(g, cx, cy + EffectConcepts.up(0.15, cell), reach * cell * (0.5 + 0.5 * o), hex, 0.55 * fade);
                spellRings(g, f, cx, cy, reach * cell, mix(hex, Color.WHITE, 0.3));
                EffectConcepts.paint(g, cx, cy, cell, light, 14, fade, w -> {
                    w.sheer(0, 0, 0.15, 0.16 * (1 - 0.5 * o), hex, 0.5);
                    for (int i = 0; i < 5; i++) {
                        double a = i * Math.PI * 2 / 5 + f;
                        EffectConcepts.bead(w, Math.cos(a) * 0.2 * (0.5 + o), Math.sin(a) * 0.1 * (0.5 + o), 0.15 + 0.4 * o, 0.022,
                                hex);
                    }
                });
            }
            case SHOCK -> shock(g, f, cx, cy, cell, light, false);
            case SHOCK_CRIT -> shock(g, f, cx, cy, cell, light, true);
            case EXECUTION -> execution(g, f, cx, cy, cell, light);
            case CRIT -> {
                double[] tip = {-0.05, 0, 0.62};
                EffectConcepts.paint(g, cx, cy, cell, light, 15, 1, w -> walker(w));
                EffectConcepts.paint(g, cx, cy, cell, light, 16, fade, w -> {
                    double size = 0.05 + 0.12 * o;
                    for (int i = 0; i < 4; i++) {
                        double a = i * Math.PI / 2 + Math.PI / 4;
                        double[] across = {Math.cos(a) * size * 0.25, 0, Math.sin(a) * size * 0.25};
                        double[] along = {Math.cos(a + Math.PI / 2) * size, 0, Math.sin(a + Math.PI / 2) * size};
                        w.plate(tip[0] + along[0] * 0.6, 0.05, tip[2] + along[2] * 0.6, across, along, 2, Color.WHITE,
                                Color.WHITE);
                    }
                    w.halo(tip[0], 0.05, tip[2], 0.2 + 0.15 * o, new Color(0xfff4c8), 0.8);
                });
            }
            case MISS -> {
                double lean = Math.sin(Math.min(1, f * 2) * Math.PI) * 0.25;
                AffineTransform before = g.getTransform();
                g.translate(cx, cy);
                BeingPainter.paint(g, walkerBody(), Math.PI + lean, EffectConceptSheets.WALKER * cell, light, 77);
                g.setTransform(before);
                double sx = cx - (0.9 - 2.2 * f) * cell;
                if (f < 0.55) {
                    ShotConcepts.wake(g, sx - 0.7 * cell, cy - 0.32 * cell, sx, cy - 0.36 * cell, 0.03 * cell, new Color(0xe8d8a8), 1);
                }
                if (f > 0.4) {
                    double d = (f - 0.4) / 0.6;
                    EffectConcepts.paint(g, cx, cy, cell, light, 17, 1 - d,
                            w -> EffectConcepts.puff(w, 0.95, -0.2, 0.02 + 0.05 * d, 0.05 + 0.04 * d, DUST));
                }
            }
            case SHIELD_POP -> {
                Color c = new Color(220, 220, 100);
                EffectConcepts.paint(g, cx, cy, cell, light, 15, 1, w -> walker(w));
                if (f < 0.15) {
                    EffectConcepts.paint(g, cx, cy, cell, light, 18, 1, w -> w.sheer(0, 0.02, 0.32, 0.36, mix(c, Color.WHITE, 0.3),
                            0.3));
                } else {
                    double d = (f - 0.15) / 0.85;
                    EffectConcepts.paint(g, cx, cy, cell, light, 18, 1 - d, w -> {
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3 + 0.3;
                            double x = Math.cos(a) * (0.3 + 0.2 * d);
                            double z = 0.32 + Math.sin(a) * 0.3 - 0.35 * d * d;
                            w.plate(x, 0.2, Math.max(0.02, z), new double[] {0.07, 0, 0.02 * i % 3}, new double[] {0.01, 0, 0.06}, 1.2,
                                    mix(c, Color.WHITE, 0.5), mix(c, Color.WHITE, 0.2));
                        }
                    });
                }
            }
            case THAW, THAW_RUBY, THAW_SHADE -> {
                // the ice's body, its melt on the ground and the glints its shards carry, each kind its own
                Color ice = switch (kind) {
                    case THAW_RUBY -> new Color(0xd0405a);
                    case THAW_SHADE -> new Color(0x3c4050);
                    default -> new Color(150, 220, 255);
                };
                Color melt = switch (kind) {
                    case THAW_RUBY -> new Color(0x8a1c32);
                    case THAW_SHADE -> new Color(0x1d1f26);
                    default -> new Color(0x6a8aa0);
                };
                Color glint = switch (kind) {
                    case THAW_RUBY -> new Color(0xffd6de);
                    case THAW_SHADE -> new Color(0xa6e8c8);
                    default -> new Color(0xf0fbff);
                };
                EffectConcepts.paint(g, cx, cy, cell, light, 15, 1, w -> walker(w));
                // the block breaks flat, as it was drawn: its facets fall to the ground at its feet and melt there
                double d = f < 0.08 ? 0 : (f - 0.08) / 0.92;
                if (d > 0) {
                    EffectConcepts.scorch(g, cx, cy, 0.35 * cell, melt, 0.35 * d * (1 - d) * 4);
                }
                SignConcepts.ice(g, cx, cy + EffectConcepts.up(0.3, cell), 0.36 * cell, ice, glint, 1, d, cy + 0.08 * cell);
            }
        }
    }

    /**
     * A shell's two rings: a bright one round its full-damage core, a fainter one round its edge, both settling in
     * quickly and fading with the blast.
     */
    static void reachRings(Graphics2D g, double f, double cx, double cy, double edge, Color c) {
        double settle = out(Math.min(1, f / 0.2));
        double fade = 1 - f;
        EffectConcepts.ring(g, cx, cy, edge * CORE * (0.75 + 0.25 * settle), c, 0.95 * fade);
        EffectConcepts.ring(g, cx, cy, edge * (0.85 + 0.15 * settle), c, 0.38 * fade);
    }

    /** A spell blast's rings: one runs out to the core and fades as it gets there, then one from the core to the edge. */
    static void spellRings(Graphics2D g, double f, double cx, double cy, double edge, Color c) {
        double inner = Math.min(1, f / 0.45);
        if (inner < 1) {
            EffectConcepts.ring(g, cx, cy, edge * CORE * out(inner), c, 1 - inner * inner);
        }
        double outer = Math.max(0, (f - 0.3) / 0.7);
        if (outer > 0 && outer < 1) {
            EffectConcepts.ring(g, cx, cy, edge * (CORE + (1 - CORE) * out(outer)), c, 0.8 * (1 - outer));
        }
    }

    private static Being walkerBody() {
        return EnemyBeings.of(td.ui.render.EnemyLook.CIRCLE).drawn(BeingPose.standing(td.ui.render.RankLook.GRUNT).withGait(0.3));
    }

    /** A stand-in for the game's walker, as a work: the impacts that land on an enemy are drawn on one. */
    private static void walker(Works w) {
        // nothing: the sheet paints the game's own walker under these moments
    }

    /** The shock on the walker at {@code f} through it, for a sheet that lays more over it. */
    static void shockOn(Graphics2D g, double f, double cx, double cy, double cell, SceneLight light, boolean bones) {
        shock(g, f, cx, cy, cell, light, bones);
    }

    private static void shock(Graphics2D g, double f, double cx, double cy, double cell, SceneLight light, boolean bones) {
        Being body = walkerBody();
        double radius = EffectConceptSheets.WALKER * cell;
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        BeingPainter.paint(g, body, Math.PI, radius, light, 77);
        double dark = f < 0.7 ? (Math.sin(f * 30) > 0 ? 1 : 0.6) : 1 - (f - 0.7) / 0.3;
        java.awt.Shape outline = BeingPainter.contour(body, Math.PI, radius, 77);
        EffectConcepts.flat(g, outline, new Color(0x101418), 0.85 * dark);
        java.awt.Stroke was = g.getStroke();
        g.setStroke(new java.awt.BasicStroke((float) (0.025 * cell)));
        g.setColor(EffectConcepts.alpha(new Color(0xc8d4ff), 0.8 * dark));
        g.draw(outline);
        g.setStroke(was);
        g.setTransform(before);
        // the bones, painted as a few pale masses inside the dark body
        EffectConcepts.paint(g, cx, cy, cell, light, 20, bones ? dark : 0, w -> {
            w.ball(0, 0.1, 0.46, 0.07, new Color(0xf0f0e8));
            w.lamp(-0.025, 0.16, 0.47, 0.016, new Color(0x101418));
            w.lamp(0.025, 0.16, 0.47, 0.016, new Color(0x101418));
            w.limb(0, 0.1, 0.38, 0.015, 0, 0.1, 0.12, 0.015, new Color(0xf0f0e8));
            for (int i = 0; i < 3; i++) {
                double z = 0.33 - 0.06 * i;
                w.limb(-0.08, 0.1, z, 0.01, 0.08, 0.1, z, 0.01, new Color(0xe0e0d8));
            }
        });
        if (f < 0.6) {
            for (int i = 0; i < 3; i++) {
                double a = i * 2.1 + f * 6;
                ShotConcepts.lightning(g, cx + Math.cos(a) * 0.12 * cell, cy - 0.3 * cell, cx + Math.cos(a) * 0.4 * cell,
                        cy - 0.3 * cell + Math.sin(a) * 0.25 * cell, new Color(0x8496ff), 0.012 * cell, 30 + i, 1 - f / 0.6);
            }
        }
    }

    private static void execution(Graphics2D g, double f, double cx, double cy, double cell, SceneLight light) {
        double gone = Math.max(0, (f - 0.3) / 0.7);
        Being body = EnemyBeings.of(td.ui.render.EnemyLook.CIRCLE).drawn(BeingPose.standing(td.ui.render.RankLook.GRUNT)
                .withDeath(gone));
        AffineTransform before = g.getTransform();
        Composite was = g.getComposite();
        g.translate(cx, cy);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - gone * gone)));
        BeingPainter.paint(g, body, Math.PI, EffectConceptSheets.WALKER * cell, light, 77);
        g.setComposite(was);
        g.setTransform(before);
        if (f < 0.55) {
            double sweep = Math.min(1, f / 0.35);
            double a = 1 - Math.max(0, (f - 0.35) / 0.2);
            java.awt.geom.Arc2D.Double blade = new java.awt.geom.Arc2D.Double(cx - 0.42 * cell, cy - 0.75 * cell, 0.84 * cell,
                    0.84 * cell, 160 - 150 * sweep, 70, java.awt.geom.Arc2D.OPEN);
            g.setStroke(new java.awt.BasicStroke((float) (0.07 * cell), java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g.setColor(EffectConcepts.alpha(new Color(0xff5a4a), 0.25 * a));
            g.draw(blade);
            g.setStroke(new java.awt.BasicStroke((float) (0.025 * cell), java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g.setColor(EffectConcepts.alpha(new Color(0xfff0e8), 0.95 * a));
            g.draw(blade);
        }
    }

    /** Used by the sheet to paint the game's walker under a moment that lands on one. */
    static void standing(Graphics2D g, double cx, double cy, double cell, SceneLight light) {
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        BeingPainter.paint(g, walkerBody(), Math.PI, EffectConceptSheets.WALKER * cell, light, 77);
        g.setTransform(before);
    }

    static boolean onAnEnemy(Kind kind) {
        return kind == Kind.CRIT || kind == Kind.SHIELD_POP || kind == Kind.THAW || kind == Kind.THAW_RUBY
                || kind == Kind.THAW_SHADE;
    }

    static Works none() {
        return EffectConcepts.works();
    }
}
