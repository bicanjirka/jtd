import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import td.economy.EconomyDelta;
import td.tower.TowerFactory;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyLook;
import td.zone.ZoneKind;

/** The game's own pieces beside the new towers: every enemy look, every ground zone, the towers, the damage numbers. Lab code. */
final class TowerArtSheets5 {

    private TowerArtSheets5() {
    }

    static void run(Set<String> only) throws Exception {
        if (only.isEmpty() || only.contains("theme")) {
            theme();
        }
        if (only.isEmpty() || only.contains("numbers")) {
            numbers();
        }
    }

    static void theme() throws Exception {
        double zoom = 3;
        EnemyLook[] looks = EnemyLook.values();
        int columns = 12;
        int rows = (looks.length + columns - 1) / columns;
        int cellW = 34;
        int cellH = 40;
        BufferedImage enemies = TowerArtSheets.image((int) (columns * cellW * zoom), (int) (rows * cellH * zoom), TowerArtSheets.FLOOR);
        Graphics2D g = TowerArtSheets.pen(enemies);
        List<EnemyDraw> draws = new ArrayList<>();
        for (int i = 0; i < looks.length; i++) {
            float x = (i % columns) * cellW + cellW / 2f;
            float y = (i / columns) * cellH + 15f;
            double facing = i % 2 == 0 ? 0 : Math.toRadians(140);
            draws.add(new EnemyBodyDraw(looks[i], x, y, facing, 9f, i == looks.length - 1 ? 0.6f : 0f,
                    td.ui.render.RankLook.GRUNT, 0f, 0f, 0, td.ui.render.AffixLook.NONE));
        }
        g.scale(zoom, zoom);
        td.ui.EnemyArtGame.paintEnemies(g, draws, List.of());
        for (int i = 0; i < looks.length; i++) {
            TowerArtSheets.text(g, looks[i].name().toLowerCase().replace('_', ' '), (i % columns) * cellW + 1, (i / columns) * cellH + 36,
                    TowerArtSheets.GLOSS, 4, false);
        }
        g.dispose();

        TowerArtSheets2.level("walker", "knight", "walker:elite", "knight:elite", "walker");
        ZoneKind[] kinds = ZoneKind.values();
        for (int i = 0; i < kinds.length; i++) {
            TowerArtSheets4.zone(kinds[i], 1.5 + (i % 5) * 1.5, 3.0 + (i / 5) * 1.6, 0.65);
        }
        var world = TowerArtSheets2.engine.getGameWorld();
        world.economy().apply(EconomyDelta.credits(5000));
        TowerFactory.Type[] types = TowerFactory.Type.values();
        for (int i = 0; i < types.length; i++) {
            TowerArtSheets2.engine.startPlacing(types[i], 0f);
            TowerArtSheets2.engine.mouseClicked((4 + i % 4) * 32 + 16, (8 + i / 4) * 32 + 16);
        }
        TowerArtSheets2.tick(64);
        BufferedImage board = TowerArtSheets2.ground(zoom);
        BufferedImage zones = TowerArtSheets2.crop(board, zoom, 0.5, 0.4, 9.0, 7.0);
        BufferedImage towers = TowerArtSheets2.crop(board, zoom, 3.5, 7.5, 8.5, 10.5);
        BufferedImage img = TowerArtSheets.image(Math.max(enemies.getWidth(), zones.getWidth() + towers.getWidth() + 20) + 40,
                enemies.getHeight() + zones.getHeight() + 110, TowerArtSheets.PAPER);
        Graphics2D p = TowerArtSheets.pen(img);
        TowerArtSheets.title(p, "The game's own pieces in the raised theme (3x): every enemy look, the ground zones, the towers", 20, 26);
        TowerArtSheets.label(p, "Enemy looks, facing east and south-west by turns; the last one is cloaked", 20, 46);
        p.drawImage(enemies, 20, 54, null);
        int y = 54 + enemies.getHeight() + 30;
        TowerArtSheets.label(p, "Ground zones in ZoneKind order, enemies walking the path above them", 20, y - 6);
        p.drawImage(zones, 20, y, null);
        TowerArtSheets.label(p, "The towers at Tier I, as the game paints them", 40 + zones.getWidth(), y - 6);
        p.drawImage(towers, 40 + zones.getWidth(), y, null);
        p.dispose();
        TowerArtSheets.save(img, "theme.png");
    }

