package td.ui.enemy;

import td.board.BoardLight;
import td.ui.being.*;
import td.ui.enemy.TowerConcepts.Design;
import td.ui.enemy.TowerConcepts.Pick;
import td.ui.enemy.TowerConcepts.Pose;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerArtGame;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Renders the tower revamp's concept sheets:
 * {@code TowerConceptSheets <outDir> [lineup] [board] [tiers] [forks] [picks] [motion] [gif] [bench]}.
 * Lab code: the proposed towers are sketches painted by the game's being painter; today's towers and the enemies are
 * the game's own.
 */
public final class TowerConceptSheets {

    private static final Color BACK = new Color(0x0d0e10);
    private static final Color TITLE = new Color(0xf0f0f0);
    private static final Color LABEL = new Color(0xa8acb4);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    private static final int CELL = 32;

    /** A level's floor (near and far), its lane and its light. */
    private record Place(String name, Color floor, Color far, Color lane, SceneLight light) {
    }

    private static final Place IRON = new Place("Iron Crossing", new Color(0x24262a), new Color(0x2f3032),
            new Color(110, 140, 190), SceneLight.of(BoardLight.of(0xFFD8B0, 0x101828, 0x5A5650)));
    private static final Place HIVE = new Place("The Amber Hive", new Color(0x33251a), new Color(0x4d3d2a),
            new Color(0xf0af28), SceneLight.of(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)));

    /**
     * A look: its name, its sketch, today's look of it (none for a new one), the first tier it is worn at, and for the
     * Aerie family where its nest circles and which birds come to it (none for every other tower).
     */
    private record Entry(String name, Design design, TowerLook today, int from, Function<Pose, TowerConcepts.Nest> nest) {

        Entry(String name, Design design, TowerLook today) {
            this(name, design, today, 0, null);
        }

        Entry(String name, Design design, TowerLook today, Function<Pose, TowerConcepts.Nest> nest) {
            this(name, design, today, 0, nest);
        }

        /** The tower at {@code pose} standing at ({@code cx}, {@code base}), its nest at its foot, and its birds if wanted. */
        void draw(Graphics2D g, Pose pose, double cx, double base, double cell, SceneLight light, int seed, boolean birds) {
            tower(g, this.design.drawn(pose), cx, base, cell, light, seed);
            if (this.nest == null) {
                return;
            }
            TowerConcepts.Nest at = this.nest.apply(pose);
            double y = base - BeingPainter.LIFT * at.top() * TowerConcepts.risenHeight(pose.risen()) * cell;
            if (birds) {
                TowerArtGame.paintBirds(g, at.flock(), TowerArtGame.birdCount(at.flock(), Math.min(pose.tier(), 3)), cx, y, cell,
                        pose.seconds() + 3, seed);
            }
        }
    }

    private static final List<Entry> SEVEN = List.of(
            new Entry("Sniper", TowerConcepts::sniper, TowerLook.SNIPER),
            new Entry("Burst", TowerConcepts::burst, TowerLook.BURST),
            new Entry("Mortar", TowerConcepts::mortar, TowerLook.MORTAR),
            new Entry("Scorcher", p -> TowerConcepts.scorcher(p, false, false), TowerLook.SCORCHER),
            new Entry("Aerie", TowerConcepts::aerie, TowerLook.AERIE, TowerConcepts::aerieNest),
            new Entry("Obelisk", TowerConcepts::obelisk, TowerLook.OBELISK),
            new Entry("Beacon", TowerConcepts::beacon, TowerLook.BEACON));

    private static final List<Entry> FORKS = List.of(
            new Entry("Stormcaller", TowerConcepts::stormcaller, TowerLook.STORMCALLER),
            new Entry("Hexer", TowerConcepts::hexer, TowerLook.HEXER),
            new Entry("Dragon's Breath", p -> TowerConcepts.scorcher(p, false, true), TowerLook.SCORCHER),
            new Entry("Soulfire", p -> TowerConcepts.scorcher(p, true, false), TowerLook.SOULFIRE),
            new Entry("Ruby", TowerConcepts::ruby, TowerLook.RUBY, TowerConcepts::rubyNest),
            new Entry("Shade", TowerConcepts::shade, TowerLook.SHADE, TowerConcepts::shadeNest),
            new Entry("White (a Tier IV node)", TowerConcepts::white, TowerLook.WHITE, 4, TowerConcepts::whiteNest),
            new Entry("Bloodstone (Ruby + Shade, a Tier IV node)", TowerConcepts::bloodstone, null, 4, TowerConcepts::bloodstoneNest));

    /** The Aerie family: the plain Aerie, its two picks and the two looks of Tier IV nodes. */
    private static final List<Entry> AERIES = List.of(SEVEN.get(4), FORKS.get(4), FORKS.get(5), FORKS.get(6), FORKS.get(7));

    private TowerConceptSheets() {
    }

    public static void main(String[] args) throws IOException {
        File out = new File(args[0]);
        out.mkdirs();
        List<String> wanted = List.of(args).subList(1, args.length);
        if (wanted.isEmpty() || wanted.contains("lineup")) {
            ImageIO.write(lineup(), "png", new File(out, "lineup.png"));
        }
        if (wanted.isEmpty() || wanted.contains("board")) {
            ImageIO.write(board(), "png", new File(out, "board.png"));
        }
        if (wanted.isEmpty() || wanted.contains("tiers")) {
            ImageIO.write(tiers(), "png", new File(out, "tiers.png"));
        }
        if (wanted.isEmpty() || wanted.contains("forks")) {
            ImageIO.write(forks(), "png", new File(out, "forks.png"));
        }
        if (wanted.contains("close")) {
            ImageIO.write(close(), "png", new File(out, "close.png"));
        }
        if (wanted.isEmpty() || wanted.contains("nodes")) {
            ImageIO.write(nodes(), "png", new File(out, "nodes.png"));
        }
        if (wanted.isEmpty() || wanted.contains("cues")) {
            ImageIO.write(cues(), "png", new File(out, "cues.png"));
        }
        if (wanted.isEmpty() || wanted.contains("aeries")) {
            ImageIO.write(aeries(), "png", new File(out, "aeries.png"));
        }
        if (wanted.isEmpty() || wanted.contains("nests")) {
            ImageIO.write(nests(), "png", new File(out, "nests.png"));
        }
        if (wanted.isEmpty() || wanted.contains("picks")) {
            ImageIO.write(picks(), "png", new File(out, "picks.png"));
        }
        if (wanted.isEmpty() || wanted.contains("motion")) {
            ImageIO.write(motion(), "png", new File(out, "motion.png"));
        }
        if (wanted.contains("bench")) {
            bench();
        }
        if (wanted.contains("gif")) {
            gif(new File(out, "life.gif"), life(), 80);
        }
    }

    /** Prints each look's masses by tier and what painting its picture once costs at 1x and 2.5x. */
    private static void bench() {
        List<Entry> all = new ArrayList<>(SEVEN);
        all.addAll(FORKS);
        for (Entry entry : all) {
            StringBuilder line = new StringBuilder(String.format("%-28s masses by tier:", entry.name()));
            for (int tier = entry.from(); tier <= 4; tier++) {
                line.append(' ').append(entry.design().drawn(Pose.at(tier)).parts().size());
            }
            for (double zoom : new double[] {1, 2.5}) {
                Being being = entry.design().drawn(Pose.at(4));
                BufferedImage image = new BufferedImage((int) (96 * zoom), (int) (128 * zoom), BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = pen(image);
                g.translate(48 * zoom, 96 * zoom);
                for (int i = 0; i < 300; i++) {
                    BeingPainter.paint(g, being, 0, CELL * zoom, IRON.light(), 5);
                }
                long start = System.nanoTime();
                for (int i = 0; i < 300; i++) {
                    BeingPainter.paint(g, being, 0, CELL * zoom, IRON.light(), 5);
                }
                line.append(String.format("  paint once at %.1fx: %.2f ms", zoom, (System.nanoTime() - start) / 300 / 1e6));
                g.dispose();
            }
            System.out.println(line);
        }
    }

    // ------------------------------------------------------------------ sheets

    /** Today's towers and the proposed ones on the same floor beside the same enemies, at 1x and 2.5x. */
    private static BufferedImage lineup() {
        int width = 1240;
        BufferedImage image = canvas(width, 1180);
        Graphics2D g = pen(image);
        title(g, "Towers beside the painted enemies: today and proposed (the game's own enemies)", 20, 26);
        int y = 44;
        int[] tiers = {2, 2, 4};
        String[] names = {"Today, Tier II", "Proposed, Tier II", "Proposed, Tier IV"};
        for (int row = 0; row < 3; row++) {
            int column = 0;
            for (Place place : List.of(IRON, HIVE)) {
                int x = 20 + column * 610;
                label(g, names[row] + " on " + place.name() + ", 1x (a cell is 32 px)", x, y + 12);
                scene(g, x, y + 18, 590, 100, 1, place, row > 0, tiers[row]);
                column++;
            }
            y += 126;
        }
        for (int row = 0; row < 3; row++) {
            label(g, names[row] + " on Iron Crossing, 2.5x", 20, y + 12);
            scene(g, 20, y + 18, 1200, 232, 2.5, IRON, row > 0, tiers[row]);
            y += 258;
        }
        g.dispose();
        return image;
    }

    /** One strip of board: a lane with enemies walking it and the seven towers standing under it. */
    private static void scene(Graphics2D g, int x, int y, int w, int h, double zoom, Place place, boolean proposed, int tier) {
        floor(g, x, y, w, h, place);
        double cell = CELL * zoom;
        double lane = y + cell * 0.75;
        g.setColor(TowerConcepts.mix(place.floor(), Color.WHITE, 0.07));
        g.fillRect(x, (int) (lane - cell * 0.42), w, (int) (cell * 0.84));
        EnemyLook[] walkers = {EnemyLook.CIRCLE, EnemyLook.SQUARE, EnemyLook.TRIANGLE, EnemyLook.MENDER, EnemyLook.GOLEM,
                EnemyLook.JUGGERNAUT, EnemyLook.CIRCLE};
        double[] radii = {0.30, 0.34, 0.30, 0.32, 0.42, 0.40, 0.30};
        double step = w / (double) (SEVEN.size() + 1);
        for (int i = 0; i < walkers.length; i++) {
            Being being = EnemyBeings.of(walkers[i]).drawn(BeingPose.standing(RankLook.GRUNT).withGait(0.13 * i));
            AffineTransform before = g.getTransform();
            g.translate(x + step * (i + 0.55), lane + cell * 0.12);
            BeingPainter.paint(g, being, 0, radii[i] * cell, place.light(), 77 + i);
            g.setTransform(before);
        }
        double row = y + cell * 2.3;
        for (int i = 0; i < SEVEN.size(); i++) {
            Entry entry = SEVEN.get(i);
            double cx = x + step * (i + 1);
            double aim = Math.toRadians(-90 + 28 * (i - 3));
            if (proposed) {
                entry.draw(g, Pose.at(tier).aiming(aim).after(1.3 + i), cx, row, cell, place.light(), 11 + i, zoom > 1);
            } else {
                today(g, entry.today(), tier, cx, row, cell, Math.toDegrees(aim));
            }
        }
    }

    /** A tower on a board: its cell, its look, its tier, the picks it shows, and whether it is firing. */
    private record Stand(int col, int row, Entry entry, int tier, boolean firing, Pick... picks) {
    }

    /** An enemy on a board: its look and rank, which lane it walks, and how far along it (0 to 1). */
    private record Walker(EnemyLook look, RankLook rank, double radius, int lane, double along) {
    }

    /** A level's board as the lab draws it: its size in cells, its lanes through cell centres, its towers and enemies. */
    private record Board(Place place, int cols, int rows, List<double[][]> lanes, List<Stand> stands, List<Walker> walkers) {
    }

    private static Entry look(String name) {
        return java.util.stream.Stream.concat(SEVEN.stream(), FORKS.stream()).filter(e -> e.name().startsWith(name)).findFirst()
                .orElseThrow();
    }

    private static final Board IRON_BOARD = new Board(IRON, 18, 13,
            List.of(new double[][] {{-1, 1}, {15, 1}, {16, 2}, {16, 5}, {15, 6}, {3, 6}, {2, 7}, {2, 10}, {3, 11}, {18, 11}},
                    new double[][] {{8, -1}, {8, 3}, {11, 8}, {11, 13}}),
            List.of(new Stand(3, 2, look("Sniper"), 2, false), new Stand(5, 2, look("Mortar"), 1, false),
                    new Stand(6, 0, look("Burst"), 0, false), new Stand(10, 2, look("Aerie"), 3, false),
                    new Stand(13, 2, look("Scorcher"), 2, true), new Stand(15, 4, look("Beacon"), 3, false),
                    new Stand(6, 4, look("Obelisk"), 2, false), new Stand(12, 4, look("Stormcaller"), 3, false),
                    new Stand(4, 4, look("Sniper"), 4, false), new Stand(14, 3, look("Hexer"), 2, false, Pick.DOOM),
                    new Stand(1, 8, look("Mortar"), 3, true), new Stand(4, 8, look("Dragon"), 3, false),
                    new Stand(6, 7, look("Sniper"), 1, false), new Stand(8, 8, look("Ruby"), 3, false),
                    new Stand(13, 8, look("Mortar"), 4, false, Pick.QUICK_LOAD), new Stand(15, 9, look("Shade"), 3, false),
                    new Stand(5, 10, look("Beacon"), 1, false), new Stand(9, 10, look("Burst"), 3, false),
                    new Stand(13, 10, look("Soulfire"), 3, false), new Stand(16, 8, look("Aerie"), 1, false),
                    new Stand(7, 12, look("Sniper"), 0, false), new Stand(15, 12, look("Burst"), 2, false),
                    new Stand(10, 4, look("Obelisk"), 4, false)),
            List.of(new Walker(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, 0, 0.05), new Walker(EnemyLook.SQUARE, RankLook.SOLDIER, 0.34, 0, 0.11),
                    new Walker(EnemyLook.CIRCLE, RankLook.VETERAN, 0.3, 0, 0.16), new Walker(EnemyLook.GOLEM, RankLook.SOLDIER, 0.42, 0, 0.26),
                    new Walker(EnemyLook.TEMPLAR, RankLook.VETERAN, 0.34, 0, 0.36), new Walker(EnemyLook.JUGGERNAUT, RankLook.ELITE, 0.4, 0, 0.47),
                    new Walker(EnemyLook.MENDER, RankLook.SOLDIER, 0.32, 0, 0.55), new Walker(EnemyLook.SQUARE, RankLook.ELITE, 0.34, 0, 0.66),
                    new Walker(EnemyLook.YETI, RankLook.VETERAN, 0.4, 0, 0.8), new Walker(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, 0, 0.9),
                    new Walker(EnemyLook.TRIANGLE, RankLook.SOLDIER, 0.3, 1, 0.12), new Walker(EnemyLook.GHOST, RankLook.SOLDIER, 0.3, 1, 0.3),
                    new Walker(EnemyLook.TRIANGLE, RankLook.ELITE, 0.3, 1, 0.5), new Walker(EnemyLook.COURIER, RankLook.SOLDIER, 0.3, 1, 0.68),
                    new Walker(EnemyLook.MITE, RankLook.SOLDIER, 0.2, 1, 0.82), new Walker(EnemyLook.MITE, RankLook.SOLDIER, 0.2, 1, 0.86)));

    private static final Board HIVE_BOARD = new Board(HIVE, 20, 13,
            List.<double[][]>of(new double[][] {{-1, 10}, {2, 10}, {3, 9}, {3, 2}, {2, 1}, {1, 2}, {1, 9}, {2, 10}, {11, 10}, {13, 11},
                {15, 11}, {17, 10}, {18, 8}, {18, 6}, {17, 4}, {15, 3}, {13, 3}, {11, 4}, {10, 6}, {10, 8}, {6, 8}, {6, 3}, {7, 2},
                {11, 2}, {11, -1}}),
            List.of(new Stand(2, 4, look("Sniper"), 3, false), new Stand(2, 7, look("Burst"), 1, false),
                    new Stand(4, 3, look("Mortar"), 2, false), new Stand(5, 6, look("Hexer"), 3, false, Pick.BLIGHT),
                    new Stand(4, 9, look("Beacon"), 2, false), new Stand(8, 4, look("Aerie"), 4, false),
                    new Stand(8, 6, look("Scorcher"), 1, false), new Stand(13, 6, look("Stormcaller"), 2, false),
                    new Stand(15, 6, look("Obelisk"), 3, false), new Stand(14, 8, look("Sniper"), 1, false),
                    new Stand(16, 8, look("Mortar"), 3, true, Pick.QUICK_LOAD), new Stand(12, 8, look("Burst"), 4, false),
                    new Stand(5, 12, look("Scorcher"), 3, false), new Stand(9, 12, look("Sniper"), 2, true),
                    new Stand(14, 12, look("Ruby"), 4, false), new Stand(9, 0, look("Beacon"), 0, false),
                    new Stand(13, 1, look("Mortar"), 0, false), new Stand(16, 1, look("Shade"), 4, false),
                    new Stand(19, 4, look("Sniper"), 3, false), new Stand(19, 9, look("Aerie"), 2, false),
                    new Stand(0, 5, look("Obelisk"), 1, false)),
            List.of(new Walker(EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0, 0.04), new Walker(EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0, 0.08),
                    new Walker(EnemyLook.LARVA, RankLook.SOLDIER, 0.3, 0, 0.15), new Walker(EnemyLook.HIVE_GUARD, RankLook.VETERAN, 0.38, 0, 0.24),
                    new Walker(EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0, 0.33), new Walker(EnemyLook.NURSE, RankLook.SOLDIER, 0.34, 0, 0.42),
                    new Walker(EnemyLook.DRONE, RankLook.VETERAN, 0.28, 0, 0.5), new Walker(EnemyLook.HORNET, RankLook.SOLDIER, 0.3, 0, 0.58),
                    new Walker(EnemyLook.MITE, RankLook.SOLDIER, 0.2, 0, 0.64), new Walker(EnemyLook.MITE, RankLook.SOLDIER, 0.2, 0, 0.66),
                    new Walker(EnemyLook.HIVE_GUARD, RankLook.ELITE, 0.38, 0, 0.74), new Walker(EnemyLook.COCOON, RankLook.SOLDIER, 0.32, 0, 0.82),
                    new Walker(EnemyLook.LARVA, RankLook.SOLDIER, 0.3, 0, 0.9), new Walker(EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0, 0.96)));

    /**
     * Full boards as a player sees them: many towers of mixed looks and tiers on the cells of two levels at 1x, the
     * levels' enemies walking between them, and a 2x crop, to judge whether a full board is calm or busy.
     */
    private static BufferedImage board() {
        BufferedImage image = canvas(1300, 1112);
        Graphics2D g = pen(image);
        title(g, "A full board at 1x: Iron Crossing and The Amber Hive (Tiers 0 to IV, forks; shots, birds and rings left out)", 20, 26);
        label(g, "Iron Crossing, 1x", 20, 46);
        drawBoard(g, IRON_BOARD, 20, 52, 1);
        label(g, "The Amber Hive, 1x", 640, 46);
        drawBoard(g, HIVE_BOARD, 640, 52, 1);
        label(g, "Iron Crossing at 2x: columns 0 to 15, rows 0 to 8", 20, 500);
        BufferedImage big = new BufferedImage(IRON_BOARD.cols() * CELL * 2, IRON_BOARD.rows() * CELL * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D b = pen(big);
        drawBoard(b, IRON_BOARD, 0, 0, 2);
        b.dispose();
        g.drawImage(big.getSubimage(0, 0, 16 * CELL * 2, 9 * CELL * 2 + 16), 20, 506, null);
        g.dispose();
        return image;
    }

    /** One level's board at {@code zoom}: its floor in cells, its lanes, then its towers and enemies back to front. */
    private static void drawBoard(Graphics2D g, Board board, int x, int y, double zoom) {
        double cell = CELL * zoom;
        int w = (int) (board.cols() * cell);
        int h = (int) (board.rows() * cell);
        java.awt.Shape clip = g.getClip();
        g.clipRect(x, y, w, h);
        g.setColor(board.place().floor());
        g.fillRect(x, y, w, h);
        for (int c = 0; c < board.cols(); c++) {
            for (int r = 0; r < board.rows(); r++) {
                if ((c + r) % 2 == 0) {
                    g.setColor(TowerConcepts.mix(board.place().floor(), board.place().far(), 0.18));
                    g.fillRect((int) (x + c * cell), (int) (y + r * cell), (int) Math.ceil(cell), (int) Math.ceil(cell));
                }
            }
        }
        java.awt.BasicStroke band = new java.awt.BasicStroke((float) (cell * 0.84), java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND);
        java.awt.BasicStroke dash = new java.awt.BasicStroke((float) (cell * 0.07), java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND, 1, new float[] {(float) (cell * 0.22), (float) (cell * 0.3)}, 0);
        for (double[][] lane : board.lanes()) {
            java.awt.geom.Path2D.Double line = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < lane.length; i++) {
                double px = x + (lane[i][0] + 0.5) * cell;
                double py = y + (lane[i][1] + 0.5) * cell;
                if (i == 0) {
                    line.moveTo(px, py);
                } else {
                    line.lineTo(px, py);
                }
            }
            g.setStroke(band);
            g.setColor(TowerConcepts.mix(board.place().floor(), Color.WHITE, 0.07));
            g.draw(line);
            g.setStroke(dash);
            g.setColor(new Color(board.place().lane().getRed(), board.place().lane().getGreen(), board.place().lane().getBlue(), 70));
            g.draw(line);
        }
        g.setStroke(new java.awt.BasicStroke(1));
        record Thing(double depth, Runnable paint) {
        }
        List<Thing> things = new ArrayList<>();
        List<double[]> enemies = new ArrayList<>();
        int seed = 0;
        for (Walker walker : board.walkers()) {
            double[] at = along(board.lanes().get(walker.lane()), walker.along());
            double ex = x + (at[0] + 0.5) * cell;
            double ey = y + (at[1] + 0.5) * cell;
            enemies.add(new double[] {ex, ey});
            int s = seed++;
            Being being = EnemyBeings.of(walker.look()).drawn(BeingPose.standing(walker.rank()).withGait(0.37 * s));
            things.add(new Thing(ey, () -> {
                AffineTransform before = g.getTransform();
                g.translate(ex, ey);
                BeingPainter.paint(g, being, at[2], walker.radius() * cell, board.place().light(), 77 + s);
                g.setTransform(before);
            }));
        }
        for (Stand stand : board.stands()) {
            double cx = x + (stand.col() + 0.5) * cell;
            double cy = y + (stand.row() + 0.5) * cell;
            double[] near = enemies.stream().min(java.util.Comparator.comparingDouble(e -> Math.hypot(e[0] - cx, e[1] - cy)))
                    .orElse(new double[] {cx + 1, cy});
            double aim = Math.atan2(near[1] - cy, near[0] - cx);
            int s = seed++;
            Pose pose = Pose.at(stand.tier()).aiming(aim).after(0.7 * s).thrown(stand.firing() ? 1 : 0);
            Pose shown = stand.picks().length == 0 ? pose : pose.with(stand.picks()[0], stand.picks());
            things.add(new Thing(cy + cell * 0.2, () -> stand.entry().draw(g, shown, cx, cy + cell * 0.2, cell, board.place().light(),
                    11 + s, false)));
        }
        things.sort(java.util.Comparator.comparingDouble(Thing::depth));
        things.forEach(thing -> thing.paint().run());
        g.setClip(clip);
    }

    /** The point {@code share} of the way along {@code lane}, in cells, and the heading there. */
    private static double[] along(double[][] lane, double share) {
        double total = 0;
        for (int i = 1; i < lane.length; i++) {
            total += Math.hypot(lane[i][0] - lane[i - 1][0], lane[i][1] - lane[i - 1][1]);
        }
        double left = share * total;
        for (int i = 1; i < lane.length; i++) {
            double dx = lane[i][0] - lane[i - 1][0];
            double dy = lane[i][1] - lane[i - 1][1];
            double step = Math.hypot(dx, dy);
            if (left <= step) {
                return new double[] {lane[i - 1][0] + dx * left / step, lane[i - 1][1] + dy * left / step, Math.atan2(dy, dx)};
            }
            left -= step;
        }
        double[] end = lane[lane.length - 1];
        return new double[] {end[0], end[1], 0};
    }

    /** Every proposed tower at Tiers 0 to III, with today's above it. */
    private static BufferedImage tiers() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        int rowHeight = (int) (cell * 2.3);
        int width = 1240;
        BufferedImage image = canvas(width, 60 + SEVEN.size() * (rowHeight + 22));
        Graphics2D g = pen(image);
        title(g, "Tiers at 2.5x: today's 0 to III (left four) and the proposed 0 to IV (right five)", 20, 26);
        int y = 44;
        for (Entry entry : SEVEN) {
            label(g, entry.name(), 20, y + 12);
            floor(g, 20, y + 18, 1200, rowHeight, IRON);
            g.setColor(BACK);
            g.fillRect(20 + 490, y + 18, 6, rowHeight);
            for (int tier = 0; tier < 5; tier++) {
                double base = y + 18 + rowHeight - cell * 0.6;
                if (tier < 4) {
                    today(g, entry.today(), tier, 20 + 65 + tier * 120, base, cell, -28);
                }
                entry.draw(g, Pose.at(tier).after(2.0), 20 + 580 + tier * 138, base, cell, IRON.light(), 5, false);
            }
            y += rowHeight + 22;
        }
        g.dispose();
        return image;
    }

    /** The looks a fork or a pick gives, today and proposed, at Tier III. */
    private static BufferedImage forks() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        int rowHeight = (int) (cell * 2.7);
        BufferedImage image = canvas(1240, 60 + 3 * (rowHeight + 26));
        Graphics2D g = pen(image);
        title(g, "Forks and picks, 2.5x: today's Tier III, the proposed Tier III, the proposed Tier IV", 20, 26);
        int y = 44;
        for (int proposed = 0; proposed <= 2; proposed++) {
            floor(g, 20, y + 4, 1200, rowHeight, IRON);
            for (int i = 0; i < FORKS.size(); i++) {
                Entry entry = FORKS.get(i);
                double cx = 20 + 80 + i * 150;
                double base = y + 4 + rowHeight - cell * 0.6;
                if (proposed >= 1 && 2 + proposed < entry.from() || proposed == 0 && entry.today() == null) {
                    continue;
                }
                if (proposed >= 1) {
                    entry.draw(g, Pose.at(2 + proposed).after(0.7 + i), cx, base, cell, IRON.light(), 21 + i, false);
                } else {
                    TowerPose pose = entry.name().startsWith("Dragon") ? TowerPose.idle().with(td.ui.render.TowerCue.DRAGONS_BREATH)
                            : TowerPose.idle();
                    paintToday(g, entry.today(), 3, cx, base, cell, -28, pose);
                }
                label(g, entry.name(), (int) cx - (entry.name().length() > 12 ? 70 : 30), y + 4 + rowHeight + 14);
            }
            y += rowHeight + 26;
        }
        g.dispose();
        return image;
    }

    /**
     * The Aerie family at 2.5x: for each, today's Tiers 0 to III, then the proposed 0 to IV with the nest at the top and
     * the birds that come to it when it is quiet, and its Tier III at 1x.
     */
    private static BufferedImage aeries() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        int rowHeight = (int) (cell * 3.1);
        BufferedImage image = canvas(1240, 60 + AERIES.size() * (rowHeight + 22));
        Graphics2D g = pen(image);
        title(g, "The Aerie family at 2.5x: today's 0 to III (left), the proposed 0 to IV with its eggs and today's birds, Tier III at 1x",
                20, 26);
        int y = 44;
        for (Entry entry : AERIES) {
            label(g, entry.name(), 20, y + 12);
            floor(g, 20, y + 18, 1200, rowHeight, IRON);
            g.setColor(BACK);
            g.fillRect(20 + 400, y + 18, 6, rowHeight);
            double base = y + 18 + rowHeight - cell * 0.55;
            for (int tier = 0; tier < 4 && entry.today() != null; tier++) {
                today(g, entry.today(), tier, 20 + 55 + tier * 95, base, cell * 0.8, -28);
            }
            for (int tier = entry.from(); tier <= 4; tier++) {
                entry.draw(g, nested(tier).after(1.1 + tier), 20 + 470 + tier * 140, base, cell, IRON.light(), 40 + tier, tier >= 2);
            }
            entry.draw(g, nested(3).after(1.1), 20 + 1170, base, CELL, IRON.light(), 7, false);
            y += rowHeight + 22;
        }
        g.dispose();
        return image;
    }

    /** A tier's pose with the nest it holds as the tree widens: three places, five at Tier II, seven from Tier III. */
    private static Pose nested(int tier) {
        Pose at = Pose.at(tier);
        return tier >= 3 ? at.with(Pick.NEST_SEVEN) : tier == 2 ? at.with(Pick.NEST_FIVE) : at;
    }

    /**
     * The nest on every Aerie look at 2.5x: three, five and seven places (the White tower seven, nine and eleven), then
     * sending one, two spent, Rich Brood, a Release ready and Hatching, and the widest nest at 1x.
     */
    private static BufferedImage nests() {
        double cell = CELL * 2.5;
        int rowHeight = (int) (cell * 2.2);
        String[] heads = {"3 places", "5", "7", "sending one", "two spent", "Rich Brood", "Release ready", "Hatching", "1x"};
        BufferedImage image = canvas(1240, 76 + AERIES.size() * (rowHeight + 22));
        Graphics2D g = pen(image);
        title(g, "The nest of eggs on every Aerie look (2.5x, Tier III; the White tower and the blend at IV; birds left out)", 20, 26);
        for (int c = 0; c < heads.length; c++) {
            label(g, heads[c], 20 + 20 + c * 132, 48);
        }
        int y = 58;
        for (Entry entry : AERIES) {
            int tier = Math.max(3, entry.from());
            Pose base = Pose.at(tier);
            Pose widest = base.with(Pick.NEST_SEVEN);
            Pose[] poses = {base, base.with(Pick.NEST_FIVE), widest, widest.with(Pick.NEST_SEVEN, Pick.SENDING),
                    widest.with(Pick.NEST_SEVEN, Pick.SPENT), widest.with(Pick.NEST_SEVEN, Pick.RICH_BROOD),
                    widest.with(Pick.NEST_SEVEN, Pick.RELEASE_READY), widest.with(Pick.NEST_SEVEN, Pick.HATCHING)};
            label(g, entry.name(), 20, y + 12);
            floor(g, 20, y + 18, 1200, rowHeight, IRON);
            double ground = y + 18 + rowHeight - cell * 0.5;
            for (int c = 0; c < poses.length; c++) {
                entry.draw(g, poses[c].after(1.1), 20 + 66 + c * 132, ground, cell, IRON.light(), 60 + c, false);
            }
            entry.draw(g, widest.after(1.1), 20 + 66 + 8 * 132, ground, CELL, IRON.light(), 7, false);
            y += rowHeight + 22;
        }
        g.dispose();
        return image;
    }

    /** A working sheet, not kept: every look at Tier III and Tier IV at 5x, to judge its shapes. */
    private static BufferedImage close() {
        double cell = CELL * 5;
        List<Entry> all = new ArrayList<>(SEVEN);
        all.addAll(FORKS);
        int columns = 6;
        int rows = (all.size() * 2 + columns - 1) / columns;
        int box = 300;
        BufferedImage image = canvas(columns * box + 20, rows * box + 40);
        Graphics2D g = pen(image);
        for (int i = 0; i < all.size() * 2; i++) {
            Entry entry = all.get(i / 2);
            int tier = 3 + i % 2;
            int x = 10 + (i % columns) * box;
            int y = 20 + (i / columns) * box;
            floor(g, x + 2, y + 2, box - 4, box - 4, IRON);
            label(g, entry.name() + " " + tier, x + 8, y + 16);
            if (tier >= entry.from()) {
                entry.draw(g, Pose.at(tier).after(1.4), x + box / 2.0, y + box - cell * 0.42, cell, IRON.light(), 9, false);
            }
        }
        g.dispose();
        return image;
    }

    /** A cue today's tower shows, as today's tower shows it and as the proposal does. */
    private record Cue(String name, TowerLook look, TowerPose today, Entry entry, Pose proposed) {
    }

    /**
     * Every cue a tower shows today on its own picture (its {@code TowerCue}s, the Sniper's focus stacks and its
     * frenzy): today's tower with it at 2.5x on the left, the proposal with it on the right.
     */
    private static BufferedImage cues() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        double aim = Math.toRadians(-28);
        TowerPose idle = TowerPose.idle();
        Entry sniper = SEVEN.get(0);
        Entry mortar = SEVEN.get(2);
        Entry scorcher = SEVEN.get(3);
        List<Cue> cues = List.of(
                new Cue("Sniper: nothing held", TowerLook.SNIPER, idle, sniper, Pose.at(3)),
                new Cue("Sniper: Steady Aim at full focus", TowerLook.SNIPER, idle.withStacks(5), sniper,
                        Pose.at(3).with(Pick.FOCUS)),
                new Cue("Sniper: Keen Eye at full focus", TowerLook.SNIPER, idle.withStacks(5).with(TowerCue.KEEN_FOCUS), sniper,
                        Pose.at(3).with(Pick.KEEN_FOCUS)),
                new Cue("Sniper: Headhunter hunting its target", TowerLook.SNIPER, idle.with(TowerCue.HEADHUNTER), sniper,
                        Pose.at(3).with(Pick.HEADHUNTER)),
                new Cue("Sniper: the Fourth Shot loaded", TowerLook.SNIPER, idle.with(TowerCue.FOURTH_SHOT), sniper,
                        Pose.at(3).with(Pick.FOURTH_SHOT)),
                new Cue("Sniper: a Silver Round next", TowerLook.SNIPER, idle.with(TowerCue.SILVER_ROUND), sniper,
                        Pose.at(3).with(Pick.SILVER_ROUND)),
                new Cue("Sniper: a Hollow Point next", TowerLook.SNIPER, idle.with(TowerCue.HOLLOW_POINT), sniper,
                        Pose.at(3).with(Pick.HOLLOW_POINT)),
                new Cue("Sniper: reach past its base (long barrel)", TowerLook.SNIPER, idle.with(TowerCue.LONG_BARREL), sniper,
                        Pose.at(3).with(Pick.LONG_BARREL)),
                new Cue("Sniper: Frenzy (Killing Spree)", TowerLook.SNIPER, idle.with(TowerCue.FRENZY).withBeat(1), sniper,
                        Pose.at(3).with(Pick.FRENZY).after(0.31)),
                new Cue("Mortar: reach past its base (long barrel)", TowerLook.MORTAR, idle.with(TowerCue.LONG_BARREL), mortar,
                        Pose.at(3).with(Pick.LONG_BARREL)),
                new Cue("Mortar: three shells loaded (volley)", TowerLook.MORTAR, idle.with(TowerCue.VOLLEY), mortar,
                        Pose.at(3).with(Pick.VOLLEY)),
                new Cue("Scorcher: streaming", TowerLook.SCORCHER, idle.with(TowerCue.STREAMING), scorcher,
                        Pose.at(3).with(Pick.STREAMING)),
                new Cue("Scorcher: reach past its base (long nozzle)", TowerLook.SCORCHER, idle.with(TowerCue.LONG_BARREL), scorcher,
                        Pose.at(3).with(Pick.LONG_BARREL)),
                new Cue("Stormcaller: a full ability waits (charged)", TowerLook.STORMCALLER, idle.with(TowerCue.CHARGED),
                        FORKS.get(0), Pose.at(3).with(Pick.CHARGED)),
                new Cue("Hexer: a full ability waits (charged)", TowerLook.HEXER, idle.with(TowerCue.CHARGED), FORKS.get(1),
                        Pose.at(3).with(Pick.CHARGED)),
                new Cue("Obelisk: an enemy held at full Toll (charged)", TowerLook.OBELISK, idle.with(TowerCue.CHARGED),
                        SEVEN.get(5), Pose.at(3).with(Pick.CHARGED)),
                new Cue("Aerie: Release ready", TowerLook.AERIE, idle.with(TowerCue.RELEASE_READY), SEVEN.get(4),
                        Pose.at(3).with(Pick.RELEASE_READY)),
                new Cue("Ruby: Release ready", TowerLook.RUBY, idle.with(TowerCue.RELEASE_READY), FORKS.get(4),
                        Pose.at(3).with(Pick.RELEASE_READY)),
                new Cue("Shade: Release ready", TowerLook.SHADE, idle.with(TowerCue.RELEASE_READY), FORKS.get(5),
                        Pose.at(3).with(Pick.RELEASE_READY)),
                new Cue("Beacon: Daylight", TowerLook.BEACON, idle.with(TowerCue.DAYLIGHT), SEVEN.get(6),
                        Pose.at(3).with(Pick.DAYLIGHT)));
        int columns = 3;
        int boxW = 400;
        int boxH = (int) (cell * 2.7);
        int rows = (cues.size() + columns - 1) / columns;
        BufferedImage image = canvas(1240, 60 + rows * (boxH + 30));
        Graphics2D g = pen(image);
        title(g, "Cues a tower shows today, at Tier III and 2.5x: today's (left) and the proposal's (right)", 20, 26);
        for (int i = 0; i < cues.size(); i++) {
            Cue cue = cues.get(i);
            int x = 20 + (i % columns) * (boxW + 10);
            int y = 44 + (i / columns) * (boxH + 30);
            label(g, cue.name(), x, y + 12);
            floor(g, x, y + 18, boxW, boxH, IRON);
            double base = y + 18 + boxH - cell * 0.6;
            paintToday(g, cue.look(), 3, x + 100, base, cell, Math.toDegrees(aim), cue.today());
            cue.entry().draw(g, cue.proposed().aiming(aim).after(1.2), x + 290, base, cell, IRON.light(), 4 + i, false);
        }
        g.dispose();
        return image;
    }

    /** A node or state the review proposes a look for: the tower without it (left) and with it (right). */
    private record NodeLook(String name, Entry entry, Pose without, Pose with) {
    }

    /** Every look the review proposes for a node or state that shows nothing today, and the Mortar's rack and pump. */
    private static BufferedImage nodes() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        double aim = Math.toRadians(-28);
        Entry sniper = SEVEN.get(0);
        Entry burst = SEVEN.get(1);
        Entry mortar = SEVEN.get(2);
        Entry scorcher = SEVEN.get(3);
        Entry aerie = SEVEN.get(4);
        Entry beacon = SEVEN.get(6);
        Pose plain = Pose.at(3);
        List<NodeLook> looks = List.of(
                new NodeLook("Sniper: Executioner (red sash, a tally of executions)", sniper, plain, plain.with(Pick.EXECUTIONER)),
                new NodeLook("Sniper: Executioner, its target can be executed (lens red)", sniper, plain.with(Pick.EXECUTIONER),
                        plain.with(Pick.EXECUTIONER, Pick.EXECUTABLE)),
                new NodeLook("Sniper: Deep Breath / Unbroken Aim at full focus", sniper, plain.with(Pick.FOCUS),
                        plain.with(Pick.DEEP_FOCUS)),
                new NodeLook("Sniper: Fourth Shot owned (a magazine of four)", sniper, plain, plain.with(Pick.MAGAZINE)),
                new NodeLook("Burst: Long Throw (a longer arm)", burst, plain, plain.with(Pick.LONG_BARREL)),
                new NodeLook("Burst: Flint Stones (a knapped shard)", burst, plain, plain.with(Pick.FLINT_STONES)),
                new NodeLook("Burst: Sharp Stones (spikes in the stone)", burst, plain, plain.with(Pick.SHARP_STONES)),
                new NodeLook("Burst: Hard Stones (larger, darker)", burst, plain, plain.with(Pick.HARD_STONES)),
                new NodeLook("Stormcaller: an Arc primed for the next shot", FORKS.get(0), plain, plain.with(Pick.ARC_PRIMED)),
                new NodeLook("Mortar: today's rack (every kind it loads) and pump", mortar, plain,
                        plain.lit(TowerConcepts.SHELL_NORMAL, TowerConcepts.SHELL_HEAVY, TowerConcepts.SHELL_NAPALM,
                                TowerConcepts.SHELL_FLARE, TowerConcepts.SHELL_NUKE)),
                new NodeLook("Mortar: pumping (needle swings red) as it reloads", mortar, plain.reloading(0.2), plain),
                new NodeLook("Mortar: a Nuke loaded (the bore glows)", mortar, plain, plain.with(Pick.NUKE)),
                new NodeLook("Scorcher: Wide Nozzle (a fan mouth)", scorcher, plain, plain.with(Pick.WIDE_NOZZLE)),
                new NodeLook("Aerie: freezes toward a Release (notches lit)", aerie, plain, plain.with(Pick.RELEASE_COUNT)),
                new NodeLook("Beacon: Kinship (today's panes, in the lit types' colours)", beacon, plain,
                        plain.lit(TowerConcepts.SNIPER, TowerConcepts.MORTAR, TowerConcepts.AERIE)),
                new NodeLook("Beacon: Searchlight (the lantern's light, white, on the strongest)", beacon, plain,
                        plain.with(Pick.SEARCHLIGHT)),
                new NodeLook("Beacon: Last Light (the lantern's light, ember, on the one about to leak)", beacon, plain,
                        plain.with(Pick.LAST_LIGHT)),
                new NodeLook("Beacon: Ringleader (the lantern's light, gold, a gold finial)", beacon, plain, plain.with(Pick.RINGLEADER)));
        int columns = 3;
        int boxW = 400;
        int boxH = (int) (cell * 2.7);
        int rows = (looks.size() + columns - 1) / columns;
        BufferedImage image = canvas(1240, 60 + rows * (boxH + 30));
        Graphics2D g = pen(image);
        title(g, "Proposed looks for what shows nothing today, at Tier III and 2.5x: without (left) and with (right)", 20, 26);
        for (int i = 0; i < looks.size(); i++) {
            NodeLook look = looks.get(i);
            int x = 20 + (i % columns) * (boxW + 10);
            int y = 44 + (i / columns) * (boxH + 30);
            label(g, look.name(), x, y + 12);
            floor(g, x, y + 18, boxW, boxH, IRON);
            double base = y + 18 + boxH - cell * 0.6;
            look.entry().draw(g, look.without().aiming(aim).after(1.2), x + 100, base, cell, IRON.light(), 4 + i, false);
            look.entry().draw(g, look.with().aiming(aim).after(1.2), x + 290, base, cell, IRON.light(), 4 + i, false);
        }
        g.dispose();
        return image;
    }

    /** A look a pick gives its tower. */
    private record Variant(String name, Design design) {
    }

    /** What a pick or a node changes on its tower: each at Tier III beside its 1x picture, and at Tier IV. */
    private static BufferedImage picks() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        Color[] three = {TowerConcepts.SNIPER, TowerConcepts.MORTAR, TowerConcepts.AERIE};
        Color[] six = {TowerConcepts.SNIPER, TowerConcepts.BURST, TowerConcepts.MORTAR, TowerConcepts.SCORCHER,
            TowerConcepts.AERIE, TowerConcepts.OBELISK};
        List<String> titles = List.of(
                "Stormcaller, the Storm cluster: its coil alone, with Shockwave (its coil turned to rings of light widening to its foot), with Thunderstrike (a forked rod under a small storm)",
                "Hexer: what flows in the glass is the hexes it owns; Backlash threads rose through either",
                "Mortar, the Loading cluster: Barrage and Carpet Bombing plain, Quick Load a hopper and chute",
                "Scorcher, the Burning cluster: a sun's crown, a red band and a pool of slag, a canister of cold",
                "Beacon: the Prism's crystal, and a bead on the footing for each tower type its light carries",
                "Obelisk, the stone: its own rune, Burden's bar over a chevron, Gravity's spiral, Umbra's eclipsed disc");
        List<List<Variant>> rows = List.of(
                List.of(new Variant("Arc only", TowerConcepts::stormcaller),
                        new Variant("Shockwave", p -> TowerConcepts.stormcaller(p.with(Pick.SHOCKWAVE))),
                        new Variant("Thunderstrike", p -> TowerConcepts.stormcaller(p.with(Pick.THUNDERSTRIKE)))),
                List.of(new Variant("No hex yet", TowerConcepts::hexer),
                        new Variant("Doom", p -> TowerConcepts.hexer(p.with(Pick.DOOM))),
                        new Variant("Blight", p -> TowerConcepts.hexer(p.with(Pick.BLIGHT))),
                        new Variant("Doom and Backlash", p -> TowerConcepts.hexer(p.with(Pick.DOOM, Pick.BACKLASH))),
                        new Variant("Blight and Backlash", p -> TowerConcepts.hexer(p.with(Pick.BLIGHT, Pick.BACKLASH)))),
                List.of(new Variant("No Loading pick", TowerConcepts::mortar),
                        new Variant("Barrage", p -> TowerConcepts.mortar(p.with(Pick.BARRAGE))),
                        new Variant("Carpet Bombing", p -> TowerConcepts.mortar(p.with(Pick.CARPET_BOMBING))),
                        new Variant("Quick Load", p -> TowerConcepts.mortar(p.with(Pick.QUICK_LOAD)))),
                List.of(new Variant("No Burning pick", p -> TowerConcepts.scorcher(p, false, false)),
                        new Variant("Heatstroke", p -> TowerConcepts.scorcher(p.with(Pick.HEATSTROKE), false, false)),
                        new Variant("Meltdown", p -> TowerConcepts.scorcher(p.with(Pick.MELTDOWN), false, false)),
                        new Variant("Thermal Shock", p -> TowerConcepts.scorcher(p.with(Pick.THERMAL_SHOCK), false, false)),
                        new Variant("Meltdown, Dragon's Breath", p -> TowerConcepts.scorcher(p.with(Pick.MELTDOWN), false, true))),
                List.of(new Variant("No Prism", TowerConcepts::beacon),
                        new Variant("Prism, nothing lit", p -> TowerConcepts.beacon(p.with(Pick.PRISM))),
                        new Variant("Prism, three types", p -> TowerConcepts.beacon(p.with(Pick.PRISM).lit(three))),
                        new Variant("Prism, all six", p -> TowerConcepts.beacon(p.with(Pick.PRISM).lit(six)))),
                List.of(new Variant("Obelisk", TowerConcepts::obelisk),
                        new Variant("Burden", p -> TowerConcepts.obelisk(p.with(Pick.BURDEN))),
                        new Variant("Gravity", p -> TowerConcepts.obelisk(p.with(Pick.GRAVITY))),
                        new Variant("Umbra", p -> TowerConcepts.obelisk(p.with(Pick.UMBRA)))));
        int rowHeight = (int) (cell * 2.6);
        BufferedImage image = canvas(1240, 60 + rows.size() * (2 * rowHeight + 46));
        Graphics2D g = pen(image);
        title(g, "What a pick shows on its tower: Tier III at 2.5x with its 1x picture, then Tier IV", 20, 26);
        int y = 44;
        for (int row = 0; row < rows.size(); row++) {
            label(g, titles.get(row), 20, y + 12);
            for (int tier = 3; tier <= 4; tier++) {
                int top = y + 18 + (tier - 3) * (rowHeight + 4);
                floor(g, 20, top, 1200, rowHeight, IRON);
                List<Variant> variants = rows.get(row);
                for (int i = 0; i < variants.size(); i++) {
                    double cx = 20 + 110 + i * 236;
                    double base = top + rowHeight - cell * 0.62;
                    Pose pose = Pose.at(tier).after(0.9 + 0.4 * i);
                    tower(g, variants.get(i).design().drawn(pose), cx, base, cell, IRON.light(), 31 + i);
                    if (tier == 3) {
                        tower(g, variants.get(i).design().drawn(pose), cx + 92, base, CELL, IRON.light(), 31 + i);
                        label(g, variants.get(i).name(), (int) cx - 50, top + 14);
                    }
                }
            }
            y += 2 * rowHeight + 46;
        }
        g.dispose();
        return image;
    }

    /** One strip of the moments sheet: what it shows, and the look drawn at each of its six frames. */
    private record Moment(String caption, Entry entry, java.util.function.IntFunction<Pose> frame) {
    }

    /** How far a shot has thrown a tower back over the six frames of a strip: at rest, the act, then settling. */
    private static final double[] ACT = {0, 1, 0.56, 0.25, 0.06, 0};
    /** The Stormcaller's: it gathers over two frames, lets go on the fourth, and settles. */
    private static final double[] GATHER = {0, 0.35, 0.7, 1, 0.3, 0};

    /** Every tower's moments as strips of six frames: waking, each tower's act, a tier rising. */
    private static BufferedImage motion() {
        double zoom = 2.5;
        double cell = CELL * zoom;
        int rowHeight = (int) (cell * 2.3);
        double aim = Math.toRadians(-25);
        List<Moment> moments = List.of(
                new Moment("Sleep and wake: between waves the lamp is low and the barrel hangs; the wave wakes it", SEVEN.get(0),
                        f -> Pose.at(2).aiming(Math.toRadians(24)).awake(f / 5.0).after(f * 0.4)),
                new Moment("Sniper: the hood swells and the barrel slides back on the tick it fires, then eases forward",
                        SEVEN.get(0), f -> Pose.at(2).aiming(aim).thrown(ACT[f])),
                new Moment("Burst: the arm stands up against the bar, the stone gone, then winds back down as it reloads",
                        SEVEN.get(1), f -> Pose.at(2).thrown(f == 0 ? 0 : 1 - (f - 1) / 4.0)),
                new Moment("Mortar: it pumps: squats on spread legs, the barrel slides down its length, a flash, and it stands",
                        SEVEN.get(2), f -> Pose.at(2).aiming(aim).thrown(ACT[f])),
                new Moment("Mortar: the reload: an arm lifts a shell off the pile in an arc and drops it into the mouth",
                        SEVEN.get(2), f -> Pose.at(2).aiming(aim).reloading(new double[] {0.04, 0.25, 0.45, 0.62, 0.8, 0.95}[f])),
                new Moment("Sniper, Fourth Shot: after the fourth shot the spent magazine drops and a fresh one slides in",
                        SEVEN.get(0), f -> Pose.at(2).aiming(aim).with(TowerConcepts.Pick.MAGAZINE)
                                .reloading(new double[] {0.02, 0.2, 0.38, 0.6, 0.75, 0.95}[f])),
                new Moment("Scorcher: the tank swells as it pours", SEVEN.get(3), f -> Pose.at(2).aiming(aim).thrown(ACT[f])),
                new Moment("Stormcaller: the ball shrinks white as it gathers, then lets go in a flash", FORKS.get(0),
                        f -> Pose.at(3).thrown(GATHER[f]).after(f * 0.2)),
                new Moment("Hexer: the claws open and the glass flares as it casts", FORKS.get(1),
                        f -> Pose.at(3).with(TowerConcepts.Pick.DOOM).thrown(ACT[f]).after(f * 0.3)),
                new Moment("Aerie: a missile leaves; the tip flashes and the spire sways back off it", SEVEN.get(4),
                        f -> Pose.at(3).aiming(aim).thrown(ACT[f]).after(f * 0.2)),
                new Moment("Obelisk: a Knell: the stone shakes and its rune flares", SEVEN.get(5),
                        f -> Pose.at(2).thrown(f == 0 ? 0 : 1 - (f - 1) / 4.0).after(0.4 + f * 0.013)),
                new Moment("Beacon: a pulse runs out of the lantern", SEVEN.get(6), f -> Pose.at(2).thrown(ACT[f])),
                new Moment("A tier bought or opened: the work drops squat and wide, rises past its height and settles a step taller",
                        SEVEN.get(4), f -> Pose.at(f < 1 ? 1 : 2).risen(f < 1 ? 1 : (f - 1) / 4.0 + 0.02)));
        BufferedImage image = canvas(1240, 60 + moments.size() * (rowHeight + 22));
        Graphics2D g = pen(image);
        title(g, "Moments, six frames each at 2.5x (the proposal's poses, drawn by the lab)", 20, 26);
        int y = 44;
        for (Moment moment : moments) {
            label(g, moment.caption(), 20, y + 12);
            floor(g, 20, y + 18, 1200, rowHeight, IRON);
            for (int frame = 0; frame < 6; frame++) {
                double cx = 20 + 110 + frame * 196;
                double base = y + 18 + rowHeight - cell * 0.6;
                moment.entry().draw(g, moment.frame().apply(frame), cx, base, cell, IRON.light(), 3, false);
            }
            y += rowHeight + 22;
        }
        g.dispose();
        return image;
    }

    /** A loop of the seven towers: asleep, waking as enemies come and firing at them as they pass. */
    private static List<BufferedImage> life() {
        double zoom = 2;
        double cell = CELL * zoom;
        int frames = 60;
        List<BufferedImage> film = new ArrayList<>();
        for (int f = 0; f < frames; f++) {
            double seconds = f * 0.08;
            BufferedImage image = new BufferedImage(920, 250, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = pen(image);
            floor(g, 0, 0, 920, 250, IRON);
            double lane = cell * 0.8;
            g.setColor(TowerConcepts.mix(IRON.floor(), Color.WHITE, 0.07));
            g.fillRect(0, (int) (lane - cell * 0.42), 920, (int) (cell * 0.84));
            double walked = -80 + f * (920 + 160) / (double) frames;
            EnemyLook[] walkers = {EnemyLook.CIRCLE, EnemyLook.SQUARE, EnemyLook.CIRCLE};
            for (int i = 0; i < walkers.length; i++) {
                double ex = walked - i * 70;
                Being being = EnemyBeings.of(walkers[i]).drawn(BeingPose.standing(RankLook.GRUNT).withGait((ex / 46.0) % 1 + 1));
                AffineTransform before = g.getTransform();
                g.translate(ex, lane + cell * 0.1);
                BeingPainter.paint(g, being, 0, 0.31 * cell, IRON.light(), 77 + i);
                g.setTransform(before);
            }
            double step = 920 / (double) (SEVEN.size() + 1);
            for (int i = 0; i < SEVEN.size(); i++) {
                double cx = step * (i + 1);
                double cy = cell * 2.9;
                double near = Math.abs(walked - 35 - cx);
                double wake = Math.clamp(1.6 - near / 260.0, 0, 1);
                double aim = wake > 0.2 ? Math.atan2(lane - cy, walked - cx) : Math.toRadians(-60 + 25 * Math.sin(seconds * 0.8 + i));
                double cycle = (seconds * (1.1 + 0.13 * i) + i * 0.37) % 1;
                double recoil = wake > 0.6 ? Math.pow(Math.max(0, 1 - cycle * 2.2), 2) : 0;
                Pose pose = Pose.at(2).aiming(aim).awake(wake).after(seconds).thrown(recoil);
                SEVEN.get(i).draw(g, pose, cx, cy, cell, IRON.light(), 11 + i, wake < 0.2);
            }
            g.dispose();
            film.add(image);
        }
        return film;
    }

    // ------------------------------------------------------------------ painting

    private static void tower(Graphics2D g, Being being, double cx, double cy, double cell, SceneLight light, long seed) {
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        BeingPainter.paint(g, being, 0, cell, light, seed);
        g.setTransform(before);
    }

    private static void today(Graphics2D g, TowerLook look, int tier, double cx, double cy, double cell, double aimDegrees) {
        paintToday(g, look, tier, cx, cy, cell, aimDegrees, TowerPose.idle());
    }

    private static void paintToday(Graphics2D g, TowerLook look, int tier, double cx, double cy, double cell, double aimDegrees,
            TowerPose pose) {
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        g.scale(cell, cell);
        TowerArtGame.paint(g, look, tier, pose, aimDegrees);
        g.setTransform(before);
    }

    private static void floor(Graphics2D g, int x, int y, int w, int h, Place place) {
        g.setPaint(new GradientPaint(0, y, place.far(), 0, y + h, place.floor()));
        g.fillRect(x, y, w, h);
    }

    private static BufferedImage canvas(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BACK);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    private static Graphics2D pen(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    private static void title(Graphics2D g, String text, int x, int y) {
        g.setFont(TITLE_FONT);
        g.setColor(TITLE);
        g.drawString(text, x, y);
    }

    private static void label(Graphics2D g, String text, int x, int y) {
        g.setFont(LABEL_FONT);
        g.setColor(LABEL);
        g.drawString(text, x, y);
    }

    private static void gif(File file, List<BufferedImage> frames, int delayMillis) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersBySuffix("gif").next();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(stream);
            writer.prepareWriteSequence(null);
            for (BufferedImage frame : frames) {
                IIOMetadata metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame), null);
                String format = metadata.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(format);
                IIOMetadataNode control = child(root, "GraphicControlExtension");
                control.setAttribute("disposalMethod", "none");
                control.setAttribute("userInputFlag", "FALSE");
                control.setAttribute("transparentColorFlag", "FALSE");
                control.setAttribute("delayTime", Integer.toString(delayMillis / 10));
                control.setAttribute("transparentColorIndex", "0");
                IIOMetadataNode extensions = child(root, "ApplicationExtensions");
                IIOMetadataNode loop = new IIOMetadataNode("ApplicationExtension");
                loop.setAttribute("applicationID", "NETSCAPE");
                loop.setAttribute("authenticationCode", "2.0");
                loop.setUserObject(new byte[] {1, 0, 0});
                extensions.appendChild(loop);
                metadata.setFromTree(format, root);
                writer.writeToSequence(new IIOImage(frame, null, metadata), null);
            }
            writer.endWriteSequence();
        }
        writer.dispose();
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (int i = 0; i < root.getLength(); i++) {
            if (root.item(i).getNodeName().equalsIgnoreCase(name)) {
                return (IIOMetadataNode) root.item(i);
            }
        }
        IIOMetadataNode node = new IIOMetadataNode(name);
        root.appendChild(node);
        return node;
    }
}
