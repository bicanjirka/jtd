import td.board.BoardGround;
import td.board.BoardLight;
import td.enemy.BodyArchetype;
import td.enemy.Rank;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.ui.EnemyArtGame;
import td.ui.being.BodyExtent;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyStrides;
import td.ui.paint.SceneLight;
import td.ui.render.AffixLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Roster sheets of the enemies' looks, painted by the game's own painter: for each look a strip on its level's floor
 * (eight facings at 1x and 3x, its turn at 2x as Grunt and Champion, its five ranks, the poses of a stride, a cast winding up, a death, its cloaked ghost), and one
 * line-up of every given look side by side at 1x and 2x at their real body sizes. Lab code.
 * {@code EnemyRosterSheets <outDir> <LOOK,LOOK,...|all> [gif] [floor=<level index>] [line-up=<width at 1x>]}: with
 * {@code line-up=}, only the line-up, a picture a zoom, each that many pixels wide times its zoom.
 */
public final class EnemyRosterSheets {

    private static final Color BACK = new Color(0x0d0e10);
    private static final Color TITLE = new Color(0xf0f0f0);
    private static final Color LABEL = new Color(0xa8acb4);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    private static final int WIDTH = 1240;
    /** The zooms a line-up is seen at. */
    private static final int[] ZOOMS = {1, 2};
    /** What a rank may have grown past the extent its marks go by, in body radii. */
    private static final double GROWN = 0.5;
    private static final Set<EnemyLook> HIVE = Set.of(EnemyLook.WARDEN, EnemyLook.HORNET, EnemyLook.DRONE,
            EnemyLook.HIVE_GUARD, EnemyLook.NURSE, EnemyLook.LARVA, EnemyLook.COCOON);
    private static final Set<EnemyLook> BRONZE = Set.of(EnemyLook.BRONZE_BULL, EnemyLook.TALOS, EnemyLook.MINOTAUR);
    private static final Set<EnemyLook> SANDS = Set.of(EnemyLook.SANDLING, EnemyLook.TIMEKEEPER, EnemyLook.GLASS_SENTINEL,
            EnemyLook.REAVER, EnemyLook.KEEPER);
    private static final Set<EnemyLook> STORM = Set.of(EnemyLook.RAINCLOUD, EnemyLook.RAINDROP, EnemyLook.GALE, EnemyLook.THUNDER,
            EnemyLook.LIGHTNING);
    private static final Set<EnemyLook> RIFT = Set.of(EnemyLook.MIRAGE, EnemyLook.MIRROR_IMAGE, EnemyLook.HERALD, EnemyLook.ECLIPSE,
            EnemyLook.MONOLITH);

    private static List<LevelDefinition> levels;
    private static int floorOverride = -1;

    private EnemyRosterSheets() {
    }

    /** A level's floor, a lane across it and its light. */
    private record Place(Color floor, Color lane, SceneLight light) {
        static Place of(LevelDefinition level) {
            BoardGround ground = level.ground();
            Color floor = new Color(ground.floorRgb());
            BoardLight light = ground.light();
            return new Place(floor, mix(floor, Color.WHITE, 0.07), SceneLight.of(light));
        }
    }

    @FunctionalInterface
    private interface Art {
        void paint(Graphics2D g, Place place);
    }

    private record Cell(String label, int width, Place place, Art art) {
    }

    private static final class Sheet {
        private final BufferedImage image;
        private final Graphics2D g;
        private final int width;
        private int y = 12;

        Sheet(int width, int height) {
            this.width = width;
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            this.g = this.image.createGraphics();
            this.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            this.g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            this.g.setColor(BACK);
            this.g.fillRect(0, 0, width, height);
        }

        void title(String text) {
            this.y += 8;
            this.g.setFont(TITLE_FONT);
            this.g.setColor(TITLE);
            this.g.drawString(text, 16, this.y + 12);
            this.y += 22;
        }

