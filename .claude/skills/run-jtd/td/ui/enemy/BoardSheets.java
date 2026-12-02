package td.ui.enemy;

import td.board.BoardLight;
import td.ui.being.*;
import td.ui.enemy.SignConcepts.Detail;
import td.ui.enemy.SignConcepts.Sign;
import td.ui.enemy.SignConcepts.Status;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;
import td.ui.tower.TowerArtGame;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static td.ui.enemy.EffectConceptSheets.*;

/** The effects revamp's board sheets: shots, impacts, zones and tower moments. Lab code. */
final class BoardSheets {

    private BoardSheets() {
    }

    static BufferedImage shots() {
        List<Object> all = new ArrayList<>();
        all.add("Sniper: each round a short lit sliver with a soft wake in its colour");
        for (ShotConcepts.Round round : ShotConcepts.Round.values()) {
            String note = switch (round) {
                case PLAIN -> "brass sliver, warm wake";
                case CRIT -> "white-hot, a brighter halo";
                case FOURTH_SHOT -> "a heavier bolt, a red wake";
                case HOLLOW_POINT -> "an orange wake";
                case SILVER_ROUND -> "silver, glints left in its wake";
            };
            all.add(new Panel(round.name().charAt(0) + round.name().substring(1).toLowerCase().replace('_', ' '), note,
                    (g, cx, cy, cell, light, t) -> {
                        ShotConcepts.bullet(g, round, 1.2, -0.25, 0.55, 1, -0.32, cx, cy, cell, light);
                        ShotConcepts.bullet(g, round, 2.6, -0.7, 0.55, 1, -0.32, cx, cy, cell, light);
                    }));
        }
        all.add(new Panel("Ricochet", "the same round on a bowed hop", (g, cx, cy, cell, light, t) -> {
            walker(g, cx, cy, 0.7, -0.1, cell, light);
            java.awt.geom.QuadCurve2D.Double hop = new java.awt.geom.QuadCurve2D.Double(cx + 0.8 * cell, cy - 0.4 * cell,
                    cx + 1.8 * cell, cy - 1.6 * cell, cx + 2.9 * cell, cy - 0.6 * cell);
            g.setStroke(new BasicStroke((float) (0.02 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(EffectConcepts.alpha(new Color(0xe8d8a8), 0.3));
            g.draw(hop);
            ShotConcepts.bullet(g, ShotConcepts.Round.PLAIN, 2.55, -1.05, 0.55, 1, 0.55, cx, cy, cell, light);
        }));
        all.add(new Panel("Laser (Headhunter)", "a hairline over a faint halo, a dot on the elite", (g, cx, cy, cell, light, t) -> {
            walker(g, cx, cy, 2.9, -0.2, cell, light);
            ShotConcepts.laser(g, cx + 0.2 * cell, cy - 0.5 * cell, cx + 2.85 * cell, cy - 0.32 * cell, new Color(0xff5a4a), t);
        }));
        all.add("Burst, Stormcaller, Hexer: stones as stones, orbs as lamps, curses in their hex's colour");
        for (String kind : List.of("plain", "flint", "spiked", "hard", "charged")) {
            String note = switch (kind) {
                case "flint" -> "Flint Stones: a dark knapped shard";
                case "spiked" -> "Sharp Stones: set with spikes";
                case "hard" -> "Hard Stones: larger and darker";
                case "charged" -> "Arc's charged stone: a blue halo";
                default -> "a lit stone, its shadow under it";
            };
            all.add(new Panel("Stone, " + kind, note, (g, cx, cy, cell, light, t) -> {
                for (int i = 0; i < 3; i++) {
                    double sh = 0.25 + 0.3 * i;
                    double[] at = arc(0.4, 3.2, 1.3, sh);
                    ShotConcepts.shadow(g, at[0], -0.3, at[1], 0.05, cx, cy, cell);
                    double a = i == 2 ? 1 : 0.25 + 0.2 * i;
                    EffectConcepts.paint(g, cx, cy, cell, light, 40, a, w -> ShotConcepts.stone(w, kind, at[0], -0.3, at[1]));
                }
            }));
        }
        all.add(new Panel("Ball Lightning", "a pale lamp, a short tail, crackle", (g, cx, cy, cell, light, t) ->
                EffectConcepts.paint(g, cx, cy, cell, light, 41, 1, w -> ShotConcepts.orb(w, true, 1.8, -0.3, 0.8, 1, t))));
        all.add(new Panel("Arcane Orb", "a violet lamp, two motes round it", (g, cx, cy, cell, light, t) ->
                EffectConcepts.paint(g, cx, cy, cell, light, 42, 1, w -> ShotConcepts.orb(w, false, 1.8, -0.3, 0.8, 1, t))));
        for (ShotConcepts.Hex hex : ShotConcepts.Hex.values()) {
            String name = hex.name().charAt(0) + hex.name().substring(1).toLowerCase();
            String glyph = switch (hex) {
                case DOOM -> "the head that bites (R51)";
                case BLIGHT -> "a drop";
                case BACKLASH -> "a broken heart";
            };
            all.add(new Panel("Curse, " + name + "  (R36)", glyph + " in a dark kernel, a rune ring turning round it",
                    (g, cx, cy, cell, light, t) -> {
                        for (int i = 0; i < 2; i++) {
                            double[] at = arc(0.5, 3.1, 1.0, 0.45 + 0.35 * i);
                            ShotConcepts.curse(g, hex, hex.color, at[0], -0.3, at[1], 1, t * 2.4 + i * 0.9, i == 1 ? 1 : 0.35,
                                    cx, cy, cell, light, 43);
                        }
                    }));
        }
        all.add(new Panel("Curses without their colour  (R36)", "the glyph tells the hex where the colour can't; 3.5x, then 1x",
                (g, cx, cy, cell, light, t) -> {
                    ShotConcepts.Hex[] all3 = ShotConcepts.Hex.values();
                    for (int i = 0; i < all3.length; i++) {
                        ShotConcepts.curse(g, all3[i], new Color(0xa8a8b0), 0.75 + i * 0.95, -0.3, 0.75, 1, t * 2.4 + i, 1, cx,
                                cy, cell, light, 43);
                        ShotConcepts.curse(g, all3[i], new Color(0xa8a8b0), 2.6 + i * 0.9, -0.2, 0.3, 1, t * 2.4 + i, 1, cx,
                                cy, EffectConceptSheets.CELL, light, 43);
                    }
                }));
        all.add(new Panel("The three curses, 3.5x then 1x  (R51)", "Doom, Blight, Backlash side by side at both sizes",
                (g, cx, cy, cell, light, t) -> {
                    ShotConcepts.Hex[] all3 = ShotConcepts.Hex.values();
                    for (int i = 0; i < all3.length; i++) {
                        ShotConcepts.curse(g, all3[i], all3[i].color, 0.75 + i * 0.95, -0.3, 0.75, 1, t * 2.4 + i, 1, cx, cy,
                                cell, light, 43);
                        double small = EffectConceptSheets.CELL;
                        ShotConcepts.curse(g, all3[i], all3[i].color, 2.6 + i * 0.9, -0.2, 0.3, 1, t * 2.4 + i, 1, cx, cy,
                                small, light, 43);
                    }
                }));
        all.add(new Panel("Sparks and souls flying home", "a lamp bead with a short tail", (g, cx, cy, cell, light, t) -> {
            for (int k = 0; k < 3; k++) {
                int i = k;
                double x = 0.8 + i * 0.85;
                Color c = i == 1 ? new Color(0xb88ae8) : new Color(0x8496ff);
                EffectConcepts.paint(g, cx, cy, cell, light, 44 + i, 1, w -> {
                    EffectConcepts.bead(w, x, -0.4 + 0.12 * i, 0.6, 0.025, c);
                    w.flow(x + 0.02, -0.4 + 0.12 * i, 0.6, 0.016, x + 0.24, -0.4 + 0.12 * i, 0.66, 0.003, EffectConcepts.mix(c,
                            Color.WHITE, 0.3));
                });
            }
        }));
        all.add(new Panel("Chain lightning", "flat ribbons of a few straight segments", (g, cx, cy, cell, light, t) -> {
            double[][] at = {{0.5, -0.1}, {1.6, -0.55}, {2.8, -0.05}};
            for (double[] p : at) {
                walker(g, cx, cy, p[0], p[1], cell, light);
            }
            for (int i = 0; i < 2; i++) {
                ShotConcepts.lightning(g, cx + at[i][0] * cell, cy + at[i][1] * cell - 0.22 * cell, cx + at[i + 1][0] * cell,
                        cy + at[i + 1][1] * cell - 0.22 * cell, new Color(0x8496ff), 0.03 * cell, 11 + i, 1);
            }
        }));
        all.add(new Panel("Thunderstrike", "one broad stroke from a small storm", (g, cx, cy, cell, light, t) -> {
            walker(g, cx, cy, 1.7, -0.1, cell, light);
            EffectConcepts.glow(g, cx + 1.7 * cell, cy - 0.1 * cell, 0.5 * cell, new Color(0x8496ff), 0.5);
            ShotConcepts.lightning(g, cx + 1.55 * cell, cy - 0.92 * cell, cx + 1.7 * cell, cy - 0.3 * cell, new Color(0x8496ff),
                    0.07 * cell, 5, 1);
            EffectConcepts.paint(g, cx, cy, cell, light, 45, 1, w -> {
                EffectConcepts.puff(w, 1.35, -0.1, 2.3, 0.26, new Color(0x4a5068));
                EffectConcepts.puff(w, 1.8, -0.1, 2.35, 0.3, new Color(0x565c78));
            });
        }));
        all.add("Mortar: every shell kind a shell with its colour band, and a trail of a few painted puffs in its colour");
        for (ShotConcepts.Shell shell : ShotConcepts.Shell.values()) {
            String note = switch (shell) {
                case NORMAL -> "iron, a faint puff or two";
                case HEAVY -> "larger, a bright band";
                case NUKE -> "hazard band and glow, green-grey puffs";
                case NAPALM -> "flame tongues, then smoke";
                case TAR -> "glossy, drips falling";
                case CRYO -> "frost puffs and specks of ice";
                case FLARE -> "a lit spark, a golden trail";
            };
            all.add(new Panel(shell.name().charAt(0) + shell.name().substring(1).toLowerCase(), note,
                    (g, cx, cy, cell, light, t) -> {
                        double s0 = 0.52;
                        double[] at = arc(0.3, 3.3, 1.6, s0);
                        double[] gaps = {0.07, 0.12, 0.19, 0.28};
                        double[][] behind = new double[gaps.length][];
                        for (int i = 0; i < gaps.length; i++) {
                            behind[i] = arc(0.3, 3.3, 1.6, s0 - gaps[i]);
                            behind[i][1] += 0.04 * i * i;
                        }
                        ShotConcepts.shadow(g, at[0], -0.3, at[1], 0.06, cx, cy, cell);
                        ShotConcepts.trail(g, shell, behind, cx, cy, cell, light, t);
                        double size = shell == ShotConcepts.Shell.HEAVY || shell == ShotConcepts.Shell.NUKE ? 1.3 : 1;
                        EffectConcepts.paint(g, cx, cy, cell, light, 46, 1,
                                w -> ShotConcepts.shell(w, shell, at[0], 0, at[1], 1, -0.15, size));
                    }));
        }
        for (ShotConcepts.Shell share : List.of(ShotConcepts.Shell.NAPALM, ShotConcepts.Shell.CRYO, ShotConcepts.Shell.TAR)) {
            String name = share.name().charAt(0) + share.name().substring(1).toLowerCase();
            all.add(new Panel("Normal carrying a " + name + " share  (R39)", "its iron body, a thinner trail of the payload",
                    (g, cx, cy, cell, light, t) -> {
                        double s0 = 0.52;
                        double[] at = arc(0.3, 3.3, 1.6, s0);
                        double[] gaps = {0.07, 0.12, 0.19, 0.28};
                        double[][] behind = new double[gaps.length][];
                        for (int i = 0; i < gaps.length; i++) {
                            behind[i] = arc(0.3, 3.3, 1.6, s0 - gaps[i]);
                            behind[i][1] += 0.04 * i * i;
                        }
                        ShotConcepts.shadow(g, at[0], -0.3, at[1], 0.06, cx, cy, cell);
                        ShotConcepts.trail(g, share, behind, cx, cy, cell, light, t, 0.6);
                        EffectConcepts.paint(g, cx, cy, cell, light, 46, 1,
                                w -> ShotConcepts.shell(w, ShotConcepts.Shell.NORMAL, at[0], 0, at[1], 1, -0.15, 1));
                    }));
        }
        all.add(new Panel("Fast shell  (R39)", "faster than base speed, no trail: a soft streak along its arc",
                (g, cx, cy, cell, light, t) -> {
                    double s0 = 0.55;
                    double[] at = arc(0.3, 3.3, 1.6, s0);
                    ShotConcepts.shadow(g, at[0], -0.3, at[1], 0.06, cx, cy, cell);
                    double hx = cx + at[0] * cell;
                    double hy = cy + EffectConcepts.up(at[1], cell);
                    double px = hx;
                    double py = hy;
                    for (int i = 1; i <= 6; i++) {
                        double[] back = arc(0.3, 3.3, 1.6, s0 - 0.04 * i);
                        double bx = cx + back[0] * cell;
                        double by = cy + EffectConcepts.up(back[1], cell);
                        ShotConcepts.wake(g, bx, by, px, py, 0.05 * cell * (1 - (i - 1) / 6.0), new Color(0xb8bcc8),
                                0.9 * (1 - (i - 1) / 6.0));
                        px = bx;
                        py = by;
                    }
                    EffectConcepts.paint(g, cx, cy, cell, light, 46, 1,
                            w -> ShotConcepts.shell(w, ShotConcepts.Shell.NORMAL, at[0], 0, at[1], 1, -0.15, 1));
                }));
        all.add("Beacon: what it uncovers and what it holds  (R39)");
        all.add(new Panel("Reveal ray  (R39)", "a hairline to the enemy just uncovered, fading; an older one fainter",
                (g, cx, cy, cell, light, t) -> {
                    double bx = 0.55;
                    tower(g, TowerConcepts.beacon(TowerConcepts.Pose.at(2)), cx, cy, bx, -0.15, cell, light);
                    double lx = cx + bx * cell;
                    double ly = cy - 0.15 * cell + EffectConcepts.up(0.95, cell);
                    walker(g, cx, cy, 2.55, -0.55, cell, light);
                    walker(g, cx, cy, 2.95, 0.05, cell, light);
                    ShotConcepts.revealRay(g, lx, ly, cx + 2.55 * cell, cy - 0.55 * cell - 0.12 * cell, cell, 1);
                    ShotConcepts.revealRay(g, lx, ly, cx + 2.95 * cell, cy + 0.05 * cell - 0.12 * cell, cell, 0.35);
                }));
        all.add(new Panel("Spotlight  (R39)", "a steady soft beam on the enemy the Beacon holds (white, ember, gold by pick)",
                (g, cx, cy, cell, light, t) -> {
                    double bx = 0.55;
                    double ex = 2.7;
                    double ey = -0.25;
                    double aim = Math.atan2(ey + 0.15, ex - bx);
                    walker(g, cx, cy, ex, ey, cell, light);
                    tower(g, TowerConcepts.beacon(TowerConcepts.Pose.at(2).aiming(aim)), cx, cy, bx, -0.15, cell, light);
                    ShotConcepts.spotlight(g, cx + bx * cell + 0.1 * cell, cy - 0.15 * cell + EffectConcepts.up(0.95, cell),
                            cx + ex * cell, cy + ey * cell, cell, new Color(255, 236, 170));
                    walker(g, cx, cy, ex, ey, cell, light);
                }));
        all.add("Aerie: missiles as small crystals like the spire, Shade's as pale wisps; a trail of a few puffs");
        for (String kind : List.of("frost", "ruby", "shade")) {
            all.add(new Panel(kind.substring(0, 1).toUpperCase() + kind.substring(1) + " missile",
                    kind.equals("shade") ? "a pale wisp with a dark kernel" : "a faceted crystal dart", (g, cx, cy, cell, light, t) -> {
                        for (int k = 4; k >= 1; k--) {
                            int i = k;
                            double x = 1.9 - 0.2 * i;
                            double y = -0.4 + 0.05 * i * i * 0.3;
                            Color puff = kind.equals("ruby") ? new Color(0xe8a0a8) : kind.equals("shade") ? new Color(0x6a6e80)
                                    : new Color(0xe0f4ff);
                            EffectConcepts.paint(g, cx, cy, cell, light, 50 + i, 0.55 * (1 - i / 5.0),
                                    w -> EffectConcepts.puff(w, x, y, 0.55, 0.03 + 0.012 * i, puff));
                        }
                        ShotConcepts.shadow(g, 2.0, -0.1, 0.6, 0.04, cx, cy, cell);
                        EffectConcepts.paint(g, cx, cy, cell, light, 55, 1, w -> ShotConcepts.missile(w, kind, 2.05, -0.4, 0.6, 1, 0));
                    }));
        }
        all.add(new Panel("Fragments: shrapnel, shatter", "slivers of their material flying out", (g, cx, cy, cell, light, t) -> {
            EffectConcepts.paint(g, cx, cy, cell, light, 56, 1, w -> {
                for (int i = 0; i < 7; i++) {
                    double a = i * Math.PI * 2 / 7 + 0.2;
                    double x = 1.0 + Math.cos(a) * 0.4;
                    double y = -0.3 + Math.sin(a) * 0.2;
                    EffectConcepts.sliver(w, x, y, 0.35 + Math.sin(a) * 0.15, x + Math.cos(a) * 0.12, y + Math.sin(a) * 0.06,
                            0.4 + Math.sin(a) * 0.2, 0.014, new Color(0x9098a8));
                }
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI * 2 / 6;
                    double x = 2.5 + Math.cos(a) * 0.35;
                    double y = -0.3 + Math.sin(a) * 0.18;
                    EffectConcepts.shard(w, x, y, 0.3, 0.09, 0.025, 0.8, a, new Color(0x9fdcf2));
                }
            });
        }));
        return panels("Shots in flight, proposed (3.5x, Iron Crossing). Ghosts show travel; the game draws one position a frame",
                3.5, 380, 190, 3, all);
    }

    static BufferedImage zones() {
        List<Object> all = new ArrayList<>();
        all.add("Payload grounds and the enemies' grounds: the field keeps its rule; what stands on it is painted, no icons");
        for (ZoneConcepts.Zone zone : ZoneConcepts.Zone.values()) {
            if (zone == ZoneConcepts.Zone.FIELD) {
                all.add("The Obelisk's fields, the Aerie's Ice Wake and the Beacon's light, in the same hand");
            }
            all.add(new Panel(zone.title, zone.note, (g, cx, cy, cell, light, t) -> {
                ZoneConcepts.paint(g, zone, cx + 1.8 * cell, cy - 0.45 * cell, zone.ordinal() >= ZoneConcepts.Zone.FIELD.ordinal()
                        ? 1.25 : 0.95, cell, light, t);
                if (zone == ZoneConcepts.Zone.BLINDING) {
                    // a tower standing in it: its lamp gutters
                    Being blinded = TowerConcepts.sniper(SignalConcepts.guttering(TowerConcepts.Pose.at(1), t));
                    EffectConceptSheets.tower(g, blinded, cx + 1.8 * cell, cy - 0.45 * cell, 0.25, 0.1, cell, light);
                    SignalConcepts.gutter(g, java.awt.geom.AffineTransform.getTranslateInstance(cx + 2.05 * cell, cy - 0.35 * cell)
                            .createTransformedShape(BeingPainter.contour(blinded, 0, cell, 11)), cell, SignalConcepts.flare(t));
                }
            }));
        }
        all.add("Sundial  (R38): a plain stone with the Sundial node; the shadow shows only while the stone casts it, reaches past the field, fades as its share runs out");
        all.add(new Panel("Sundial, quiet", "not casting: no shadow at all", (g, cx, cy, cell, light, t) ->
                ZoneConcepts.sundialFrame(g, cx + 1.8 * cell, cy - 0.65 * cell, 1.1, cell, light, t, 0, 1, false)));
        all.add(new Panel("Sundial, casting", "past the field, a lit line on its leading side", (g, cx, cy, cell, light, t) ->
                ZoneConcepts.sundialFrame(g, cx + 1.3 * cell, cy - 0.75 * cell, 1.1, cell, light, t, 0.25, 1, true)));
        all.add(new Panel("Sundial, turned on", "the shadow follows the hit as it turns", (g, cx, cy, cell, light, t) ->
                ZoneConcepts.sundialFrame(g, cx + 1.3 * cell, cy - 0.85 * cell, 1.1, cell, light, t, 0.75, 0.5, true)));
        all.add(new Panel("Sundial, share running out", "fading over the last of its share, then gone", (g, cx, cy, cell, light, t) ->
                ZoneConcepts.sundialFrame(g, cx + 1.3 * cell, cy - 0.85 * cell, 1.1, cell, light, t, 1.2, 0.1, true)));
        all.add("Fields merging and zones running out  (R41)");
        all.add(new Panel("Two Wards, one rune line  (R41)", "overlapping silencing fields traced as one outline",
                (g, cx, cy, cell, light, t) -> ZoneConcepts.mergedWards(g, new double[][] {
                        {cx + 1.05 * cell, cy - 0.75 * cell}, {cx + 2.6 * cell, cy - 0.65 * cell}}, 1.0, cell, light, t)));
        all.add(new Panel("A zone running out  (R41)", "it shrinks away over the last quarter of its life (Tar)",
                (g, cx, cy, cell, light, t) -> {
                    double[] left = {0.4, 0.25, 0.14, 0.05};
                    for (int i = 0; i < left.length; i++) {
                        double fade = Math.min(1, left[i] / 0.25);
                        double x = cx + (0.5 + i * 0.9) * cell;
                        double y = cy - 0.8 * cell;
                        if (fade > 0.02) {
                            ZoneConcepts.paint(g, ZoneConcepts.Zone.TAR, x, y, 0.42 * fade, cell, light, t);
                        }
                        label(g, Math.round(left[i] * 100) + "% left", (int) (x - 0.3 * cell), (int) (y + 0.75 * cell));
                    }
                }));
        all.add("Prism  (R33): the light's edge leans to each lit tower's mark at its bearing; lit enemies carry the marks; light eases in at the edge");
        List<ZoneConcepts.LitTower> lit = List.of(
                new ZoneConcepts.LitTower(-2.4, 1.45, TowerConcepts.BURST, new Color(235, 80, 150), TowerConcepts::burst),
                new ZoneConcepts.LitTower(-0.35, 1.55, TowerConcepts.AERIE, new Color(220, 120, 255), TowerConcepts::aerie),
                new ZoneConcepts.LitTower(1.75, 1.5, TowerConcepts.SNIPER, new Color(190, 190, 200), TowerConcepts::sniper));
        all.add(new Panel("Prism, the edge as it stirs  (1.25x, R33)", "pink toward the Burst, violet the Aerie, grey the Sniper",
                (g, cx, cy, cell, light, t) -> ZoneConcepts.prismEdge(g, cx + 145, cy - 58, 2.5, cell * 0.5, light, t, lit)));
        all.add(new Panel("Prism, lit enemies  (2.5x, R33)", "the Beacon off to the lower left; dim just inside the edge, unlit past it",
                (g, cx, cy, cell, light, t) -> {
                    double bx = cx - 40;
                    double by = cy + 20;
                    double r = 2.5 * cell;
                    EffectConcepts.glow(g, bx, by, r, new Color(0xffe0a0), 0.2);
                    EffectConcepts.ring(g, bx, by, r, new Color(0xffe0a0), 0.3);
                    List<Color> marks = lit.stream().map(ZoneConcepts.LitTower::mark).toList();
                    double[][] at = {{-0.7, 1.4}, {-0.4, 2.42}, {-0.15, 2.9}};
                    for (double[] p : at) {
                        double depth = Math.clamp((2.5 - p[1]) / 0.3, 0, 1);
                        ZoneConcepts.prismLit(g, bx + Math.cos(p[0]) * p[1] * cell, by + Math.sin(p[0]) * p[1] * cell, cell, light,
                                depth * depth * (3 - 2 * depth), marks);
                    }
                }));
        return panels("Ground zones, proposed (2.5x, Iron Crossing)", 2.5, 290, 210, 4, all);
    }

    private static void bird(TowerConcepts.Works w, double x, double y, double z, double wing, Color body, Color wings) {
        double lift = 0.13 * wing;
        for (int side = -1; side <= 1; side += 2) {
            w.plate(x + side * 0.055, y, z + lift * 0.5, new double[] {side * 0.05, 0, lift}, new double[] {0, 0.022, 0}, 2,
                    wings, mix(wings, Color.WHITE, 0.3));
        }
        EffectConcepts.bead(w, x, y, z, 0.022, body);
        EffectConcepts.bead(w, x + 0.03, y, z + 0.008, 0.012, body);
    }

    static BufferedImage moments() {
        List<Object> all = new ArrayList<>();
        Color brass = new Color(0xd8b05a);
        all.add("The tower moments the tower revamp keeps, repainted: ghosts show where a thing travels across frames");
        all.add(new Panel("Sniper casing", "a brass casing kicked out, tumbling, lying a moment, gone", (g, cx, cy, cell, light, t) -> {
            tower(g, TowerConcepts.sniper(TowerConcepts.Pose.at(2).aiming(0).thrown(0.6)), cx, cy, 0.9, -0.2, cell, light);
            for (int i = 0; i < 6; i++) {
                double s = i / 5.0;
                double[] a = arc(0.35, 1.9, 0.45, s);
                double z = 0.42 * (1 - s) + a[1];
                double spin = s * 5;
                int k = i;
                EffectConcepts.paint(g, cx + 0.9 * cell, cy - 0.2 * cell, cell, light, 50 + i, i == 5 ? 0.6 : 0.35 + 0.13 * i,
                        w -> EffectConcepts.sliver(w, a[0] - 0.06 * Math.cos(spin), 0.25 * s, z - 0.06 * Math.sin(spin) * (k == 5 ? 0 : 1),
                                a[0] + 0.06 * Math.cos(spin), 0.25 * s, z + 0.06 * Math.sin(spin) * (k == 5 ? 0 : 1), 0.028, brass));
            }
        }));
        all.add(new Panel("Carried shell", "the next shell in the loader arm, its band catching the light",
                (g, cx, cy, cell, light, t) -> {
                    tower(g, TowerConcepts.mortar(TowerConcepts.Pose.at(2).aiming(-0.4).reloading(0.5)), cx, cy, 1.6, -0.2, cell,
                            light);
                    EffectConcepts.paint(g, cx + 1.6 * cell, cy - 0.2 * cell, cell, light, 60, 1, w -> {
                        w.limb(0.25, 0.15, 0.2, 0.025, 0.42, 0.2, 0.42, 0.02, new Color(0x5a5048));
                        ShotConcepts.shell(w, ShotConcepts.Shell.NORMAL, 0.42, 0.2, 0.5, 0, 1, 1.8);
                    });
                    tower(g, TowerConcepts.mortar(TowerConcepts.Pose.at(2).aiming(-0.4).reloading(0.5)), cx, cy, 4.0, -0.2, cell,
                            light);
                    EffectConcepts.paint(g, cx + 4.0 * cell, cy - 0.2 * cell, cell, light, 61, 1, w -> {
                        w.limb(0.25, 0.15, 0.2, 0.025, 0.42, 0.2, 0.42, 0.02, new Color(0x5a5048));
                        ShotConcepts.shell(w, ShotConcepts.Shell.HEAVY, 0.42, 0.2, 0.5, 0, 1, 1.8);
                    });
                }));
        all.add(new Panel("Frenzy embers", "a few flecks rising off the barrels and going out", (g, cx, cy, cell, light, t) -> {
            tower(g, TowerConcepts.burst(TowerConcepts.Pose.at(2).aiming(0.3)), cx, cy, 2.4, -0.2, cell, light);
            EffectConcepts.paint(g, cx + 2.4 * cell, cy - 0.2 * cell, cell, light, 70, 1, w -> {
                for (int i = 0; i < 7; i++) {
                    double rise = (i * 0.37 + t * 0.2) % 1;
                    double x = 0.15 + 0.2 * Math.sin(i * 2.1) + 0.12 * rise;
                    EffectConcepts.bead(w, x, 0.1 * Math.cos(i * 1.3), 0.4 + rise * 0.7, 0.026 * (1 - 0.5 * rise),
                            mix(EffectConcepts.FIRE_HOT, EffectConcepts.FIRE_DEEP, rise));
                    w.halo(x, 0.1 * Math.cos(i * 1.3), 0.4 + rise * 0.7, 0.08, EffectConcepts.FIRE, 0.6 * (1 - rise));
                }
            });
        }));
        all.add(new Panel("Muzzle smoke", "fresh, rising, thinning: three painted puffs, no outline",
                (g, cx, cy, cell, light, t) -> {
                    for (int f = 0; f < 3; f++) {
                        double x = 0.8 + f * 1.75;
                        int k = f;
                        tower(g, TowerConcepts.sniper(TowerConcepts.Pose.at(2).aiming(-0.3)), cx, cy, x, -0.2, cell, light);
                        EffectConcepts.paint(g, cx + x * cell, cy - 0.2 * cell, cell, light, 80 + f, 0.8 - 0.25 * f, w -> {
                            for (int i = 0; i < 3; i++) {
                                EffectConcepts.puff(w, 0.58 + 0.08 * i + 0.05 * k, -0.17 - 0.03 * i, 0.5 + 0.12 * k + 0.04 * i,
                                        0.06 + 0.035 * k, mix(EffectConcepts.STEAM, EffectConcepts.SMOKE, 0.3));
                            }
                        });
                    }
                }));
        return panels("Tower moments, proposed (2.5x, Iron Crossing)", 2.5, 420, 230, 3, all);
    }

    // ------------------------------------------------------------------ the Aerie's birds and nest

    static BufferedImage birds() {
        List<Object> all = new ArrayList<>();
        all.add("Birds, seen from above as today's: today's game, the third review's, and proposed, each in its wing poses (3x, poses enlarged)");
        all.add(new Panel("Today's game", "stroked wings and a slim body, turned along the heading",
                (g, cx, cy, cell, light, t) -> {
                    for (int i = 0; i < 2; i++) {
                        TowerArtGame.paintBirds(g, "terns", 3, cx + (1.1 + 2.1 * i) * cell, cy - 0.2 * cell, cell * 1.6,
                                1.3 + i * 0.9, 7 + i);
                    }
                }));
        all.add(new Panel("Third review", "lit diamond wings round a glowing bead: they read as glyphs",
                (g, cx, cy, cell, light, t) -> {
                    double[] poses = {1, 0, -1, 0.3};
                    for (int i = 0; i < poses.length; i++) {
                        double wing = poses[i];
                        EffectConcepts.paint(g, cx + (0.6 + i * 1.0) * cell, cy - 0.9 * cell, cell * 2, light, 90 + i, 1,
                                w -> bird(w, 0, 0, 0.45, wing, new Color(0xe8ecf0), new Color(0xc8d4e0)));
                    }
                }));
        all.add(new Panel("Proposed, terns", "up, level, down, gliding: flat tones, darker trailing feathers, a black cap",
                (g, cx, cy, cell, light, t) -> {
                    double[] poses = {1, 0, -1, 0.15};
                    for (int i = 0; i < poses.length; i++) {
                        AerieConcepts.bird(g, AerieConcepts.Flock.TERNS, cx + (0.6 + i * 1.0) * cell, cy - 0.9 * cell,
                                -Math.PI / 2 + 0.3, poses[i], AerieConcepts.Flock.TERNS.span * cell * 2.2, 1);
                    }
                }));
        all.add("Proposed, each flock in its four wing poses: terns Frost, embers Ruby, crows Shade, eagles the White tower (5x)");
        for (AerieConcepts.Flock flock : AerieConcepts.Flock.values()) {
            String note = switch (flock) {
                case TERNS -> "pale, slender pointed wings, forked tail, black cap";
                case EMBERS -> "small, glowing, a few sparks behind";
                case CROWS -> "slate, fingered wingtips, a wedge of tail";
                case EAGLES -> "broad wings, fingered, a fan tail, white head; mostly gliding";
            };
            String name = flock.name().charAt(0) + flock.name().substring(1).toLowerCase();
            all.add(new Panel(name, note, (g, cx, cy, cell, light, t) -> {
                double[] poses = flock == AerieConcepts.Flock.EAGLES ? new double[] {0.15, 0.6, 0.15, -0.5}
                        : new double[] {1, 0, -1, 0.15};
                for (int i = 0; i < poses.length; i++) {
                    AerieConcepts.bird(g, flock, cx + (0.6 + i * 1.0) * cell, cy - 0.9 * cell, -Math.PI / 2 + 0.3 * (i % 2 == 0 ? 1 : -1),
                            poses[i], flock.span * cell * 2.2 * (flock == AerieConcepts.Flock.EAGLES ? 0.75 : 1), 1);
                }
            }));
        }
        all.add("Larger, so fewer, and always there: they circle on while the tower fights (2x; Tier I, II, III; then 1x)");
        int[] tiers = {1, 2, 3};
        for (int tier : tiers) {
            all.add(new Panel("Terns at Tier " + "I".repeat(tier), AerieConcepts.Flock.TERNS.count(tier) + " (today "
                    + TowerArtGame.birdCount("terns", tier) + ")", (g, cx, cy, cell, light, t) -> {
                        double c2 = CELL * 2;
                        double x = cx + 2.6 * c2;
                        double y = cy - 0.05 * c2;
                        TowerConcepts.Pose pose = TowerConcepts.Pose.at(tier);
                        tower(g, TowerConcepts.aerie(pose), x, y, 0, 0, c2, light);
                        AerieConcepts.flock(g, AerieConcepts.Flock.TERNS, AerieConcepts.Flock.TERNS.count(tier), x,
                                y + EffectConcepts.up(TowerConcepts.aerieNest(pose).top(), c2), y, c2, t + tier);
                    }));
        }
        all.add(new Panel("At 1x, a row of Aeries at Tier III", "terns, embers and crows over their towers",
                (g, cx, cy, cell, light, t) -> {
                    double c1 = CELL;
                    TowerConcepts.Pose pose = TowerConcepts.Pose.at(3);
                    Object[][] row = {{(java.util.function.Function<TowerConcepts.Pose, Being>) TowerConcepts::aerie,
                            TowerConcepts.aerieNest(pose), AerieConcepts.Flock.TERNS},
                            {(java.util.function.Function<TowerConcepts.Pose, Being>) TowerConcepts::ruby, TowerConcepts.rubyNest(pose),
                                    AerieConcepts.Flock.EMBERS},
                            {(java.util.function.Function<TowerConcepts.Pose, Being>) TowerConcepts::shade, TowerConcepts.shadeNest(pose),
                                    AerieConcepts.Flock.CROWS}};
                    for (int i = 0; i < row.length; i++) {
                        @SuppressWarnings("unchecked")
                        java.util.function.Function<TowerConcepts.Pose, Being> design =
                                (java.util.function.Function<TowerConcepts.Pose, Being>) row[i][0];
                        AerieConcepts.Flock flock = (AerieConcepts.Flock) row[i][2];
                        double x = cx + (1.2 + 3.2 * i) * c1 * 1.25;
                        double y = cy - 0.1 * cell;
                        tower(g, design.apply(pose), x, y, 0, 0, c1, light);
                        AerieConcepts.flock(g, flock, flock.count(3), x,
                                y + EffectConcepts.up(((TowerConcepts.Nest) row[i][1]).top(), c1), y, c1, t + i);
                    }
                }));
        all.add(new Panel("Eagles over the White tower", "one, two at Tier IV: broad and gliding (2x)", (g, cx, cy, cell, light, t) -> {
            double c2 = CELL * 2;
            double x = cx + 2.6 * c2;
            double y = cy - 0.05 * c2;
            TowerConcepts.Pose pose = TowerConcepts.Pose.at(3);
            tower(g, TowerConcepts.white(pose), x, y, 0, 0, c2, light);
            AerieConcepts.flock(g, AerieConcepts.Flock.EAGLES, 2, x, y + EffectConcepts.up(TowerConcepts.whiteNest(pose).top(), c2),
                    y, c2, t);
        }));
        return panels("The Aerie's birds: repainted in today's way, larger and fewer, always there", 3, 420, 230, 3, all);
    }

    /** Every impact as six frames at 2.5x: from the hit to what it leaves. */
    static BufferedImage impacts() {
        double cell = CELL * 2.5;
        ImpactConcepts.Kind[] kinds = ImpactConcepts.Kind.values();
        int strip = 172;
        BufferedImage image = canvas(1240, 50 + kinds.length * (strip + 24));
        Graphics2D g = pen(image);
        title(g, "Impacts, proposed: six frames each from the hit to what it leaves (2.5x, Iron Crossing)", 20, 26);
        double[] frames = {0.03, 0.12, 0.25, 0.42, 0.62, 0.88};
        int y = 40;
        for (ImpactConcepts.Kind kind : kinds) {
            label(g, kind.title + ": " + kind.note, 20, y + 12);
            floor(g, 20, y + 18, 1200, strip, IRON);
            java.awt.Shape clip = g.getClip();
            g.clipRect(20, y + 18, 1200, strip);
            for (int i = 0; i < frames.length; i++) {
                double cx = 20 + 100 + i * 200;
                double cy = y + 18 + strip * (ImpactConcepts.onAnEnemy(kind) || kind.ordinal() >= ImpactConcepts.Kind.SHOCK.ordinal()
                        ? 0.66 : 0.56);
                if (ImpactConcepts.onAnEnemy(kind)) {
                    ImpactConcepts.standing(g, cx, cy, cell, IRON.light());
                }
                ImpactConcepts.paint(g, kind, frames[i], cx, cy, cell, IRON.light(), 0.9, new Color(190, 90, 255));
            }
            g.setClip(clip);
            y += strip + 24;
        }
        g.dispose();
        return image;
    }
}
