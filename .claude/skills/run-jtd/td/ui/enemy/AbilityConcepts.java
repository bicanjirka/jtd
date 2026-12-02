package td.ui.enemy;

import td.ui.being.*;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's enemy abilities: every caster winds up, the release in its family's colour
 * says what it did, and what it did shows on whoever it reaches. Lab code: a caster in the middle of a strip, two
 * allies beside it; {@code f} runs 0 to 1 through the cast.
 */
final class AbilityConcepts {

    static final Color HEAL = new Color(150, 222, 96);
    static final Color WARD = new Color(0xe8dc8a);
    /** A cast takes the colour of the effect it gives: a boon its boon's (Sprint's mint unless it says otherwise). */
    static final Color BOON = SignConcepts.Status.SPRINTING.color;
    static final Color HASTEN = SignConcepts.Status.HASTENED.color;
    /** Hiding gives the ghost: its pale grey. */
    static final Color HIDE = SignConcepts.HIDDEN;
    /** A shove is wind: the Gale's white-teal. */
    static final Color SHOVE = new Color(200, 240, 232);
    /** A rewind is the sands' glass: the Timekeeper's blue, deeper and more violet than the player's frost. */
    static final Color REWIND = new Color(146, 186, 238);
    static final Color SUMMON = new Color(0xc896ff);
    static final Color HEX = new Color(235, 90, 200);

    /** Every cast the sheet draws. */
    enum Cast {
        HEAL_SELF("Heal, on itself (Recover, Shed Skin, Hunker)", EnemyLook.MENDER, HEAL),
        HEAL_ALLIES("Heal, on allies (Mend, Last Rites)", EnemyLook.MENDER, HEAL),
        WARD_SELF("Ward, on itself (Brace, Bulwark, Stone Skin)", EnemyLook.SQUARE, WARD),
        WARD_ALLIES("Ward, on allies (Aegis, Ward, Shield Wall)", EnemyLook.WARDEN, WARD),
        BOON_SELF("Boon, on itself (Bolt, Sidestep, Charge)", EnemyLook.COURIER, BOON),
        BOON_ALLIES("Boon, on allies (Haste Field, Spell Ward, Command): here a haste, in Hasten's colour", EnemyLook.HERALD,
                HASTEN),
        HIDE("Hide (Fade, Shroud, Phase, Vanish): the ghost's grey", EnemyLook.GHOST, AbilityConcepts.HIDE),
        SUMMON("Summon (Reinforce, Swarm, Bond)", EnemyLook.KEEPER, AbilityConcepts.SUMMON),
        SHOVE("Shove (Gust): its allies pushed along, in the wind's white-teal", EnemyLook.GALE, AbilityConcepts.SHOVE),
        REWIND("Rewind, in the sands' glass", EnemyLook.TIMEKEEPER, AbilityConcepts.REWIND),
        HEX_TOWERS("Hex on towers (Thunderclap, Blinding Burst)", EnemyLook.THUNDER, HEX),
        SPLIT("On death: Split, Brood (no release today)", EnemyLook.GOLEM, AbilityConcepts.SUMMON),
        LAST_WARD("On death: Last Ward, Vengeance (no release today)", EnemyLook.MENDER, WARD),
        HATCH("Replacing itself: Hatch, Pupate, Reforge (no release today)", EnemyLook.WARDEN_EGG, AbilityConcepts.SUMMON);

        final String title;
        final EnemyLook caster;
        final Color color;
        final Family family;

        Cast(String title, EnemyLook caster, Color color) {
            this.title = title;
            this.caster = caster;
            this.color = color;
            this.family = switch (this.name()) {
                case "HEAL_SELF", "HEAL_ALLIES" -> Family.HEAL;
                case "WARD_SELF", "WARD_ALLIES", "LAST_WARD" -> Family.WARD;
                case "BOON_SELF", "BOON_ALLIES", "HIDE" -> Family.BOON;
                case "SHOVE" -> Family.SHOVE;
                case "REWIND" -> Family.REWIND;
                case "HEX_TOWERS" -> Family.HEX;
                default -> Family.SUMMON;
            };
        }
    }

    private AbilityConcepts() {
    }

    static double radius(EnemyLook look) {
        return switch (look) {
            case GOLEM, COLOSSUS, JUGGERNAUT, THUNDER -> 0.4;
            case SQUARE, WARDEN, KEEPER, TIMEKEEPER, GALE -> 0.34;
            case MITE -> 0.2;
            default -> 0.3;
        };
    }

