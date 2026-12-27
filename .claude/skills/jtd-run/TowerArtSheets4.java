import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import td.damage.Damage;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.zone.Zone;
import td.zone.ZoneKind;

/** Enemy marks, icons and panel thumbnails. Throwaway lab code. */
final class TowerArtSheets4 {

    private TowerArtSheets4() {
    }

    static void run(Set<String> only) throws Exception {
        if (only.isEmpty() || only.contains("marks")) {
            marks();
        }
        if (only.isEmpty() || only.contains("icons")) {
            icons();
        }
        TowerArtSheets5.run(only);
    }

    // ---- enemy marks -----------------------------------------------------------------------------------------

    private static final int MARKS_IN_A_ROW = 14;

    /** Every effect on an enemy of its own, as the game paints it. The hexes and the Effigy are left out: the casting Hexer paints them. */
    static void marks() throws Exception {
        List<String> effects = new ArrayList<>();
        for (EffectKind kind : EffectKind.values()) {
            if (kind.category() != EffectCategory.HEX && kind != EffectKind.EFFIGY) {
                effects.add(kind.name());
            }
        }
        effects.add("FREEZE ice=ruby");
        effects.add("FREEZE ice=shade");
        List<BufferedImage> rows = new ArrayList<>();
        for (int from = 0; from < effects.size(); from += MARKS_IN_A_ROW) {
            rows.add(marksRow(effects.subList(from, Math.min(effects.size(), from + MARKS_IN_A_ROW))));
        }
        int width = rows.stream().mapToInt(BufferedImage::getWidth).max().orElseThrow();
        int height = rows.getFirst().getHeight();
        BufferedImage img = TowerArtSheets.image(width + 40, 40 + rows.size() * (height + 10) + 10, TowerArtSheets.PAPER);
        Graphics2D p = TowerArtSheets.pen(img);
        TowerArtSheets.title(p, "What an enemy wears under each effect (3x), painted by the game on Iron Crossing", 20, 26);
        for (int i = 0; i < rows.size(); i++) {
            p.drawImage(rows.get(i), 20, 40 + i * (height + 10), null);
        }
        p.dispose();
        TowerArtSheets.save(img, "marks.png");
    }

