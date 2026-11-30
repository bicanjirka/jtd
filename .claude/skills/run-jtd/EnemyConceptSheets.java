import td.board.BoardLight;
import td.ui.enemy.EnemyConcepts;
import td.ui.enemy.EnemyConcepts.Pilot;
import td.ui.enemy.EnemyConcepts.Pose;
import td.ui.enemy.EnemyConcepts.Shading;
import td.ui.paint.SceneLight;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The concept sheets of the enemy visual revamp: six pilot beings beside today's bodies, turning, walking, by rank and
 * in their moments, on the floors they walk. Lab code; {@code EnemyConceptSheets <outDir> [gif]}.
 */
public final class EnemyConceptSheets {

    private static final Color BACK = new Color(0x0d0e10);
    private static final Color TITLE = new Color(0xf0f0f0);
    private static final Color LABEL = new Color(0xa8acb4);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    private static final String[] RANKS = {"Grunt", "Soldier", "Veteran", "Elite", "Boss"};
    private static final double EAST = 0;
    private static final double SOUTH_WEST = Math.toRadians(135);
    /** Which concept the sheets show: the built figures, or the painted beings. */
    private static Shading style = Shading.FACETS;

    /** A floor and the light over it. */
    private record Place(Color floor, Color lane, SceneLight light) {
    }

