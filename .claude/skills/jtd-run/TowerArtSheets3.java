import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import td.ui.render.SpellLook;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerArtGame;

/** Heads and their cues, and the shots the game can paint alone, in flight. Throwaway lab code. */
final class TowerArtSheets3 {

    static final int TILE = 118;
    static final double PX = 80;

    private TowerArtSheets3() {
    }

    static void run(Set<String> only) throws Exception {
        if (only.isEmpty() || only.contains("heads")) {
            heads();
        }
        if (only.isEmpty() || only.contains("shots")) {
            shots();
        }
        if (only.isEmpty() || only.contains("blasts")) {
            blasts();
        }
        if (only.isEmpty() || only.contains("mortar")) {
            mortar();
        }
        TowerArtSheets4.run(only);
    }

    interface Art {
        void draw(Graphics2D g);
    }

    /** One captioned tile: {@code art} draws in cell units around the tile's centre, clipped to the tile. */
    static void tile(Graphics2D g, double x, double y, double w, double h, double px, String caption, Art art) {
        TowerArtSheets.tile(g, x, y, w, h);
        Shape clip = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 1, y + 1, w - 2, h - 2));
        AffineTransform save = g.getTransform();
        g.translate(x + w / 2, y + h / 2);
        g.scale(px, px);
        art.draw(g);
        g.setTransform(save);
        g.setClip(clip);
        String[] lines = caption.split("\\|");
        for (int i = 0; i < lines.length; i++) {
            TowerArtSheets.text(g, lines[i], x + 2, y + h + 13 + i * 13, i == 0 ? TowerArtSheets.TEXT : TowerArtSheets.DIM, 11, false);
        }
    }

    static Art tower(String id, int tier, TowerArt.State s) {
        return g -> {
            g.translate(0, 0.24);
            g.scale(1 / PX, 1 / PX);
            TowerArtSheets.tower(g, id, tier, s, 0, 0, PX);
        };
    }

    static TowerArt.State st() {
        return TowerArt.State.idle();
    }

    /** A Scorcher with its stream, the nozzle at the tile's left and drawn small, so the flame's tips past its range fit. */
    static Art streaming(String id, int tier, TowerArt.State s, double range, double half, String look) {
        return g -> {
            g.translate(-1.0, 0.2);
            g.scale(0.75, 0.75);
            TowerArt.Build b = TowerArt.build(id, tier, s.aim(0).cue("stream"));
            AffineTransform save = g.getTransform();
            double len = (s.has("dragon") ? 0.28 : 0.25) + 0.07;
            g.translate(len, TowerArt.LIFT * b.top());
            float core = look.equals("core") ? (float) Math.toRadians(half) * 0.25f : 0f;
            td.ui.tower.TowerArtGame.paintStream(g, range, half, switch (look) {
                case "soul" -> td.ui.render.FlameDraw.Fire.SOUL;
                case "dragon" -> td.ui.render.FlameDraw.Fire.DRAGON;
                default -> td.ui.render.FlameDraw.Fire.FLAME;
            }, look.equals("blue"), core, 11);
            g.setTransform(save);
            TowerArt.paintCell(g, b, PX);
        };
    }

    static double row(Graphics2D g, double y, String name, double[] widths, String[] captions, Art... arts) {
        TowerArtSheets.text(g, name, 20, y + 14, TowerArtSheets.TEXT, 13, true);
        double x = 20;
        for (int i = 0; i < arts.length; i++) {
            double w = widths == null ? TILE : widths[i];
            tile(g, x, y + 24, w, TILE, PX, captions[i], arts[i]);
            x += w + 10;
        }
        return y + 24 + TILE + 46;
    }

    static void heads() throws Exception {
        BufferedImage img = TowerArtSheets.image(1470, 1960, TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(img);
        TowerArtSheets.title(g, "Moving parts and their cues, raised view (2.5x). Idle is still; every other tile is a moment that game state causes.", 20, 26);
        double y = 44;
        y = row(g, y, "Sniper: the rifle", null, new String[] {"Idle", "Fired", "Fourth Shot", "Tier III", "Heavy Rounds", "Killing Spree", "Frenzy", "Tier IV"},
                tower("sniper", 2, st()), tower("sniper", 2, st().fire(1)), tower("sniper", 2, st().cue("magazine")),
                tower("sniper", 3, st()), tower("sniper", 3, st().cue("heavy")), tower("sniper", 3, st().cue("ribbon")),
                tower("sniper", 3, st().cue("ribbon", "frenzy").stacks(4)), tower("sniper", 4, st()));
        y = row(g, y, "Sniper, continued; Burst, Stormcaller, Hexer", null,
                new String[] {"Headhunter|aiming at Elite or Boss", "Burst: loaded", "Burst: thrown", "Burst: reloading",
                    "Stormcaller: idle", "Stormcaller: thrown", "Stormcaller|Shockwave full", "Hexer: idle", "Hexer: casting Doom"},
                tower("sniper", 4, st().cue("heavy", "grudge", "singles out")), tower("burst", 0, st()),
                tower("burst", 0, st().fire(1)), tower("burst", 0, st().thrown(0.2)), tower("stormcaller", 2, st()),
                tower("stormcaller", 2, st().fire(1)), tower("stormcaller", 2, st().ready(SpellLook.SHOCKWAVE)), tower("hexer", 2, st()),
                tower("hexer", 2, st().beat(1).thrown(0.4)));
        y = row(g, y, "Hexer, continued; Mortar: a shot, and each shell loaded", null,
                new String[] {"Hexer|Doom full", "Mortar: cocked", "Mortar: fired", "Mortar: just after", "Heavy", "Nuke", "Napalm", "Tar", "Cryo", "Flare"},
                tower("hexer", 2, st().ready(SpellLook.DOOM)), tower("mortar", 2, st().beat(10)), tower("mortar", 2, st().fire(1).beat(1)),
                tower("mortar", 2, st().reload(0.05).beat(2)), tower("mortar", 2, st().shell("heavy")), tower("mortar", 2, st().shell("nuke")),
                tower("mortar", 2, st().shell("napalm")), tower("mortar", 2, st().shell("tar")), tower("mortar", 2, st().shell("cryo")),
                tower("mortar", 2, st().shell("flare")));
        double[] wide = {TILE, TILE, TILE, 250, 250, 250, 250};
        y = row(g, y, "Mortar, continued; Scorcher: the nozzle and its fire", wide,
                new String[] {"Barrage", "Scorcher: idle", "Just stopped", "Streaming", "Core", "Blue Flame", "Dragon's Breath"},
                tower("mortar", 2, st().cue("volley")), tower("scorcher", 2, st()), tower("scorcher", 2, st().reload(0.0)),
                streaming("scorcher", 2, st(), 2.0, 30, ""), streaming("scorcher", 2, st(), 2.0, 30, "core"),
                streaming("scorcher", 2, st(), 2.0, 30, "blue"), streaming("scorcher", 2, st().cue("dragon"), 2.0, 30, "dragon"));
        double[] wide2 = {250, 250, TILE, TILE, TILE, TILE, TILE};
        y = row(g, y, "Scorcher, continued; Aerie", wide2,
                new String[] {"Daemon's Blood", "Tier III streaming", "Aerie: Tier I", "Tier II", "Release ready", "Tier III", "Ruby: Release ready"},
                streaming("soulfire", 2, st(), 2.0, 30, "soul"), streaming("scorcher", 3, st(), 2.0, 30, ""),
                tower("aerie", 1, st()), tower("aerie", 2, st()), tower("aerie", 2, st().cue("release")), tower("aerie", 3, st()),
                tower("ruby", 3, st().cue("release")));
        y = row(g, y, "Aerie, continued; Obelisk; Beacon", null,
                new String[] {"Shade", "Obelisk", "Rune of Ages", "Rune of Stillness", "Rune of Shadow", "All its Toll held", "Knell", "Beacon",
                    "Kinship or Prism|a pane per Lit type", "Daylight"},
                tower("shade", 3, st()), tower("obelisk", 1, st()), tower("obelisk", 1, st().look("ages")),
                tower("obelisk", 1, st().look("stillness")), tower("obelisk", 1, st().look("shadow")),
                tower("obelisk", 1, st().look("stillness").stacks(8)), tower("obelisk", 1, st().look("ages").fire(1)),
                tower("beacon", 2, st()), tower("beacon", 2, st().panes(TowerArt.SNIPER, TowerArt.MORTAR, TowerArt.SCORCHER, TowerArt.AERIE,
                        TowerArt.OBELISK, TowerArt.BURST)), tower("beacon", 2, st().cue("daylight")));
        y = unlock(g, y);
        g.dispose();
        TowerArtSheets.save(img.getSubimage(0, 0, img.getWidth(), (int) y), "heads.png");
    }

    /** The game's own moving pictures, frame by frame: a tier's unlock, a tower settling onto its cell, its life between waves. */
    static double unlock(Graphics2D g, double y) {
        double[] times = {0, 0.2, 0.4, 0.6, 0.8, 1.0};
        String[] captions = {"Tier I|before the unlock", "0.1 s", "0.2 s", "0.3 s", "0.4 s", "0.5 s|Tier II"};
        Art[] arts = new Art[times.length];
        for (int i = 0; i < times.length; i++) {
            double t = times[i];
            arts[i] = g2 -> {
                g2.translate(0, 0.2);
                td.ui.tower.TowerArtGame.paintLive(g2, td.ui.render.TowerLook.MORTAR, t == 0 ? 1 : 2, td.ui.render.TowerPose.idle(), -35,
                        t == 0 ? 1 : t, 1, 0);
            };
        }
        y = row(g, y, "The tier unlock, on the tick clock: the Mortar from Tier I to Tier II", null, captions, arts);
        double[] settle = {0.05, 0.25, 0.45, 0.65, 0.85, 1.0};
        String[] settling = {"Placed", "0.09 s", "0.16 s", "0.23 s", "0.30 s", "0.35 s|standing"};
        Art[] placed = new Art[settle.length];
        for (int i = 0; i < settle.length; i++) {
            double t = settle[i];
            placed[i] = g2 -> {
                g2.translate(0, 0.2);
                td.ui.tower.TowerArtGame.paintLive(g2, td.ui.render.TowerLook.SNIPER, 0, td.ui.render.TowerPose.idle(), -35, 1, t, 0);
            };
        }
        y = row(g, y, "A tower placed, on the tick clock: it settles onto its cell", null, settling, placed);
        TowerLook storm = TowerLook.STORMCALLER;
        TowerLook hexer = TowerLook.HEXER;
        TowerLook obelisk = TowerLook.OBELISK;
        return row(g, y, "Life between waves, on the wall clock", null,
                new String[] {"Stormcaller|its ball at rest", "Stormcaller|its ball afloat", "Hexer|a mote in the glass", "Hexer|the mote gone round",
                    "Obelisk|its shadow tells time", "Obelisk|6 s later"},
                alive(storm, 2, TowerArtGame.idleStep(0)), alive(storm, 2, TowerArtGame.idleStep(4)), alive(hexer, 2, TowerArtGame.idleStep(0)),
                alive(hexer, 2, TowerArtGame.idleStep(8)), alive(obelisk, 1, TowerArtGame.hourAt(4)), alive(obelisk, 1, TowerArtGame.hourAt(10)));
    }

    private static Art alive(TowerLook look, int tier, TowerPose pose) {
        return g -> {
            g.translate(0, 0.24);
            TowerArtGame.paintLive(g, look, tier, pose, -35, 1, 1, 0);
        };
    }

    // ---- shots -----------------------------------------------------------------------------------

    /** The Mortar's shells and the Aerie's missiles: what the game paints of a shot without an engine behind it. */
    static void shots() throws Exception {
        BufferedImage img = TowerArtSheets.image(1320, 520, TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(img);
        TowerArtSheets.title(g, "Shots in flight, painted by the game. Each tile shows one shot at several moments.", 20, 26);
        double y = 40;
        double h = 150;
        TowerArtSheets.text(g, "Mortar: every shell, on the way up and coming down", 20, y + 14, TowerArtSheets.TEXT, 13, true);
        td.tower.mortar.ShellKind[] kinds = td.tower.mortar.ShellKind.values();
        for (int i = 0; i < kinds.length; i++) {
            td.tower.mortar.ShellKind kind = kinds[i];
            tile(g, 20 + i * 184, y + 22, 174, h, 44, kind.name().charAt(0) + kind.name().substring(1).toLowerCase(java.util.Locale.ROOT), gg -> {
                for (double share : new double[] {0.35, 0.8}) {
                    td.ui.tower.TowerArtGame.paintFlyingShell(gg, kind, new double[] {-1.7, 1.3}, new double[] {1.2, 1.2}, share);
                }
            });
        }
        y += h + 22 + 44;
        TowerArtSheets.text(g, "Aerie: every missile, along one curve", 20, y + 14, TowerArtSheets.TEXT, 13, true);
        String[] missiles = {"frost", "ruby", "shade", "white"};
        String[] names = {"Frost", "Ruby", "Shade", "Moonstone"};
        for (int i = 0; i < missiles.length; i++) {
            String kind = missiles[i];
            tile(g, 20 + i * 320, y + 22, 310, h, 64, names[i],
                    gg -> flight(gg, kind, new double[] {-1.9, 0.5, -1.0, -1.3, 0.6, 0.9, 1.9, -0.5}, 3));
        }
        y += h + 22 + 30;
        g.dispose();
        TowerArtSheets.save(img.getSubimage(0, 0, img.getWidth(), (int) y), "shots.png");
    }

    /** Every picture the Mortar's ground and shells can burst in, over its drawing: a row each, no shell behind it. */
    static void blasts() throws Exception {
        td.ui.render.BlastLook[] looks = td.ui.render.BlastLook.values();
        float[] moments = {0.02f, 0.07f, 0.13f, 0.2f, 0.3f, 0.45f, 0.65f, 0.82f, 0.94f};
        double side = 150;
        double small = 118;
        BufferedImage img = TowerArtSheets.image((int) (150 + moments.length * (side + 8) + small + 20), (int) (70 + looks.length * (side + 8)), TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(img);
        TowerArtSheets.title(g, "The Mortar's blasts, painted by the game over their drawing, on one seed. A tremor glows until the ground bursts again: its aftershock.", 20, 26);
        for (int m = 0; m < moments.length; m++) {
            TowerArtSheets.label(g, Math.round(moments[m] * 100) + "%", 150 + m * (side + 8) + 2, 54);
        }
        TowerArtSheets.label(g, "at 1x", 150 + moments.length * (side + 8) + 2, 54);
        for (int i = 0; i < looks.length; i++) {
            td.ui.render.BlastLook look = looks[i];
            boolean nuke = look == td.ui.render.BlastLook.NUKE;
            td.tower.mortar.ShellKind.Blast radii = (nuke ? td.tower.mortar.ShellKind.NUKE : td.tower.mortar.ShellKind.NORMAL).blast();
            double y = 62 + i * (side + 8);
            TowerArtSheets.text(g, look.name().charAt(0) + look.name().substring(1).toLowerCase(java.util.Locale.ROOT), 20, y + 20, TowerArtSheets.TEXT, 13, true);
            if (nuke) {
                TowerArtSheets.label(g, "a smaller scale", 20, y + 36);
            }
            for (int m = 0; m < moments.length; m++) {
                float progress = moments[m];
                tile(g, 150 + m * (side + 8), y, side, side, nuke ? 18 : 39, "", gg -> {
                    onFloor(gg);
                    gg.translate(0, nuke ? 0.7 : 0);
                    td.ui.tower.TowerArtGame.paintBlast(gg, look, td.tower.mortar.MortarTower.CORE_CELLS + radii.extraCoreCells(),
                            td.tower.mortar.MortarTower.EDGE_CELLS + radii.extraEdgeCells(), progress, 7);
                });
            }
            if (nuke) {
                continue;
            }
            float peak = look == td.ui.render.BlastLook.TREMOR ? 0.8f : 0.2f;
            tile(g, 150 + moments.length * (side + 8), y, small, side, 32, "", gg -> {
                onFloor(gg);
                td.ui.tower.TowerArtGame.paintBlast(gg, look, td.tower.mortar.MortarTower.CORE_CELLS,
                        td.tower.mortar.MortarTower.EDGE_CELLS, peak, 7);
            });
        }
        g.dispose();
        TowerArtSheets.save(img, "blasts.png");
    }

    /** Lays a level's floor under a tile, for what must be judged against one. */
    private static void onFloor(Graphics2D g) {
        g.setColor(new java.awt.Color(0x1B1D21));
        g.fill(new java.awt.geom.Rectangle2D.Double(-20, -20, 40, 40));
    }

    /** The Mortar's body: every tier, then each Loading pick, at several aims and as it fires, enlarged and at 1x. */
    static void mortar() throws Exception {
        String[] rows = {"Tiers", "Tier III, turned|and firing", "Barrage", "Carpet Bombing", "Quick Load"};
        double w = 196;
        double h = 200;
        BufferedImage img = TowerArtSheets.image((int) (130 + 5 * (w + 10) + 10), (int) (50 + rows.length * (h + 40)), TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(img);
        TowerArtSheets.title(g, "The Mortar's body, painted by the game: 3.6x, and at 1x beside it. A cream band across a mouth is a Heavy waiting in it.", 20, 26);
        for (int row = 0; row < rows.length; row++) {
            double y = 44 + row * (h + 40);
            String[] name = rows[row].split("\\|");
            for (int i = 0; i < name.length; i++) {
                TowerArtSheets.text(g, name[i], 20, y + 18 + i * 15, TowerArtSheets.TEXT, 13, true);
            }
            for (int c = 0; c < 5; c++) {
                boolean tiers = row == 0;
                boolean picks = row >= 2;
                int tier = tiers ? c : picks && c > 0 ? 4 : 3;
                double[] aims = picks ? new double[] {-35, -35, 90, -90, -35} : new double[] {90, -90, 180, 0, -35};
                String[] captions = picks ? new String[] {"Tier III", "Tier IV", "Tier IV, toward you", "Tier IV, away", "Tier IV, fired"}
                        : new String[] {"toward you", "away", "left", "right", "fired"};
                double aim = tiers ? -35 : aims[c];
                td.ui.render.TowerPose pose = mortarPose(picks ? row - 2 : -1);
                td.ui.render.TowerPose shown = !tiers && c == 4 ? pose.fired().withBeat(1) : pose;
                Art art = gg -> td.ui.tower.TowerArtGame.paint(gg, td.ui.render.TowerLook.MORTAR, tier, shown, aim);
                double x = 130 + c * (w + 10);
                tile(g, x, y, w, h, 160, tiers ? TowerArtSheets.TIER_NAMES[c] : captions[c], gg -> {
                    onFloor(gg);
                    gg.translate(-0.1, 0.3);
                    gg.scale(0.72, 0.72);
                    art.draw(gg);
                });
                tile(g, x + w - 45, y + 3, 42, 54, 32, "", gg -> {
                    onFloor(gg);
                    gg.translate(0, 0.25);
                    art.draw(gg);
                });
            }
        }
        g.dispose();
        TowerArtSheets.save(img, "mortar.png");
    }

    /** The Mortar at rest with its {@code pick} of Barrage, Carpet Bombing and Quick Load, or none below zero. */
    private static td.ui.render.TowerPose mortarPose(int pick) {
        td.ui.render.LoadedShell normal = td.ui.render.LoadedShell.NORMAL;
        List<td.ui.render.LoadedShell> stock = List.of(td.ui.render.LoadedShell.NAPALM, td.ui.render.LoadedShell.FLARE);
        td.ui.render.TowerPose idle = td.ui.render.TowerPose.idle();
        List<td.ui.render.LoadedShell> volley = List.of(td.ui.render.LoadedShell.HEAVY, normal, normal);
        return switch (pick) {
            case 0 -> idle.with(td.ui.render.TowerCue.BOUND_BARRELS).withLoad(volley).withStock(stock);
            case 1 -> idle.with(td.ui.render.TowerCue.BARREL_ROW).withLoad(volley).withStock(stock);
            case 2 -> idle.with(td.ui.render.TowerCue.QUICK_LOAD).withLoad(List.of(normal)).withStock(stock);
            default -> idle.withLoad(List.of(normal));
        };
    }

    /** One missile at {@code ghosts} moments along the curve through {@code xy}. */
    static void flight(Graphics2D g, String kind, double[] xy, int ghosts) {
        for (int i = 1; i <= ghosts; i++) {
            double t = Math.pow((double) i / (ghosts + 1), 0.7);
            List<double[]> way = new ArrayList<>(List.of(on(xy, t)));
            // Back along the path in short steps, a tail's length in all or to where the missile left.
            double tail = 0;
            for (double back = t - 0.01; back > 0 && tail < TowerArt.MISSILE_TAIL; back -= 0.01) {
                double[] at = on(xy, back);
                tail += Math.hypot(at[0] - way.getLast()[0], at[1] - way.getLast()[1]);
                way.add(at);
            }
            td.ui.tower.TowerArtGame.paintMissile(g, kind, way);
        }
    }

    /** The point {@code t} of the way along the curve through {@code xy}. */
    private static double[] on(double[] xy, double t) {
        double u = 1 - t;
        return new double[] {u * u * u * xy[0] + 3 * u * u * t * xy[2] + 3 * u * t * t * xy[4] + t * t * t * xy[6],
            u * u * u * xy[1] + 3 * u * u * t * xy[3] + 3 * u * t * t * xy[5] + t * t * t * xy[7]};
    }
}