    /**
     * The damage numbers' digits as the game paints them: every digit and a few samples in each tint, regular, a crit's
     * and a shield's, with a crit row's lethal word after it, at 1x, 2x and 3.5x, over the darkest and the lightest
     * level floor.
     */
    static void numbers() throws Exception {
        int cell = 32;
        float share = td.ui.number.DamageNumberTuning.defaults().value(td.ui.number.DamageNumberKnob.SIZE_PERCENT) / 100f;
        float least = td.ui.number.DamageNumberTuning.defaults().value(td.ui.number.DamageNumberKnob.LEAST_PIXELS);
        List<td.level.LevelDefinition> levels = new td.level.BuiltInLevelCatalog().levels();
        td.level.LevelDefinition darkest = levels.stream()
                .min(java.util.Comparator.comparingDouble(level -> luminance(level.ground().floorRgb()))).orElseThrow();
        td.level.LevelDefinition lightest = levels.stream()
                .max(java.util.Comparator.comparingDouble(level -> luminance(level.ground().floorRgb()))).orElseThrow();
        Object[][] rows = {
            {"Physical", td.ui.render.NumberTint.PHYSICAL, td.ui.render.NumberSize.REGULAR},
            {"Physical crit", td.ui.render.NumberTint.PHYSICAL, td.ui.render.NumberSize.LARGE},
            {"Magic", td.ui.render.NumberTint.MAGIC, td.ui.render.NumberSize.REGULAR},
            {"Magic crit", td.ui.render.NumberTint.MAGIC, td.ui.render.NumberSize.LARGE},
            {"Shield", td.ui.render.NumberTint.SHIELD, td.ui.render.NumberSize.SMALL},
        };
        int[] values = {1234567890, 7, 48, 130, 2400};
        double[] zooms = {1, 2, 3.5};
        int panelW = 250;
        int panelH = 18 * rows.length + 6;
        td.ui.paint.KeptPictures pictures = new td.ui.paint.KeptPictures();
        List<BufferedImage> panels = new ArrayList<>();
        for (double zoom : zooms) {
            for (td.level.LevelDefinition floor : List.of(darkest, lightest)) {
                BufferedImage panel = TowerArtSheets.image((int) Math.round(panelW * zoom), (int) Math.round(panelH * zoom),
                        new java.awt.Color(floor.ground().floorRgb()));
                Graphics2D g = TowerArtSheets.pen(panel);
                g.scale(zoom, zoom);
                for (int r = 0; r < rows.length; r++) {
                    td.ui.render.NumberTint tint = (td.ui.render.NumberTint) rows[r][1];
                    td.ui.render.NumberSize size = (td.ui.render.NumberSize) rows[r][2];
                    float base = Math.max((float) (least / zoom), share * cell);
                    float height = size == td.ui.render.NumberSize.SMALL ? Math.max((float) (least / zoom), base * size.scale())
                            : base * size.scale();
                    float x = 6;
                    float y = 12 + r * 18;
                    for (int value : values) {
                        float width = td.ui.render.DamageNumberDraw.width(value, false, height);
                        td.ui.render.DamageNumberDraw draw = new td.ui.render.DamageNumberDraw(value, false, tint, size,
                                x + width / 2, y, share, least, 1f);
                        pictures.paint(() -> td.ui.number.DamageNumberPainter.paint(g, draw, cell));
                        x += width + 8;
                    }
                    if (size == td.ui.render.NumberSize.LARGE) {
                        float width = td.ui.render.DamageNumberDraw.width(0, true, height);
                        td.ui.render.DamageNumberDraw word = new td.ui.render.DamageNumberDraw(0, true, tint, size,
                                x + width / 2, y, share, least, 1f);
                        pictures.paint(() -> td.ui.number.DamageNumberPainter.paint(g, word, cell));
                    }
                }
                g.dispose();
                panels.add(panel);
            }
        }
        int gap = 20;
        int width = 0;
        int height = 70;
        for (int z = 0; z < zooms.length; z++) {
            BufferedImage left = panels.get(z * 2);
            width = Math.max(width, left.getWidth() * 2 + gap * 3 + 100);
            height += left.getHeight() + 34;
        }
        BufferedImage img = TowerArtSheets.image(width, height, TowerArtSheets.PAPER);
        Graphics2D p = TowerArtSheets.pen(img);
        TowerArtSheets.title(p, "Damage numbers: the game's own digits, a regular number " + Math.round(share * 100)
                + "% of a cell tall and never under " + Math.round(least) + " px on screen", 20, 26);
        TowerArtSheets.label(p, "Rows: Physical, Physical crit, Magic, Magic crit, Shield. Left: " + darkest.name()
                + "'s floor; right: " + lightest.name() + "'s, the lightest", 20, 46);
        int y = 70;
        for (int z = 0; z < zooms.length; z++) {
            BufferedImage left = panels.get(z * 2);
            BufferedImage right = panels.get(z * 2 + 1);
            TowerArtSheets.label(p, "zoom " + zooms[z] + "x", 20, y + 12);
            p.drawImage(left, 100, y, null);
            p.drawImage(right, 100 + left.getWidth() + gap, y, null);
            y += left.getHeight() + 34;
        }
        p.dispose();
        TowerArtSheets.save(img, "numbers.png");
    }

    private static double luminance(int rgb) {
        return 0.2126 * ((rgb >> 16) & 0xff) + 0.7152 * ((rgb >> 8) & 0xff) + 0.0722 * (rgb & 0xff);
    }
}