    private static final Place IRON = new Place(new Color(0x24262A), new Color(0x2F3237),
            SceneLight.of(BoardLight.of(0xFFD8B0, 0x101828, 0x5A5650)));
    private static final Place HIVE = new Place(new Color(0x33251A), new Color(0x3F2E1F),
            SceneLight.of(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)));

    @FunctionalInterface
    private interface Art {
        void paint(Graphics2D g, double x, double y);
    }

    private record Cell(String label, int width, Place place, Art art) {
    }

    private static final class Sheet {
        private final BufferedImage image;
        private final Graphics2D g;
        private int y = 16;

        Sheet(int width, int height) {
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            this.g = this.image.createGraphics();
            this.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            this.g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            this.g.setColor(BACK);
            this.g.fillRect(0, 0, width, height);
        }

        void title(String text) {
            this.y += 10;
            this.g.setFont(TITLE_FONT);
            this.g.setColor(TITLE);
            this.g.drawString(text, 20, this.y + 12);
            this.y += 24;
        }

        void note(String text) {
            this.g.setFont(LABEL_FONT);
            this.g.setColor(LABEL);
            this.g.drawString(text, 20, this.y + 8);
            this.y += 18;
        }

        /** A row of cells, each a patch of floor with its art standing {@code foot} below the patch's top. */
        void row(int height, int foot, List<Cell> cells) {
            int x = 20;
            for (Cell cell : cells) {
                this.g.setColor(cell.place.floor);
                this.g.fillRect(x, this.y, cell.width, height);
                this.g.setColor(cell.place.lane);
                this.g.fillRect(x, this.y + foot - 7, cell.width, 14);
                java.awt.Shape clip = this.g.getClip();
                this.g.clipRect(x, this.y, cell.width, height);
                cell.art.paint(this.g, x + cell.width / 2.0, this.y + foot);
                this.g.setClip(clip);
                this.g.setFont(LABEL_FONT);
                this.g.setColor(LABEL);
                this.g.drawString(cell.label, x + 2, this.y + height + 13);
                x += cell.width + 6;
            }
            this.y += height + 24;
        }

        void write(File file) throws Exception {
            this.g.dispose();
            file.getParentFile().mkdirs();
            ImageIO.write(this.image.getSubimage(0, 0, this.image.getWidth(), Math.min(this.image.getHeight(), this.y + 10)), "png", file);
            System.out.println("OK wrote " + file);
        }
    }

    private static Place placeOf(Pilot pilot) {
        return pilot == Pilot.HORNET || pilot == Pilot.WARDEN ? HIVE : IRON;
    }

    private static Art today(Pilot pilot, int rank, double facing, double zoom) {
        // Today's body is placed by its top's centre; its side falls below it.
        return (g, x, y) -> EnemyConcepts.paintToday(g, pilot, x, y - pilot.radius(rank) * zoom * 0.3, facing,
                pilot.radius(rank) * zoom, placeOf(pilot).light());
    }

    private static Art being(Pilot pilot, int rank, Pose pose, double facing, double zoom, Shading shading) {
        return (g, x, y) -> EnemyConcepts.paint(g, pilot, rank, pose, x, y, facing, pilot.radius(rank) * zoom,
                placeOf(pilot).light(), shading);
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "target/enemy-concepts");
        boolean painted = args.length > 1 && args[1].equals("painted");
        style = painted ? Shading.PAINTED : Shading.FACETS;
        String prefix = painted ? "painted-" : "figures-";
        pilots(new File(out, prefix + "pilots.png"));
        turning(new File(out, prefix + "turning.png"));
        motion(new File(out, prefix + "motion.png"));
        if (args.length > 2) {
            walk(new File(out, prefix + "walk.gif"));
        }
    }

    private static void pilots(File file) throws Exception {
        Sheet sheet = new Sheet(1180, 1800);
        sheet.title((style == Shading.PAINTED ? "Enemy visual revamp, painted concept" : "Enemy visual revamp, built-figure concept") + ": today's body and the proposed being");
        sheet.note("Each row: today at 1x and 3x, the being at 1x and 3x walking east, then walking south-west. 1x is the board at 32 px a cell.");
        for (Pilot pilot : Pilot.values()) {
            Place place = placeOf(pilot);
            int rank = 0;
            double big = pilot == Pilot.WARDEN ? 2 : 3;
            int height = pilot == Pilot.WARDEN ? 150 : 104;
            int foot = pilot == Pilot.WARDEN ? 96 : 70;
            int wide = pilot == Pilot.WARDEN ? 190 : 130;
            String zoom = pilot == Pilot.WARDEN ? "2x" : "3x";
            Pose pose = Pose.walking(0.12);
            List<Cell> cells = new ArrayList<>();
            cells.add(new Cell(name(pilot) + ", today 1x", 110, place, today(pilot, rank, EAST, 1)));
            cells.add(new Cell("today " + zoom, wide, place, today(pilot, rank, EAST, big)));
            cells.add(new Cell("proposed 1x", 110, place, being(pilot, rank, pose, EAST, 1, style)));
            cells.add(new Cell("proposed " + zoom, wide, place, being(pilot, rank, pose, EAST, big, style)));
            cells.add(new Cell("south-west 1x", 110, place, being(pilot, rank, pose, SOUTH_WEST, 1, style)));
            cells.add(new Cell("south-west " + zoom, wide, place, being(pilot, rank, pose, SOUTH_WEST, big, style)));
            sheet.row(height, foot, cells);
        }
        sheet.title("A wave on the lane at 1x, and at the default window's zoom");
        for (double zoom : new double[] {1, 1.22}) {
            List<Cell> cells = new ArrayList<>();
            for (boolean proposed : new boolean[] {false, true}) {
                cells.add(new Cell((proposed ? "proposed " : "today ") + zoom + "x", 520, IRON, (g, x, y) -> {
                    Pilot[] wave = {Pilot.WALKER, Pilot.WALKER, Pilot.KNIGHT, Pilot.WALKER, Pilot.MENDER, Pilot.KNIGHT, Pilot.KNIGHT,
                        Pilot.GOLEM, Pilot.WALKER, Pilot.WALKER, Pilot.MENDER, Pilot.GOLEM, Pilot.KNIGHT, Pilot.WALKER};
                    int[] ranks = {0, 0, 0, 1, 0, 2, 0, 0, 0, 3, 0, 0, 3, 0};
                    for (int i = 0; i < wave.length; i++) {
                        double at = x - 235 + i * 36;
                        if (proposed) {
                            being(wave[i], ranks[i], Pose.walking(i * 0.23 % 1), EAST, zoom, style).paint(g, at, y);
                        } else {
                            today(wave[i], ranks[i], EAST, zoom).paint(g, at, y);
                        }
                    }
                }));
            }
            sheet.row(64, 44, cells);
        }
        sheet.title("Rank in the body: the Knight, Grunt to Boss, at the sizes the game gives each rank");
        sheet.note(style == Shading.PAINTED
                ? "Soldier is the Grunt with a badge. Veteran: a pale rim round the shield. Elite: a plume and pauldrons. Boss: a gold rim, a cape and a bigger plume."
                : "Soldier is the Grunt with a badge. Veteran: a pale band on the shield. Elite: a crest and wider shoulders. Boss: gold band and a banner.");
        for (double zoom : new double[] {3, 1}) {
            List<Cell> cells = new ArrayList<>();
            for (int rank = 0; rank < 5; rank++) {
                int r = rank;
                cells.add(new Cell(RANKS[rank] + (zoom == 1 ? " 1x" : " 3x"), zoom == 1 ? 110 : 170, IRON,
                        (g, x, y) -> {
                            being(Pilot.KNIGHT, r, Pose.walking(0.12), EAST, zoom, style).paint(g, x - 30 * zoom / 3, y);
                        }));
                if (zoom == 3) {
                    cells.set(cells.size() - 1, new Cell(RANKS[rank] + " 3x, east and south", 210, IRON, (g, x, y) -> {
                        being(Pilot.KNIGHT, r, Pose.walking(0.12), EAST, zoom, style).paint(g, x - 50, y);
                        being(Pilot.KNIGHT, r, Pose.walking(0.12), Math.PI / 2, zoom, style).paint(g, x + 50, y);
                    }));
                }
            }
            sheet.row(zoom == 3 ? 210 : 70, zoom == 3 ? 150 : 48, cells);
        }
        sheet.write(file);
    }

    private static void turning(File file) throws Exception {
        Sheet sheet = new Sheet(1180, 1900);
        sheet.title("Turning: eight of the 64 kept facings, east first, clockwise");
        boolean painted = style == Shading.PAINTED;
        if (!painted) {
            sheet.note("Top of each pair: every side one shade and tops rimmed (how bodies are lit today). Bottom: each face toned by the way it faces the light.");
        }
        Pilot[] cast = painted ? new Pilot[] {Pilot.WALKER, Pilot.KNIGHT, Pilot.MENDER, Pilot.GOLEM, Pilot.HORNET, Pilot.WARDEN}
                : new Pilot[] {Pilot.KNIGHT, Pilot.WALKER, Pilot.HORNET, Pilot.GOLEM};
        Shading[] shadings = painted ? new Shading[] {Shading.PAINTED} : new Shading[] {Shading.ONE_SHADE, Shading.FACETS};
        for (Pilot pilot : cast) {
            double big = pilot == Pilot.WARDEN ? 1.6 : 3;
            for (Shading shading : shadings) {
                for (double zoom : new double[] {big, 1}) {
                    List<Cell> cells = new ArrayList<>();
                    for (int i = 0; i < 8; i++) {
                        double facing = i * Math.PI / 4;
                        String how = painted ? "" : shading == Shading.FACETS ? ", by facing" : ", one shade";
                        String label = i == 0 ? name(pilot) + how + " " + zoom + "x" : "";
                        cells.add(new Cell(label, zoom == 1 ? (pilot == Pilot.WARDEN ? 80 : 60) : 124, placeOf(pilot),
                                being(pilot, 0, Pose.walking(0.12), facing, zoom, shading)));
                    }
                    boolean small = zoom == 1 && pilot != Pilot.WARDEN;
                    sheet.row(small ? 44 : 100, small ? 30 : 68, cells);
                }
            }
        }
        sheet.write(file);
    }

    private static void motion(File file) throws Exception {
        Sheet sheet = new Sheet(1180, 1300);
        sheet.title("Gait: one stride in six kept poses, chosen by the distance walked");
        for (Pilot pilot : new Pilot[] {Pilot.WALKER, Pilot.KNIGHT, Pilot.GOLEM, Pilot.HORNET}) {
            List<Cell> cells = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                cells.add(new Cell(i == 0 ? name(pilot) + " 3x" : "", 124, placeOf(pilot),
                        being(pilot, 0, Pose.walking(i / 6.0), EAST, 3, style)));
            }
            for (int i = 0; i < 6; i++) {
                cells.add(new Cell(i == 0 ? "1x" : "", 50, placeOf(pilot),
                        being(pilot, 0, Pose.walking(i / 6.0), EAST, 1, style)));
            }
            sheet.row(100, 68, cells);
        }
        List<Cell> queen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            queen.add(new Cell(i == 0 ? "Warden 2x" : "", 190, HIVE, being(Pilot.WARDEN, 0, Pose.walking(i / 4.0), EAST, 2, style)));
        }
        sheet.row(140, 92, queen);

        sheet.title("Moments: a cast winding up, a death by material");
        List<Cell> cast = new ArrayList<>();
        double[] wind = {0, 0.35, 0.7, 1};
        for (int i = 0; i < wind.length; i++) {
            double c = wind[i];
            cast.add(new Cell(i == 0 ? "Mender: walking" : "wind-up " + Math.round(c * 100) + "%", 150, IRON,
                    being(Pilot.MENDER, 0, new Pose(0.12, c, 0), EAST, 3, style)));
        }
        for (int i = 0; i < wind.length; i++) {
            double c = wind[i];
            cast.add(new Cell(i == 0 ? "1x" : "", 60, IRON, being(Pilot.MENDER, 0, new Pose(0.12, c, 0), EAST, 1, style)));
        }
        sheet.row(120, 86, cast);
        List<Cell> death = new ArrayList<>();
        double[] gone = {0, 0.2, 0.45, 0.7, 0.9};
        for (int i = 0; i < gone.length; i++) {
            double d = gone[i];
            death.add(new Cell(i == 0 ? "Golem: alive" : "falling apart " + Math.round(d * 100) + "%", 150, IRON,
                    being(Pilot.GOLEM, 0, new Pose(0.12, 0, d), EAST, 3, style)));
        }
        for (int i = 0; i < gone.length; i++) {
            double d = gone[i];
            death.add(new Cell(i == 0 ? "1x" : "", 60, IRON, being(Pilot.GOLEM, 0, new Pose(0.12, 0, d), EAST, 1, style)));
        }
        sheet.row(110, 76, death);
        sheet.write(file);
    }

    /** Everyone walking a ring at 2.5x and at 1x, so gait and turning show together. */
    private static void walk(File file) throws Exception {
        int frames = 96;
        List<BufferedImage> film = new ArrayList<>();
        Pilot[] cast = {Pilot.WALKER, Pilot.KNIGHT, Pilot.MENDER, Pilot.GOLEM, Pilot.HORNET};
        for (int f = 0; f < frames; f++) {
            BufferedImage image = new BufferedImage(760, 420, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(IRON.floor);
            g.fillRect(0, 0, 760, 420);
            ring(g, cast, f, frames, 250, 215, 150, 2.5);
            ring(g, cast, f, frames, 610, 215, 60, 1);
            g.dispose();
            film.add(image);
        }
        Film.gif(file, film, 50);
        System.out.println("OK wrote " + file);
    }

    private static void ring(Graphics2D g, Pilot[] cast, int frame, int frames, double cx, double cy, double radius, double zoom) {
        record Walker(Pilot pilot, double x, double y, double facing, double gait) {
        }
        List<Walker> walkers = new ArrayList<>();
        for (int i = 0; i < cast.length; i++) {
            double turn = 2 * Math.PI * ((double) frame / frames + (double) i / cast.length);
            double walked = turn * radius;
            double stride = cast[i].radius(0) * zoom * 2.4;
            walkers.add(new Walker(cast[i], cx + radius * Math.cos(turn), cy + radius * Math.sin(turn), turn + Math.PI / 2,
                    walked / stride % 1));
        }
        walkers.sort(java.util.Comparator.comparingDouble(Walker::y));
        for (Walker w : walkers) {
            EnemyConcepts.paint(g, w.pilot, w.pilot == Pilot.KNIGHT ? 3 : 0, Pose.walking(w.gait), w.x, w.y, w.facing,
                    w.pilot.radius(w.pilot == Pilot.KNIGHT ? 3 : 0) * zoom, IRON.light(), style);
        }
    }

    private static String name(Pilot pilot) {
        String lower = pilot.name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