    /** Paints an enemy; {@code cast} its wind-up (0 none), {@code death} how far gone, {@code a} its opacity. */
    static Shape enemy(Graphics2D g, EnemyLook look, double x, double y, double cell, SceneLight light, double cast, double death,
            double a, double facing) {
        BeingPose pose = BeingPose.standing(RankLook.GRUNT).withGait(0.25);
        if (cast > 0) {
            pose = pose.withCast(cast);
        }
        if (death > 0) {
            pose = pose.withDeath(death);
        }
        Being body = EnemyBeings.of(look).drawn(pose);
        double r = radius(look) * cell;
        AffineTransform before = g.getTransform();
        Composite was = g.getComposite();
        if (a < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(a, 0, 1)));
        }
        g.translate(x, y);
        BeingPainter.paint(g, body, facing, r, light, 77);
        Shape outline = BeingPainter.contour(body, facing, r, 77);
        g.setComposite(was);
        g.setTransform(before);
        return AffineTransform.getTranslateInstance(x, y).createTransformedShape(outline);
    }

    /** The seven cast families, each with today's ring shape. */
    enum Family {
        HEAL, WARD, BOON, SUMMON, SHOVE, REWIND, HEX
    }

    /**
     * A family's release ring at radius {@code r} on the ground, as today's shapes in the board's hand (a hairline over a
     * faint halo): Heal a ring and pluses, Ward a double ring, Boon a ring and spokes, Summon a ring drawn inward with
     * ticks pointing in, Shove three arcs, Rewind a ring of turning ticks, Hex a jagged ring. {@code s} runs 0 to 1.
     */
    static void familyRing(Graphics2D g, Family family, double cx, double cy, double r, Color c, double a, double s,
            double cell) {
        // the ring marks the ability's exact reach, so it is a true circle on the ground, as the board draws the ground
        double squash = 1;
        java.awt.geom.Path2D.Double marks = new java.awt.geom.Path2D.Double();
        switch (family) {
            case HEAL -> {
                ellipse(marks, cx, cy, r, squash);
                for (int i = 0; i < 4; i++) {
                    double ang = i * Math.PI / 2 + Math.PI / 4;
                    double px = cx + Math.cos(ang) * r;
                    double py = cy + Math.sin(ang) * r * squash;
                    double k = 0.07 * cell;
                    marks.moveTo(px - k, py);
                    marks.lineTo(px + k, py);
                    marks.moveTo(px, py - k);
                    marks.lineTo(px, py + k);
                }
            }
            case WARD -> {
                ellipse(marks, cx, cy, r, squash);
                ellipse(marks, cx, cy, r * 0.82, squash);
            }
            case BOON -> {
                ellipse(marks, cx, cy, r, squash);
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    marks.moveTo(cx + Math.cos(ang) * r * 1.06, cy + Math.sin(ang) * r * 1.06 * squash);
                    marks.lineTo(cx + Math.cos(ang) * r * 1.25, cy + Math.sin(ang) * r * 1.25 * squash);
                }
            }
            case SUMMON -> {
                double in = r * (1.2 - 0.5 * s);
                ellipse(marks, cx, cy, in, squash);
                for (int i = 0; i < 6; i++) {
                    double ang = i * Math.PI / 3 + 0.3;
                    marks.moveTo(cx + Math.cos(ang) * in * 1.25, cy + Math.sin(ang) * in * 1.25 * squash);
                    marks.lineTo(cx + Math.cos(ang) * in * 1.05, cy + Math.sin(ang) * in * 1.05 * squash);
                }
            }
            case SHOVE -> {
                for (int i = 0; i < 3; i++) {
                    double rr = r * (0.7 + 0.2 * i);
                    marks.append(new java.awt.geom.Arc2D.Double(cx - rr, cy - rr * squash, rr * 2, rr * 2 * squash, -40, 80,
                            java.awt.geom.Arc2D.OPEN), false);
                    marks.append(new java.awt.geom.Arc2D.Double(cx - rr, cy - rr * squash, rr * 2, rr * 2 * squash, 140, 80,
                            java.awt.geom.Arc2D.OPEN), false);
                }
            }
            case REWIND -> {
                for (int i = 0; i < 12; i++) {
                    double ang = i * Math.PI / 6 - s * 2;
                    double b = ang + 0.3;
                    marks.moveTo(cx + Math.cos(ang) * r, cy + Math.sin(ang) * r * squash);
                    marks.lineTo(cx + Math.cos(b) * r, cy + Math.sin(b) * r * squash);
                }
            }
            case HEX -> {
                int n = 18;
                for (int i = 0; i <= n; i++) {
                    double ang = i * Math.PI * 2 / n;
                    double rr = r * (i % 2 == 0 ? 1 : 0.86);
                    double px = cx + Math.cos(ang) * rr;
                    double py = cy + Math.sin(ang) * rr * squash;
                    if (i == 0) {
                        marks.moveTo(px, py);
                    } else {
                        marks.lineTo(px, py);
                    }
                }
            }
        }
        g.setStroke(new BasicStroke((float) Math.max(3, 0.08 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(c, 0.22 * a));
        g.draw(marks);
        g.setStroke(new BasicStroke((float) Math.max(1.2, 0.025 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(c, Color.WHITE, 0.3), a));
        g.draw(marks);
    }

    private static void ellipse(java.awt.geom.Path2D.Double path, double cx, double cy, double r, double squash) {
        path.append(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r * squash, r * 2, r * 2 * squash), false);
    }

    /**
     * Light of {@code c} along an outline's lit top, over it: the sign that something reached it. A crisp rim on the
     * outline, as a boon's, since a soft glow round the outline is a hex's aura.
     */
    static void rim(Graphics2D g, Shape outline, Color c, double a, double cell) {
        SignConcepts.crest(g, outline, c, a, cell);
    }

    /**
     * The cast at {@code f}: the wind-up gathers motes of its colour into the caster (to 0.4), the release (0.4 to 0.6)
     * and what it did (after).
     */
    static void paint(Graphics2D g, Cast cast, double f, double cx, double cy, double cell, SceneLight light, double t) {
        Color c = cast.color;
        double[][] allies = {{-1.15, 0.05}, {1.15, -0.05}};
        boolean deathCast = cast == Cast.SPLIT || cast == Cast.LAST_WARD || cast == Cast.HATCH;
        double windUp = deathCast ? 0 : Math.min(1, f / 0.4);
        double after = Math.max(0, (f - 0.4) / 0.6);
        double mid = MID;
        // the allies
        Shape[] near = new Shape[2];
        boolean withAllies = cast == Cast.HEAL_ALLIES || cast == Cast.WARD_ALLIES || cast == Cast.BOON_ALLIES || cast == Cast.SHOVE
                || cast == Cast.LAST_WARD || cast == Cast.HIDE;
        if (withAllies) {
            for (int i = 0; i < 2; i++) {
                double push = cast == Cast.SHOVE ? 0.45 * Math.min(1, after * 1.6) : 0;
                double ax = cx + (allies[i][0] - push) * cell;
                if (cast == Cast.SHOVE && after > 0 && after < 0.8) {
                    enemy(g, EnemyLook.CIRCLE, ax + 0.25 * cell, cy + allies[i][1] * cell, cell, light, 0, 0, 0.25, Math.PI);
                    EffectConcepts.paint(g, ax + 0.1 * cell, cy + allies[i][1] * cell, cell, light, 7, 0.6 * (1 - after),
                            w -> EffectConcepts.puff(w, 0, 0.05, 0, 0.07, EffectConcepts.DUST));
                }
                double ghost = cast == Cast.HIDE && after > 0.3 ? 1 - 0.65 * Math.min(1, (after - 0.3) * 3) : 1;
                near[i] = enemy(g, EnemyLook.CIRCLE, ax, cy + allies[i][1] * cell, cell, light, 0, 0, ghost,
                        Math.PI + (cast == Cast.SHOVE ? -0.25 * Math.sin(Math.min(1, after * 2) * Math.PI) : 0));
            }
        }
        // the caster
        double death = deathCast ? Math.min(1, f * 1.6) : 0;
        double casterAlpha = deathCast ? 1 - Math.max(0, f - 0.35) / 0.65 : cast == Cast.HIDE && after > 0.3 ? 0.35 : 1;
        if (cast == Cast.REWIND && after > 0) {
            // where it was: a ghost that slides back into it
            double back = 0.6 * (1 - after);
            enemy(g, cast.caster, cx + back * cell, cy, cell, light, 0, 0, 0.3 * (1 - after), Math.PI);
        }
        Shape body = cast == Cast.HATCH && f > 0.35 ? null : enemy(g, cast.caster, cx, cy, cell, light, windUp, death,
                casterAlpha, Math.PI);
        // the wind-up: motes of its colour drawn in, a glow gathering at its middle
        if (windUp > 0 && f < 0.42) {
            windUp(g, cx, cy, cell, light, c, windUp, t);
        }
        // the release: a bloom in its colour and its family's ring shape, kept from today, for every cast
        if (f >= 0.4 && f < 0.6) {
            // the ring grows to the ability's own reach, as today's
            double reach = switch (cast) {
                case HEAL_ALLIES -> 1.5;
                case WARD_ALLIES -> 1.2;
                case BOON_ALLIES -> 1.35;
                case SHOVE -> 1.8;
                case HEX_TOWERS -> 2.1;
                case SUMMON, SPLIT -> 0.8;
                default -> 0.45;
            };
            release(g, cast.family, c, (f - 0.4) / 0.2, reach, cx, cy, cell);
        }
        switch (cast) {
            case HEAL_SELF, HEAL_ALLIES, REWIND -> {
                Shape[] targets = cast == Cast.HEAL_ALLIES ? near : new Shape[] {body};
                double[] xs = cast == Cast.HEAL_ALLIES ? new double[] {allies[0][0], allies[1][0]} : new double[] {0};
                for (int i = 0; i < targets.length; i++) {
                    double ax = xs[i];
                    if (after > 0.1 && targets[i] != null) {
                        rim(g, targets[i], c, 1 - after, cell);
                        EffectConcepts.paint(g, cx + ax * cell, cy, cell, light, 2 + i, 1 - after * 0.6, w -> {
                            for (int k = 0; k < 4; k++) {
                                double rise = Math.min(1, after * 1.3 + k * 0.15);
                                w.flow((k - 1.5) * 0.08, 0.05, 0.2 + rise * 0.4, 0.02, (k - 1.5) * 0.08, 0.05, 0.45 + rise * 0.5, 0.004,
                                        mix(c, Color.WHITE, 0.45));
                            }
                        });
                    }
                    if (cast == Cast.HEAL_ALLIES && after > 0 && after < 0.45) {
                        double s = after / 0.45;
                        EffectConcepts.paint(g, cx, cy, cell, light, 4 + i, 1, w -> EffectConcepts.bead(w, ax * s, 0.02,
                                mid + 0.4 * Math.sin(s * Math.PI), 0.025, c));
                    }
                }
                if (cast == Cast.REWIND && after > 0) {
                    EffectConcepts.paint(g, cx, cy, cell, light, 5, 1 - after, w -> {
                        for (int k = 0; k < 8; k++) {
                            double a = -k * Math.PI / 4 - after * 4;
                            EffectConcepts.bead(w, Math.cos(a) * 0.4, Math.sin(a) * 0.2, mid, 0.014, new Color(0xf0d890));
                        }
                    });
                }
            }
            case WARD_SELF, WARD_ALLIES, LAST_WARD -> {
                boolean self = cast == Cast.WARD_SELF;
                for (int i = 0; i < (self ? 1 : 2); i++) {
                    double ax = self ? 0 : allies[i][0];
                    double s = self ? Math.min(1, after * 2.5) : Math.max(0, (after - 0.35) / 0.65);
                    if (!self && after > 0 && after < 0.4) {
                        double k = after / 0.4;
                        EffectConcepts.paint(g, cx, cy, cell, light, 6 + i, 1, w -> EffectConcepts.bead(w, ax * k, 0.02,
                                mid + 0.45 * Math.sin(k * Math.PI), 0.028, c));
                    }
                    if (s > 0) {
                        EffectConcepts.paint(g, cx + ax * cell, cy, cell, light, 8 + i, 1, w -> {
                            w.sheer(0, 0.04, 0.3, 0.36 * (0.5 + 0.5 * s), mix(c, Color.WHITE, 0.25), 0.2);
                            w.halo(0, 0.04, 0.3, 0.45, c, 0.4 * (1 - s));
                        });
                    }
                }
            }
            case BOON_SELF, BOON_ALLIES -> {
                if (after > 0) {
                    if (cast == Cast.BOON_SELF && body != null) {
                        rim(g, body, c, 1 - after * 0.5, cell);
                        g.setStroke(new BasicStroke((float) (0.022 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        for (int k = 0; k < 3; k++) {
                            double y = cy + EffectConcepts.up(0.15 + 0.15 * k, cell);
                            double x0 = cx + (0.35 + 0.25 * after) * cell;
                            g.setColor(alpha(c, 0.75 * (1 - after)));
                            g.draw(new java.awt.geom.Line2D.Double(x0, y, x0 + 0.3 * cell, y));
                        }
                    } else {
                        for (Shape ally : near) {
                            if (ally != null && after > 0.2) {
                                rim(g, ally, c, 1 - (after - 0.2) / 0.8 * 0.5, cell);
                            }
                        }
                    }
                }
            }
            case HIDE -> {
                if (after > 0) {
                    EffectConcepts.paint(g, cx, cy, cell, light, 9, 1 - after, w -> {
                        for (int k = 0; k < 4; k++) {
                            double a = k * Math.PI / 2 + after * 2;
                            EffectConcepts.puff(w, Math.cos(a) * 0.3 * (0.5 + after), Math.sin(a) * 0.15, 0.15, 0.08,
                                    new Color(0xc8ccd8));
                        }
                    });
                }
            }
            case SUMMON -> {
                if (after > 0) {
                    double sx = cx + 0.95 * cell;
                    double grow = Math.min(1, after * 1.6);
                    EffectConcepts.ring(g, sx, cy + 0.05 * cell, 0.32 * cell, c, 1 - after * 0.6);
                    EffectConcepts.glow(g, sx, cy, 0.4 * cell, c, 0.4 * (1 - after));
                    enemy(g, EnemyLook.CIRCLE, sx, cy + 0.05 * cell, cell, light, 0, 0, grow, Math.PI);
                    EffectConcepts.paint(g, sx, cy, cell, light, 10, 1 - after, w -> {
                        w.flow(0, 0.05, 0, 0.12 * (1 - grow) + 0.02, 0, 0.05, 1.2, 0.01, mix(c, Color.WHITE, 0.4));
                        EffectConcepts.puff(w, 0.1, 0.1, 0, 0.12, mix(c, Color.WHITE, 0.5));
                    });
                }
            }
            case SHOVE -> {
                if (after > 0 && after < 0.9) {
                    g.setStroke(new BasicStroke((float) (0.025 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int k = 0; k < 4; k++) {
                        double run = Math.min(1, after * 1.5 + k * 0.08);
                        double y = cy + (k - 1.5) * 0.18 * cell + EffectConcepts.up(0.2, cell);
                        for (int side = -1; side <= 1; side += 2) {
                            double x0 = cx + side * (0.3 + 1.0 * run) * cell;
                            java.awt.geom.Path2D.Double gust = new java.awt.geom.Path2D.Double();
                            gust.moveTo(x0 - 0.35 * cell, y);
                            gust.quadTo(x0 - 0.15 * cell, y - 0.06 * cell, x0, y);
                            g.setColor(alpha(mix(c, Color.WHITE, 0.4), 0.7 * (1 - after)));
                            g.draw(gust);
                        }
                    }
                }
            }
            case HEX_TOWERS -> {
                double tx = cx + 1.6 * cell;
                double ty = cy + 0.2 * cell;
                TowerConcepts.Pose aimed = TowerConcepts.Pose.at(2).aiming(Math.PI);
                Being struck = TowerConcepts.sniper(after > 0 ? SignalConcepts.guttering(aimed, t) : aimed);
                EffectConceptSheets.tower(g, struck, tx, ty, 0, 0, cell, light);
                if (after > 0) {
                    if (after < 0.4) {
                        ShotConcepts.lightning(g, cx, cy + EffectConcepts.up(0.5, cell), tx, ty + EffectConcepts.up(0.7, cell), c,
                                0.025 * cell, 9, 1 - after / 0.4);
                    }
                    // what it did: the struck tower jammed, as on the board
                    SignalConcepts.jammed(g, AffineTransform.getTranslateInstance(tx, ty).createTransformedShape(
                            BeingPainter.contour(struck, 0, cell, 11)), tx, cell, Math.min(1, after * 2) * 0.8, 0, t);
                }
            }
            case SPLIT -> {
                if (f > 0.35) {
                    double s = Math.min(1, (f - 0.35) / 0.4);
                    EffectConcepts.paint(g, cx, cy, cell, light, 12, 1 - s, w -> EffectConcepts.puff(w, 0, 0.05, 0.05, 0.2 * (0.6 + s),
                            EffectConcepts.DUST));
                    for (int k = -1; k <= 1; k += 2) {
                        enemy(g, EnemyLook.MITE, cx + k * 0.4 * s * cell, cy + 0.08 * cell, cell, light, 0, 0, Math.min(1, s * 1.5),
                                Math.PI);
                    }
                }
            }
            case HATCH -> {
                if (f > 0.35) {
                    double s = Math.min(1, (f - 0.35) / 0.4);
                    enemy(g, EnemyLook.WARDEN, cx, cy, cell, light, 0, 0, Math.min(1, s * 1.4), Math.PI);
                    EffectConcepts.paint(g, cx, cy, cell, light, 13, 1 - s * 0.7, w -> {
                        for (int k = -1; k <= 1; k += 2) {
                            w.plate(k * (0.25 + 0.15 * s), 0.12, 0.12, new double[] {0.1, 0, 0.04 * k}, new double[] {0, 0.02, 0.1}, 1.2,
                                    new Color(0xd8d0c0), new Color(0xa89880));
                        }
                        EffectConcepts.puff(w, 0, 0.1, 0.05, 0.16 * (1 - s) + 0.04, mix(c, Color.WHITE, 0.5));
                    });
                    EffectConcepts.glow(g, cx, cy + EffectConcepts.up(0.3, cell), 0.5 * cell, c, 0.5 * (1 - s));
                }
            }
            default -> {
            }
        }
    }

    /** Where on a caster its cast gathers, in cells above its ground point. */
    static final double MID = 0.32;

    /** A caster winding up {@code windUp} of the way (0 to 1): motes of its colour drawn in, a glow gathering at its middle. */
    static void windUp(Graphics2D g, double cx, double cy, double cell, SceneLight light, Color c, double windUp, double t) {
        EffectConcepts.paint(g, cx, cy, cell, light, 1, 1, w -> {
            for (int i = 0; i < 5; i++) {
                double a = i * Math.PI * 2 / 5 + t;
                double d = 0.32 * (1 - windUp) + 0.05;
                EffectConcepts.bead(w, Math.cos(a) * d, Math.sin(a) * d * 0.5, MID + Math.sin(a) * 0.1, 0.018, c);
            }
            // under a cell wide: a gathering on the caster, not a reach; the release is what goes out
            w.halo(0, 0.05, MID, 0.1 + 0.12 * windUp, c, 0.6 * windUp);
        });
    }

    /** A release {@code r} of the way out (0 to 1): a bloom in its colour and its family's ring growing to {@code reach}. */
    static void release(Graphics2D g, Family family, Color c, double r, double reach, double cx, double cy, double cell) {
        // the whole of it inside the release's beat: out to its reach early, gone by the beat's end, so no ring lingers
        // over what the cast did
        double grown = ImpactConcepts.out(r);
        EffectConcepts.glow(g, cx, cy + EffectConcepts.up(MID, cell), (0.3 + 0.3 * grown) * cell, c, 0.55 * (1 - r));
        familyRing(g, family, cx, cy, (0.3 + reach * grown) * cell, c, 0.9 * (1 - r), r, cell);
    }

    /** A support aura's swell at {@code f} of a breath, {@code reach} cells: a soft field and a hairline going out. */
    static void aura(Graphics2D g, double f, boolean selected, double cx, double cy, double reach, double cell, Color c) {
        if (selected) {
            EffectConcepts.ring(g, cx, cy, reach * cell, c, 0.7);
        } else if (f > 0.02 && f < 0.98) {
            EffectConcepts.glow(g, cx, cy, reach * cell * f, c, 0.08 * (1 - f));
            EffectConcepts.ring(g, cx, cy, reach * cell * f, c, 0.53 * Math.sin(f * Math.PI));
        }
    }

    /** A support aura breathing: a hairline swelling out to its reach, lighting the rims of the allies it covers. */
    static void breath(Graphics2D g, double f, boolean selected, double cx, double cy, double cell, SceneLight light, double t) {
        Color c = WARD;
        double reach = 1.6;
        double[][] allies = {{-1.2, 0.1}, {0.9, -0.35}, {1.35, 0.3}, {-2.3, 0}};
        double swell = selected ? 1 : f;
        double lit = selected ? 0.6 : Math.max(0, Math.sin(Math.min(1, f * 1.25) * Math.PI));
        aura(g, f, selected, cx, cy, reach, cell, c);
        for (double[] a : allies) {
            Shape s = enemy(g, EnemyLook.CIRCLE, cx + a[0] * cell, cy + a[1] * cell, cell, light, 0, 0, 1, Math.PI);
            boolean covered = Math.hypot(a[0], a[1]) <= reach;
            double reached = Math.hypot(a[0], a[1]) / reach;
            if (covered) {
                double on = selected ? 0.6 : swell >= reached ? lit : 0.15;
                rim(g, s, c, Math.max(0.15, on), cell);
            }
        }
        enemy(g, EnemyLook.WARDEN, cx, cy, cell, light, 0, 0, 1, Math.PI);
    }
}