    /** One row of enemies on the path, the first effect leftmost, each named under its enemy. */
    private static BufferedImage marksRow(List<String> effects) throws Exception {
        double zoom = 3;
        String[] walkers = new String[MARKS_IN_A_ROW];
        java.util.Arrays.fill(walkers, "walker");
        TowerArtSheets2.level(walkers);
        TowerArtSheets2.tick(8);
        List<EnemyMob> mobs = Arrays.stream(TowerArtSheets2.enemies()).sorted(Comparator.comparingDouble(EnemyMob::getX)).toList();
        for (int i = 0; i < effects.size(); i++) {
            EnemyMob mob = mobs.get(i);
            if (effects.get(i).equals(EffectKind.HEAL.name())) {
                // only a wounded enemy heals
                mob.doDamage(Damage.physical(mob.getHealth() / 2));
            }
            EffectCommand.apply(effects.get(i), new EnemyMob[] {mob});
        }
        TowerArtSheets2.tick(6);
        double px = 32 * zoom;
        double left = Math.max(0, mobs.getFirst().getX() / 32 - 0.8);
        double right = Math.min(17.9, mobs.getLast().getX() / 32 + 0.8);
        BufferedImage strip = TowerArtSheets2.crop(TowerArtSheets2.ground(zoom), zoom, left, 0.2, right, 2.0);
        BufferedImage row = TowerArtSheets.image(strip.getWidth(), strip.getHeight() + 22, TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(row);
        g.drawImage(strip, 0, 0, null);
        for (int i = 0; i < effects.size(); i++) {
            String[] words = effects.get(i).split(" ice=");
            String name = EffectKind.valueOf(words[0]).title() + (words.length > 1 ? ", " + words[1] : "");
            TowerArtSheets.text(g, name, (mobs.get(i).getX() / 32 - left) * px - 24, strip.getHeight() + 15, TowerArtSheets.TEXT, 11, false);
        }
        g.dispose();
        return row;
    }

    // ---- ground zones, for the theme sheet -------------------------------------------------------------------

    static void zone(ZoneKind kind, double cellX, double cellY, double radius) {
        TowerArtSheets2.engine.getGameWorld().zones().add(new Zone(kind, cellX * 32, cellY * 32, (float) (radius * 32), 400, td.zone.ZonePulse.of(100), td.zone.ZoneOwner.nobody()));
    }

    // ---- toolbar icons, the upgrade arrow, panel thumbnails -------------------------------------------------

    /** A toolbar icon in cell units, as the game paints it. */
    static void icon(Graphics2D g, String id) {
        td.ui.tower.TowerArtGame.paintIcon(g, TowerArt.look(id, TowerArt.State.idle()));
    }

    static void icons() throws Exception {
        String[] ids = {"sniper", "burst", "mortar", "scorcher", "aerie", "obelisk", "beacon"};
        String[] names = {"Sniper", "Burst", "Mortar", "Scorcher", "Aerie", "Obelisk", "Beacon"};
        String[] keys = {"q", "w", "e", "r", "t", "y", "u"};
        BufferedImage img = TowerArtSheets.image(1180, 760, TowerArtSheets.PAPER);
        Graphics2D g = TowerArtSheets.pen(img);
        TowerArtSheets.title(g, "Toolbar icons (two colours each), the upgrade arrow, and the panel's tier thumbnails", 20, 26);
        TowerArtSheets.label(g, "The seven toolbar icons at the toolbar's 32 px, on the three tile fills (background, hover, selected), then 3x", 20, 50);
        Color[] fills = {new Color(0x0d0e10), new Color(0x29292a), new Color(0x39393a)};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            for (int f = 0; f < 3; f++) {
                double x = 20 + i * 52;
                double y = 62 + f * 46;
                g.setColor(fills[f]);
                g.fill(new java.awt.geom.Rectangle2D.Double(x, y, 40, 40));
                g.setColor(new Color(0x676769));
                g.setStroke(new BasicStroke(1f));
                g.draw(new java.awt.geom.Rectangle2D.Double(x + 0.5, y + 0.5, 39, 39));
                TowerArtSheets.cell(g, x + 20, y + 20, 32, () -> icon(g, id));
            }
            double x = 420 + i * 106;
            g.setColor(fills[0]);
            g.fill(new java.awt.geom.Rectangle2D.Double(x, 62, 100, 100));
            TowerArtSheets.cell(g, x + 50, 112, 96, () -> icon(g, id));
            TowerArtSheets.text(g, names[i] + "  [" + keys[i] + "]", x, 178, TowerArtSheets.DIM, 11, false);
        }
        double y = 226;
        TowerArtSheets.label(g, "The one upgrade mark: a green up arrow in the cell's top-left corner. 1x, 0.5x, 3x", 20, y);
        double[] zooms = {1, 0.5, 3};
        double x = 20;
        for (double zoom : zooms) {
            double px = 32 * zoom;
            TowerArtSheets.tile(g, x, y + 10, px, px);
            TowerArtSheets.tower(g, "mortar", 2, TowerArt.State.idle(), x + px / 2, y + 10 + px / 2, px);
            TowerArtSheets.cell(g, x + px * 0.16, y + 10 + px * 0.16, px, () -> TowerArt.upgradeArrow(g));
            x += px + 14;
        }
        y += 140;
        TowerArtSheets.label(g, "Upgrades panel, one row per tier: the tower at that tier, still, as a thumbnail and the tier colour. "
                + "A locked tier's thumbnail is grey. Shown: every tower with Tiers 0 and I open, II to IV locked.", 20, y);
        y += 14;
        int[] tierRow = {0, 1, 4, 5, 6, 7, 8};
        for (int i = 0; i < ids.length; i++) {
            double cx = 20 + i * 164;
            TowerArtSheets.text(g, names[i], cx, y + 14, TowerArtSheets.TEXT, 12, true);
            for (int t = 0; t < TowerArtSheets.TIER_NAMES.length; t++) {
                double ry = y + 22 + t * 40;
                Color tier = TowerArt.col(TowerArt.TIERS[i == 1 && t > 0 ? 2 : tierRow[i]][t]);
                boolean locked = t >= 2;
                g.setColor(new Color(0x171717));
                g.fill(new java.awt.geom.Rectangle2D.Double(cx, ry, 150, 34));
                g.setColor(locked ? new Color(0x3e3e3f) : tier);
                g.fill(new java.awt.geom.Rectangle2D.Double(cx, ry, 3, 34));
                java.awt.geom.AffineTransform pen = g.getTransform();
                g.translate((int) cx + 25, (int) ry + 23);
                td.ui.tower.TowerArtGame.paintThumbnail(g, TowerArt.look(ids[i], TowerArt.State.idle()), t, 25, locked);
                g.setTransform(pen);
                TowerArtSheets.text(g, TowerArtSheets.TIER_NAMES[t], cx + 48, ry + 15, locked ? new Color(0x717173) : tier, 12, true);
                TowerArtSheets.text(g, locked ? "locked" : String.format("#%06x", tier.getRGB() & 0xffffff), cx + 48, ry + 28,
                        TowerArtSheets.GLOSS, 10, false);
            }
        }
        y += 22 + TowerArtSheets.TIER_NAMES.length * 40 + 30;
        TowerArtSheets.label(g, "Tier colours, Tier 0 to IV, for the panel rows and the unlock ring (the Burst's forks have their own from Tier I)", 20, y);
        String[] ramps = {"Sniper", "Burst", "Stormcaller", "Hexer", "Mortar", "Scorcher", "Aerie", "Obelisk", "Beacon"};
        for (int i = 0; i < ramps.length; i++) {
            double cx = 20 + i * 127;
            TowerArtSheets.text(g, ramps[i], cx, y + 24, TowerArtSheets.TEXT, 11, false);
            for (int t = i == 2 || i == 3 ? 1 : 0; t < (i == 1 ? 1 : TowerArtSheets.TIER_NAMES.length); t++) {
                g.setColor(TowerArt.col(TowerArt.TIERS[i][t]));
                g.fill(new java.awt.geom.Rectangle2D.Double(cx + t * 24, y + 30, 22, 26));
                TowerArtSheets.text(g, String.format("%06x", TowerArt.TIERS[i][t]), cx + t * 24 - 1, y + 68 + (t % 2) * 11, TowerArtSheets.GLOSS, 8, false);
            }
        }
        g.dispose();
        TowerArtSheets.save(img.getSubimage(0, 0, img.getWidth(), (int) (y + 96)), "icons.png");
    }
}