        /** A row of cells, each on its floor, each art standing {@code foot} below the cell's top; it wraps. */
        void row(int height, int foot, List<Cell> cells) {
            int x = 16;
            int tallest = height;
            for (Cell cell : cells) {
                if (x + cell.width() > this.width - 8) {
                    this.y += tallest + 22;
                    x = 16;
                }
                this.g.setColor(cell.place().floor());
                this.g.fillRect(x, this.y, cell.width(), height);
                this.g.setColor(cell.place().lane());
                this.g.fillRect(x, this.y + foot - 6, cell.width(), 12);
                java.awt.Shape clip = this.g.getClip();
                AffineTransform before = this.g.getTransform();
                this.g.clipRect(x, this.y, cell.width(), height);
                this.g.translate(x + cell.width() / 2.0, this.y + foot);
                cell.art().paint(this.g, cell.place());
                this.g.setTransform(before);
                this.g.setClip(clip);
                this.g.setFont(LABEL_FONT);
                this.g.setColor(LABEL);
                this.g.drawString(cell.label(), x + 2, this.y + height + 13);
                x += cell.width() + 6;
            }
            this.y += tallest + 22;
        }

        void write(File file) throws Exception {
            this.g.dispose();
            file.getParentFile().mkdirs();
            ImageIO.write(this.image.getSubimage(0, 0, this.width, Math.min(this.image.getHeight(), this.y + 8)), "png", file);
            System.out.println("OK wrote " + file);
        }
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "target/enemy-roster");
        List<EnemyLook> looks = args.length < 2 || args[1].equalsIgnoreCase("all") ? List.of(EnemyLook.values())
                : Arrays.stream(args[1].split(",")).map(name -> EnemyLook.valueOf(name.trim().toUpperCase(Locale.ROOT))).toList();
        boolean gif = false;
        int lineUp = 0;
        for (int i = 2; i < args.length; i++) {
            if (args[i].equals("gif")) {
                gif = true;
            } else if (args[i].startsWith("floor=")) {
                floorOverride = Integer.parseInt(args[i].substring("floor=".length()));
            } else if (args[i].startsWith("line-up=")) {
                lineUp = Integer.parseInt(args[i].substring("line-up=".length()));
            }
        }
        levels = new BuiltInLevelCatalog().levels();
        if (lineUp > 0) {
            for (int zoom : ZOOMS) {
                Sheet sheet = new Sheet(lineUp * zoom, 4000 * zoom);
                lineUp(sheet, looks, zoom);
                sheet.write(new File(out, "line-up-" + zoom + "x.png"));
            }
            return;
        }
        for (EnemyLook look : looks) {
            strip(look, new File(out, look.name().toLowerCase(Locale.ROOT) + ".png"));
        }
        Sheet both = new Sheet(WIDTH, 3200);
        for (int zoom : ZOOMS) {
            lineUp(both, looks, zoom);
        }
        both.write(new File(out, "line-up.png"));
        if (gif) {
            walk(looks, new File(out, "walk.gif"));
        }
    }

    private static Place placeOf(EnemyLook look) {
        int level = floorOverride >= 0 ? floorOverride
                : HIVE.contains(look) ? 0 : BRONZE.contains(look) ? 1 : SANDS.contains(look) ? 2 : STORM.contains(look) ? 3
                : RIFT.contains(look) ? 4 : 5;
        return Place.of(levels.get(level));
    }

    /** The body radius the game gives {@code look} at {@code rank}, on its own board of 32 pixels a cell. */
    static float radius(EnemyLook look, RankLook rank) {
        for (BodyArchetype archetype : BodyArchetype.values()) {
            if (EnemyFrameBuilder.lookFor(archetype) == look) {
                try {
                    Method radiusOn = BodyArchetype.class.getDeclaredMethod("radiusOn", int.class, Rank.class);
                    radiusOn.setAccessible(true);
                    return (float) radiusOn.invoke(archetype, 32, Rank.values()[rank.ordinal()]);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalArgumentException("No body is drawn as " + look);
    }

    /** The body as the board draws it at ({@code x}, {@code y}), {@code sixths} of a stride walked: as many show alike in every look. */
    private static EnemyBodyDraw body(EnemyLook look, RankLook rank, double facing, int sixths, float cast, float cloak) {
        return walked(look, rank, facing, sixths / 6f + 0.02f, cast, cloak);
    }

    private static EnemyBodyDraw walked(EnemyLook look, RankLook rank, double facing, float strides, float cast, float cloak) {
        float r = radius(look, rank);
        float walked = strides * EnemyStrides.strideLength(look, r);
        return new EnemyBodyDraw(look, 0f, 0f, facing, r, cloak, rank, walked, cast, 0, AffixLook.NONE);
    }

    private static Art drawn(EnemyDraw draw, double zoom) {
        return (g, place) -> {
            g.scale(zoom, zoom);
            EnemyArtGame.paintEnemy(g, draw, place.light());
        };
    }

    /** How big a cell must be for {@code look} at {@code zoom}: wide, tall, and where its foot stands. */
    private static int[] cellOf(EnemyLook look, double zoom) {
        BodyExtent extent = EnemyExtents.of(look, RankLook.CHAMPION);
        float r = radius(look, RankLook.CHAMPION);
        int wide = (int) Math.ceil(2 * (extent.reach() + GROWN) * r * zoom) + 24;
        int above = (int) Math.ceil((extent.above() + 0.4 + GROWN) * r * zoom) + 10;
        int below = (int) Math.ceil((extent.beneath() + 0.3) * r * zoom) + 10;
        return new int[] {Math.max(wide, 56), above + below, above};
    }

    private static void strip(EnemyLook look, File file) throws Exception {
        Place place = placeOf(look);
        Sheet sheet = new Sheet(WIDTH, 2600);
        String name = look.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        int[] one = cellOf(look, 1);
        int[] three = cellOf(look, 3);
        sheet.title(name + ": eight facings, east first, clockwise, at 1x and 3x (1x is the board at 32 px a cell)");
        List<Cell> facings = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            facings.add(new Cell(i == 0 ? "1x" : "", one[0], place, drawn(body(look, RankLook.GRUNT, i * Math.PI / 4, 1, 0f, 0f), 1)));
        }
        sheet.row(one[1], one[2], facings);
        facings.clear();
        for (int i = 0; i < 8; i++) {
            facings.add(new Cell(i == 0 ? "3x" : "", three[0], place, drawn(body(look, RankLook.GRUNT, i * Math.PI / 4, 1, 0f, 0f), 3)));
        }
        sheet.row(three[1], three[2], facings);

        int[] two = cellOf(look, 2);
        sheet.title("The turn at 2x, Grunt then Champion: does every part keep its place and every face its tone?");
        for (RankLook rank : List.of(RankLook.GRUNT, RankLook.CHAMPION)) {
            List<Cell> turn = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                turn.add(new Cell(i == 0 ? rank.name().toLowerCase(Locale.ROOT) : "", two[0], place,
                        drawn(body(look, rank, i * Math.PI / 4, 1, 0f, 0f), 2)));
            }
            sheet.row(two[1], two[2], turn);
        }

        sheet.title("Ranks, Grunt to Boss, each at its own body size, walking south-east");
        List<Cell> ranks = new ArrayList<>();
        for (RankLook rank : RankLook.values()) {
            String label = rank.name().charAt(0) + rank.name().substring(1).toLowerCase(Locale.ROOT);
            ranks.add(new Cell(label + " 3x", three[0], place, drawn(body(look, rank, Math.PI / 4, 1, 0f, 0f), 3)));
        }
        for (RankLook rank : RankLook.values()) {
            ranks.add(new Cell("1x", one[0], place, drawn(body(look, rank, Math.PI / 4, 1, 0f, 0f), 1)));
        }
        sheet.row(three[1], three[2], ranks);

        int poses = EnemyStrides.gaitPoses(look);
        sheet.title("One stride in " + poses + " poses, walking east, at 3x and 1x");
        List<Cell> gait = new ArrayList<>();
        for (int i = 0; i < poses; i++) {
            gait.add(new Cell(i == 0 ? "3x" : "", three[0], place, drawn(walked(look, RankLook.GRUNT, 0, (i + 0.5f) / poses, 0f, 0f), 3)));
        }
        for (int i = 0; i < poses; i++) {
            gait.add(new Cell(i == 0 ? "1x" : "", one[0], place, drawn(walked(look, RankLook.GRUNT, 0, (i + 0.5f) / poses, 0f, 0f), 1)));
        }
        sheet.row(three[1], three[2], gait);

        sheet.title("A cast winding up (none, a third, two thirds, full), a death, and the cloaked ghost, facing south-west");
        double facing = Math.toRadians(135);
        List<Cell> moments = new ArrayList<>();
        float[] windUp = {0f, 0.34f, 0.67f, 1f};
        for (float c : windUp) {
            moments.add(new Cell("cast " + Math.round(c * 100) + "%", three[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, c, 0f), 3)));
        }
        float[] gone = {0.1f, 0.3f, 0.5f, 0.7f, 0.9f};
        for (float d : gone) {
            EnemyFadeDraw fade = new EnemyFadeDraw(body(look, RankLook.GRUNT, facing, 0, 0f, 0f), d);
            moments.add(new Cell("death " + Math.round(d * 100) + "%", three[0], place, drawn(fade, 3)));
        }
        moments.add(new Cell("half cloaked", three[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, 0f, 0.5f), 3)));
        moments.add(new Cell("hidden", three[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, 0f, 1f), 3)));
        sheet.row(three[1], three[2], moments);
        List<Cell> small = new ArrayList<>();
        for (float c : windUp) {
            small.add(new Cell("1x", one[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, c, 0f), 1)));
        }
        for (float d : gone) {
            small.add(new Cell("", one[0], place, drawn(new EnemyFadeDraw(body(look, RankLook.GRUNT, facing, 0, 0f, 0f), d), 1)));
        }
        small.add(new Cell("", one[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, 0f, 0.5f), 1)));
        small.add(new Cell("", one[0], place, drawn(body(look, RankLook.GRUNT, facing, 1, 0f, 1f), 1)));
        sheet.row(one[1], one[2], small);
        sheet.write(file);
    }

    /** Every given look side by side, Grunt and Champion, each on its own floor. */
    private static void lineUp(Sheet sheet, List<EnemyLook> looks, int zoom) {
        sheet.title("Line-up at " + zoom + "x, Grunt then Champion, walking south-east, each at its real body size");
        int height = 0;
        int foot = 0;
        List<Cell> cells = new ArrayList<>();
        for (EnemyLook look : looks) {
            int[] cell = cellOf(look, zoom);
            height = Math.max(height, cell[1]);
            foot = Math.max(foot, cell[2]);
            Place place = placeOf(look);
            String name = look.name().toLowerCase(Locale.ROOT).replace('_', ' ');
            cells.add(new Cell(name, cell[0], place, drawn(body(look, RankLook.GRUNT, Math.PI / 4, 1, 0f, 0f), zoom)));
            cells.add(new Cell("champion", cell[0], place, drawn(body(look, RankLook.CHAMPION, Math.PI / 4, 1, 0f, 0f), zoom)));
        }
        sheet.row(height, foot, cells);
    }

    /** The looks walking a ring at 2.5x and at 1x, so stride and turning show together. */
    private static void walk(List<EnemyLook> looks, File file) throws Exception {
        int frames = 96;
        Place place = placeOf(looks.getFirst());
        List<BufferedImage> film = new ArrayList<>();
        for (int f = 0; f < frames; f++) {
            BufferedImage image = new BufferedImage(760, 420, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(place.floor());
            g.fillRect(0, 0, 760, 420);
            ring(g, looks, f, frames, 250, 215, 150, 2.5, place);
            ring(g, looks, f, frames, 610, 215, 60, 1, place);
            g.dispose();
            film.add(image);
        }
        Film.gif(file, film, 50);
        System.out.println("OK wrote " + file);
    }

    private static void ring(Graphics2D g, List<EnemyLook> looks, int frame, int frames, double cx, double cy, double radius, double zoom,
            Place place) {
        record Walker(EnemyBodyDraw body, double x, double y) {
        }
        List<Walker> walkers = new ArrayList<>();
        int shown = Math.min(looks.size(), 8);
        for (int i = 0; i < shown; i++) {
            EnemyLook look = looks.get(i);
            double turn = 2 * Math.PI * ((double) frame / frames + (double) i / shown);
            double heading = turn + Math.PI / 2;
            float walked = (float) (turn * radius / zoom);
            EnemyBodyDraw body = new EnemyBodyDraw(look, 0f, 0f, heading, radius(look, RankLook.GRUNT), 0f, RankLook.GRUNT,
                    walked, 0f, 0, AffixLook.NONE);
            walkers.add(new Walker(body, cx + radius * Math.cos(turn), cy + radius * Math.sin(turn)));
        }
        walkers.sort(java.util.Comparator.comparingDouble(Walker::y));
        for (Walker w : walkers) {
            AffineTransform before = g.getTransform();
            g.translate(w.x(), w.y());
            g.scale(zoom, zoom);
            EnemyArtGame.paintEnemy(g, w.body(), place.light());
            g.setTransform(before);
        }
    }

    private static Color mix(Color from, Color to, double share) {
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * share),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * share),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * share));
    }
}
