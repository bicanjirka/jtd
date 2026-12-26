package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A maze in the dark. A torch goes in along a thread, finds what waits in the heart, and goes back the way it came. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MazeScene implements MenuScene {

    private static final double CELL = 62;
    private static final double WALL = 11;
    private static final double WALL_FACE = 17;
    private static final double LIGHT = 265;
    private static final double WALK = 118;
    private static final double STAY = 2.4;
    /** How far on its way the torch is as the place begins to move. */
    private static final double BEGINS_AT = 0.72;
    /** How long before the torch arrives the one in the heart is heard to stir. */
    private static final double STIRS = 1;
    private static final int SEED = 23;

    private static final Color FLOOR = new Color(0x17130D);
    private static final Color FLOOR_JOINT = new Color(0x221C13);
    private static final Color TOP = new Color(0x2C261B);
    private static final Color TOP_LIT = new Color(0xC2A476);
    private static final Color FACE = new Color(0x0E0C09);
    private static final Color FACE_LIT = new Color(0x6E522F);
    private static final Color THREAD = new Color(0xC23B32);
    private static final Color FLAME = new Color(0xFFB454);
    private static final Color FLAME_CORE = new Color(0xFFF1C4);
    private static final Color BRONZE = new Color(0x8A5A2C);
    private static final Color HORN = new Color(0xD9C6A0);

    private Maze maze = new Maze(0, 0, 0, 0, new boolean[0][0], new boolean[0][0], List.of());

    /** The passages that are open to the east and south of each cell, and the way in to the heart, in cells. */
    private record Maze(int columns, int rows, int heartColumn, int heartRow, boolean[][] east, boolean[][] south, List<int[]> way) {

        private static Maze dug(int columns, int rows, int heartColumn, int heartRow) {
            boolean[][] east = new boolean[columns][rows];
            boolean[][] south = new boolean[columns][rows];
            int[][] from = new int[columns][rows];
            for (int[] column : from) {
                Arrays.fill(column, -1);
            }
            ArrayDeque<int[]> open = new ArrayDeque<>();
            open.push(new int[] {heartColumn, heartRow});
            from[heartColumn][heartRow] = heartRow * columns + heartColumn;
            int turn = 0;
            while (!open.isEmpty()) {
                int[] at = open.peek();
                boolean isStuck = true;
                int first = (int) (Noise.of(SEED, turn++) * 4);
                for (int i = 0; i < 4 && isStuck; i++) {
                    int side = (first + i) % 4;
                    int x = at[0] + (side == 0 ? 1 : side == 1 ? -1 : 0);
                    int y = at[1] + (side == 2 ? 1 : side == 3 ? -1 : 0);
                    if (x < 0 || y < 0 || x >= columns || y >= rows || from[x][y] >= 0) {
                        continue;
                    }
                    from[x][y] = at[1] * columns + at[0];
                    if (side < 2) {
                        east[Math.min(x, at[0])][y] = true;
                    } else {
                        south[x][Math.min(y, at[1])] = true;
                    }
                    open.push(new int[] {x, y});
                    isStuck = false;
                }
                if (isStuck) {
                    open.pop();
                }
            }
            return new Maze(columns, rows, heartColumn, heartRow, east, south, way(from, columns, heartColumn, heartRow));
        }

        /** From the last cells before the heart, as far back as the torch needs for one walk. */
        private static List<int[]> way(int[][] from, int columns, int heartColumn, int heartRow) {
            List<int[]> longest = List.of();
            for (int x = Math.max(0, heartColumn - 3); x < Math.min(from.length, heartColumn + 5); x++) {
                for (int y = Math.max(0, heartRow - 3); y < Math.min(from[0].length, heartRow + 3); y++) {
                    ArrayList<int[]> back = new ArrayList<>();
                    int[] at = {x, y};
                    while (at[0] != heartColumn || at[1] != heartRow) {
                        back.add(at);
                        int before = from[at[0]][at[1]];
                        at = new int[] {before % columns, before / columns};
                    }
                    back.add(at);
                    if (back.size() > longest.size() && back.size() <= 17) {
                        longest = back;
                    }
                }
            }
            return longest;
        }
    }

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double cell = CELL * view.unit();
        int before = (int) Math.ceil(view.focusX() / cell) + 1;
        int above = (int) Math.ceil(view.focusY() / cell) + 1;
        int columns = before + (int) Math.ceil((view.width() - view.focusX()) / cell) + 1;
        int rows = above + (int) Math.ceil((view.height() - view.focusY()) / cell) + 1;
        if (this.maze.columns != columns || this.maze.rows != rows || this.maze.heartColumn != before || this.maze.heartRow != above) {
            this.maze = Maze.dug(columns, rows, before, above);
        }
        double left = view.focusX() - (before + 0.5) * cell;
        double top = view.focusY() - (above + 0.5) * cell;

        double length = this.maze.way.size() - 1.0;
        double walk = this.walk();
        double phase = SceneInk.wrapped(seconds + walk * BEGINS_AT, 2 * (walk + STAY));
        double along = phase < walk ? phase / walk : phase < walk + STAY ? 1 : phase < 2 * walk + STAY ? 1 - (phase - walk - STAY) / walk : 0;
        double gone = Easing.inOut(along) * 0.35 + along * 0.65;
        double[] torch = this.onWay(gone * length, left, top, cell);

        paintFloor(g, view, left, top, cell);
        double flicker = 1 + 0.03 * Math.sin(seconds * 11) + 0.02 * Math.sin(seconds * 17.3);
        double reach = LIGHT * view.unit() * flicker;
        SceneInk.glow(g, torch[0], torch[1], reach, FLAME, 0.5);
        this.paintThread(g, gone * length, left, top, cell, view.unit());
        double woken = SceneInk.near(Math.hypot(torch[0] - view.focusX(), torch[1] - view.focusY()), 4.5 * cell);
        this.paintWalls(g, left, top, cell, torch, reach, view.unit());
        paintBull(g, view.focusX(), view.focusY(), cell * 0.6, woken, seconds);
        paintTorch(g, torch[0], torch[1], view.unit(), seconds);
    }

    /** How long the torch takes from the far end of its way to the heart, in seconds. */
    private double walk() {
        return (this.maze.way.size() - 1) * CELL / WALK;
    }

    @Override
    public long beatsBy(double seconds) {
        double walk = this.walk();
        return this.maze.way.isEmpty() ? 0 : 1 + (long) Math.floor((seconds + STIRS - walk * (1 - BEGINS_AT)) / (2 * (walk + STAY)));
    }

    /** The point {@code at} cells along the way from its far end to the heart. */
    private double[] onWay(double at, double left, double top, double cell) {
        int i = Math.clamp((int) at, 0, this.maze.way.size() - 2);
        double share = Math.min(1, at - i);
        int[] from = this.maze.way.get(i);
        int[] to = this.maze.way.get(i + 1);
        double stop = i == this.maze.way.size() - 2 ? Math.min(share, 0.45) : share;
        return new double[] {left + (from[0] + (to[0] - from[0]) * stop + 0.5) * cell,
                top + (from[1] + (to[1] - from[1]) * stop + 0.5) * cell};
    }

    private static void paintFloor(Graphics2D g, SceneView view, double left, double top, double cell) {
        g.setColor(FLOOR);
        g.fill(new Rectangle2D.Double(0, 0, view.width(), view.height()));
        g.setColor(FLOOR_JOINT);
        double slab = cell / 2;
        for (int row = 0; top + row * slab < view.height(); row++) {
            double y = top + row * slab;
            g.fill(new Rectangle2D.Double(0, y, view.width(), 1));
            for (double x = left + (row % 2) * slab / 2; x < view.width(); x += slab) {
                g.fill(new Rectangle2D.Double(x, y, 1, slab));
            }
        }
    }

    private void paintThread(Graphics2D g, double gone, double left, double top, double cell, double u) {
        Path2D.Double thread = new Path2D.Double();
        for (double at = 0; at < gone; at += 0.25) {
            double[] point = this.onWay(at, left, top, cell);
            FlatShapes.to(thread, point[0] + Math.sin(at * 2.3) * 4 * u, point[1] + Math.cos(at * 1.7) * 4 * u + 5 * u);
        }
        double[] hand = this.onWay(gone, left, top, cell);
        FlatShapes.to(thread, hand[0], hand[1] + 5 * u);
        g.setColor(THREAD);
        g.setStroke(new BasicStroke((float) (2.6 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(thread);
    }

    private void paintWalls(Graphics2D g, double left, double top, double cell, double[] torch, double reach, double u) {
        double thick = WALL * u;
        double face = WALL_FACE * u;
        for (int y = 0; y < this.maze.rows; y++) {
            for (int x = 0; x < this.maze.columns; x++) {
                if (!this.maze.east[x][y]) {
                    paintWall(g, left + (x + 1) * cell - thick / 2, top + y * cell - thick / 2 - face / 2, thick, cell + thick, face, torch, reach);
                }
            }
            for (int x = 0; x < this.maze.columns; x++) {
                if (!this.maze.south[x][y]) {
                    paintWall(g, left + x * cell - thick / 2, top + (y + 1) * cell - thick / 2 - face / 2, cell + thick, thick, face, torch, reach);
                }
            }
        }
    }

    private static void paintWall(Graphics2D g, double x, double y, double width, double height, double face, double[] torch, double reach) {
        double middleX = x + width / 2;
        double foot = y + height + face;
        double lit = SceneInk.near(Math.hypot(middleX - torch[0], y + height / 2 - torch[1]), reach * 1.05);
        // A wall turns its face to the torch little by little as the torch passes its foot.
        double faced = lit * (0.12 + 0.88 * Easing.inOut((torch[1] + face - foot) / (reach * 0.12) + 0.5));
        g.setColor(SceneInk.between(FACE, FACE_LIT, faced));
        g.fill(new Rectangle2D.Double(x, y + height - 1, width, face + 1));
        g.setColor(SceneInk.between(TOP, TOP_LIT, lit * 0.8));
        g.fill(new Rectangle2D.Double(x, y, width, height));
    }

    private static void paintTorch(Graphics2D g, double x, double y, double u, double seconds) {
        double sway = Math.sin(seconds * 7) * 2 * u;
        double tall = (17 + 2.5 * Math.sin(seconds * 9.1)) * u;
        SceneInk.glow(g, x, y - 4 * u, 46 * u, FLAME, 0.75);
        paintFlame(g, x, y + 4 * u, 7.5 * u, tall, sway, FLAME);
        paintFlame(g, x, y + 3 * u, 4 * u, tall * 0.6, sway * 0.6, FLAME_CORE);
    }

    private static void paintFlame(Graphics2D g, double x, double y, double wide, double tall, double sway, Color color) {
        Path2D.Double flame = new Path2D.Double();
        flame.moveTo(x + sway, y - tall);
        flame.curveTo(x + wide * 0.4, y - tall * 0.6, x + wide, y - wide * 0.8, x + wide * 0.7, y);
        flame.curveTo(x + wide * 0.4, y + wide * 0.6, x - wide * 0.4, y + wide * 0.6, x - wide * 0.7, y);
        flame.curveTo(x - wide, y - wide * 0.8, x - wide * 0.4, y - tall * 0.6, x + sway, y - tall);
        g.setColor(color);
        g.fill(flame);
    }

    /** The bull's head, from above and before it; its eyes open as the light comes near. */
    private static void paintBull(Graphics2D g, double x, double y, double r, double woken, double seconds) {
        double breath = Math.sin(seconds * 1.6) * r * 0.02;
        Color dark = SceneInk.between(FACE, BRONZE, 0.25 + woken * 0.55);
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double horn = new Path2D.Double();
            horn.moveTo(x + side * r * 0.3, y - r * 0.3);
            horn.curveTo(x + side * r * 0.95, y - r * 0.25, x + side * r * 1.05, y - r * 0.75, x + side * r * 0.78, y - r * 1.05);
            horn.curveTo(x + side * r * 0.82, y - r * 0.7, x + side * r * 0.62, y - r * 0.55, x + side * r * 0.25, y - r * 0.58);
            horn.closePath();
            g.setColor(SceneInk.between(TOP, HORN, 0.2 + woken * 0.8));
            g.fill(horn);
        }
        g.setColor(dark);
        g.fill(FlatShapes.polygon(new double[] {x - r * 0.42, y - r * 0.6}, new double[] {x + r * 0.42, y - r * 0.6},
                new double[] {x + r * 0.5, y - r * 0.15}, new double[] {x + r * 0.28, y + r * 0.62 + breath},
                new double[] {x - r * 0.28, y + r * 0.62 + breath}, new double[] {x - r * 0.5, y - r * 0.15}));
        g.setColor(SceneInk.between(dark, FACE, 0.45));
        g.fill(FlatShapes.polygon(new double[] {x, y - r * 0.6}, new double[] {x + r * 0.42, y - r * 0.6},
                new double[] {x + r * 0.5, y - r * 0.15}, new double[] {x + r * 0.28, y + r * 0.62 + breath}, new double[] {x, y + r * 0.62 + breath}));
        double open = Easing.inOut(0.45, 0.8, woken) * r * 0.1;
        for (int side = -1; side <= 1 && open > 0.2; side += 2) {
            double eye = x + side * r * 0.24;
            SceneInk.glow(g, eye, y - r * 0.14, r * 0.4, THREAD, 0.7 * woken);
            g.setColor(FLAME);
            g.fill(FlatShapes.polygon(new double[] {eye - side * r * 0.12, y - r * 0.08}, new double[] {eye + side * r * 0.13, y - r * 0.2 - open * 0.3},
                    new double[] {eye + side * r * 0.08, y - r * 0.14 + open}));
        }
    }
}
