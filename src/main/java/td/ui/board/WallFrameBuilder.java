package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobWallBreak;
import td.enemy.MobWallCharge;
import td.enemy.NearestWallBreakRule;
import td.enemy.PhaseTurn;
import td.path.ArcLengthPath;
import td.path.Breach;
import td.path.Lane;
import td.path.Point;
import td.path.Shortcut;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.CrackDraw;
import td.ui.render.WallPlan;
import td.util.TickRate;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Describes the walls of a level whose lanes have walls that may come down: they stand wherever two cells of its lanes
 * lie side by side and no lane goes from one to the other.
 */
final class WallFrameBuilder {

    /** One of the standing walls is struck from behind once in each such stretch of ticks. */
    private static final int BLOW_EVERY = Math.round(24 * TickRate.TICKS_PER_SECOND);
    private static final int BLOW_TICKS = MomentLength.LINGER.ticks();
    /** A crack's light breathes: its low point, its pace in radians a second, and how far apart two cracks' are. */
    private static final float LIGHT_LOW = 0.8f;
    private static final double LIGHT_PACE = 0.8;
    private static final double LIGHT_APART = 2.1;
    /** How red the wall nearest one whose fall brings it down glows. */
    private static final float NEAREST_CHARGED = 0.35f;

    private final LoadedLevel level;
    private final List<List<Point>> corridors = new ArrayList<>();
    private final Set<Point> corridor = new HashSet<>();
    private final Set<Point> walked = new HashSet<>();
    /** The edges with no wall on them: a lane goes through, or the wall there is down. */
    private final Set<Edge> open = new HashSet<>();

    private WallFrameBuilder(LoadedLevel level) {
        this.level = level;
    }

    /** The edge of the cell at ({@code x}, {@code y}) on its right side, or else on its lower one. */
    private record Edge(int x, int y, boolean right) {

        static Edge between(Point a, Point b) {
            return new Edge(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), a.x() != b.x());
        }

        Point near() {
            return new Point(this.x, this.y);
        }

        Point far() {
            return this.right ? new Point(this.x + 1, this.y) : new Point(this.x, this.y + 1);
        }
    }

    private enum Kind {
        NONE,
        WALL,
        KERB
    }

    /** The cracks in the walls of the level {@code lanes} were sketched of, as they stand at {@code gameTime} with {@code enemies} on it. */
    static List<CrackDraw> build(LaneSketch lanes, EnemyMob[] enemies, int gameTime, double interpolationAlpha, double animationSeconds) {
        if (lanes.standing().isEmpty() || sunk(enemies)) {
            return List.of();
        }
        return cracks(lanes.standing(), charges(lanes.level(), enemies), gameTime + interpolationAlpha, animationSeconds);
    }

    /** Whether one that charged the walls has fallen, and its fall has sunk them: they lie in the ground's picture no more. */
    private static boolean sunk(EnemyMob[] enemies) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.isDead() && mob.appearance().phase().turnShare() >= PhaseTurn.BREAK_SHARE
                    && mob.appearance().mechanic(MobWallCharge.class).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** How near to falling each wall some enemy now threatens is, 0 to 1: the wall nearest one whose fall brings one down, by a share of its own, and all the way once it is thrown at; a charge glows in its charger's own light. */
    private static Map<Shortcut, Float> charges(LoadedLevel level, EnemyMob[] enemies) {
        Map<Shortcut, Float> charged = Map.of();
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            Optional<MobWallBreak> breaks = mob.appearance().mechanic(MobWallBreak.class);
            if (breaks.isPresent() && breaks.get().broke().isEmpty() && breaks.get().aimed().isPresent()) {
                charged = charge(charged, breaks.get().aimed().get(), 1f);
            }
            if (mob.isDead()) {
                continue;
            }
            if (breaks.isPresent()) {
                Optional<Shortcut> nearest = NearestWallBreakRule.wallOf(mob, level);
                if (nearest.isPresent()) {
                    charged = charge(charged, nearest.get(), NEAREST_CHARGED);
                }
            }
        }
        return charged;
    }

    /** {@code charged} with {@code wall} as near to falling as {@code share} at the least; a map is made for the first one only. */
    private static Map<Shortcut, Float> charge(Map<Shortcut, Float> charged, Shortcut wall, float share) {
        Map<Shortcut, Float> into = charged.isEmpty() ? new HashMap<>() : charged;
        Float before = into.get(wall);
        into.put(wall, before == null ? share : Math.max(before, share));
        return into;
    }

    /** What of {@code level}'s walls lies in the ground's kept picture; none where its lanes have no walls. */
    static WallPlan plan(LoadedLevel level) {
        for (PathRuntime path : level.paths()) {
            if (!path.lane().shortcuts().isEmpty()) {
                return new WallFrameBuilder(level).plan();
            }
        }
        return WallPlan.none();
    }

    private WallPlan plan() {
        List<WallPlan.Gap> gaps = new ArrayList<>();
        for (PathRuntime path : this.level.paths()) {
            Lane lane = path.lane();
            Optional<ArcLengthPath> authored = ArcLengthPath.of(lane.authored());
            if (authored.isPresent()) {
                this.walk(authored.get());
            }
            Optional<ArcLengthPath> course = lane.course();
            if (course.isPresent()) {
                this.walked.addAll(this.cellsAlong(course.get()));
            }
            for (Breach breach : lane.breaches()) {
                Shortcut shortcut = lane.shortcuts().get(breach.wall());
                this.open.add(Edge.between(this.cellAt(shortcut.near()), this.cellAt(shortcut.far())));
                gaps.add(this.gap(shortcut, breach));
            }
        }
        return new WallPlan(this.runs(Kind.WALL), this.runs(Kind.KERB), gaps, this.dead(), this.free());
    }

    private void walk(ArcLengthPath course) {
        List<Point> cells = this.cellsAlong(course);
        this.corridors.add(cells);
        this.corridor.addAll(cells);
        for (int i = 1; i < cells.size(); i++) {
            this.open.add(Edge.between(cells.get(i - 1), cells.get(i)));
        }
    }

    /** The board's cells {@code course} goes through, in its order. */
    private List<Point> cellsAlong(ArcLengthPath course) {
        List<Point> cells = new ArrayList<>();
        double step = this.level.board().scale() / 4.0;
        for (double along = 0; along <= course.totalLength(); along += step) {
            Point cell = this.cellAt(course.poseAt(along).position());
            if (this.isOnBoard(cell) && (cells.isEmpty() || !cells.getLast().equals(cell))) {
                cells.add(cell);
            }
        }
        return cells;
    }

    private Point cellAt(Vec2 place) {
        int scale = this.level.board().scale();
        return new Point((int) Math.floor(place.x() / scale), (int) Math.floor(place.y() / scale));
    }

    private boolean isOnBoard(Point cell) {
        return this.level.cells().contains(cell.x(), cell.y());
    }

    private Kind kindOf(Edge edge) {
        if (!this.isOnBoard(edge.near()) || !this.isOnBoard(edge.far()) || this.open.contains(edge)) {
            return Kind.NONE;
        }
        boolean here = this.corridor.contains(edge.near());
        if (here != this.corridor.contains(edge.far())) {
            return Kind.KERB;
        }
        return here ? Kind.WALL : Kind.NONE;
    }

    /** The edges of {@code kind}, each joined to the next along its line. */
    private List<WallPlan.Run> runs(Kind kind) {
        List<WallPlan.Run> runs = new ArrayList<>();
        int width = this.level.cells().width();
        int height = this.level.cells().height();
        for (int x = 0; x < width; x++) {
            int from = 0;
            for (int y = 0; y <= height; y++) {
                if (this.kindOf(new Edge(x, y, true)) != kind) {
                    if (y > from) {
                        runs.add(new WallPlan.Run(x + 1, from, x + 1, y));
                    }
                    from = y + 1;
                }
            }
        }
        for (int y = 0; y < height; y++) {
            int from = 0;
            for (int x = 0; x <= width; x++) {
                if (this.kindOf(new Edge(x, y, false)) != kind) {
                    if (x > from) {
                        runs.add(new WallPlan.Run(from, y + 1, x, y + 1));
                    }
                    from = x + 1;
                }
            }
        }
        return runs;
    }

    /** Thrown straight through, from whichever side it was brought down from. */
    private WallPlan.Gap gap(Shortcut shortcut, Breach breach) {
        double scale = this.level.board().scale();
        Vec2 middle = shortcut.middle();
        double x = middle.x() / scale;
        double y = middle.y() / scale;
        double throughX = Math.signum(shortcut.far().x() - shortcut.near().x());
        double throughY = Math.signum(shortcut.far().y() - shortcut.near().y());
        boolean fromBeyond = (breach.at().x() - x) * throughX + (breach.at().y() - y) * throughY > 0;
        int thrown = fromBeyond ? -1 : 1;
        return new WallPlan.Gap((float) x, (float) y, thrown * (int) throughX, thrown * (int) throughY);
    }

    private List<WallPlan.Dead> dead() {
        List<WallPlan.Dead> dead = new ArrayList<>();
        for (List<Point> cells : this.corridors) {
            for (int i = 0; i < cells.size(); i++) {
                if (!this.walked.contains(cells.get(i))) {
                    Point before = cells.get(Math.max(0, i - 1));
                    Point after = cells.get(Math.min(cells.size() - 1, i + 1));
                    boolean fromBefore = this.walked.contains(before);
                    Optional<Point> walked = fromBefore ? Optional.of(before)
                            : this.walked.contains(after) ? Optional.of(after) : Optional.empty();
                    dead.add(new WallPlan.Dead(cells.get(i), walked, fromBefore ? after : before));
                }
            }
        }
        return dead;
    }

    private List<Point> free() {
        List<Point> free = new ArrayList<>();
        for (int y = 0; y < this.level.cells().height(); y++) {
            for (int x = 0; x < this.level.cells().width(); x++) {
                Point cell = new Point(x, y);
                if (!this.corridor.contains(cell)) {
                    free.add(cell);
                }
            }
        }
        return free;
    }

    private static List<CrackDraw> cracks(List<Shortcut> standing, Map<Shortcut, Float> charges, double tick, double seconds) {
        List<CrackDraw> cracks = new ArrayList<>();
        for (int i = 0; i < standing.size(); i++) {
            Shortcut shortcut = standing.get(i);
            Vec2 middle = shortcut.middle();
            double breath = 0.5 + 0.5 * Math.sin(seconds * LIGHT_PACE + shortcut.wall() * LIGHT_APART);
            cracks.add(new CrackDraw((float) middle.x(), (float) middle.y(),
                    (int) Math.signum(shortcut.near().x() - shortcut.far().x()),
                    (int) Math.signum(shortcut.near().y() - shortcut.far().y()),
                    (float) (LIGHT_LOW + (1 - LIGHT_LOW) * breath), blow(tick, i, standing.size()), charges.getOrDefault(shortcut, 0f)));
        }
        return cracks;
    }

    /** How far through a blow the {@code wall}th of {@code walls} standing is: each stretch of ticks picks its wall and its moment. */
    private static float blow(double tick, int wall, int walls) {
        int turn = (int) (tick / BLOW_EVERY);
        int hash = (turn + 1) * 0x9E3779B1;
        hash ^= hash >>> 15;
        double begins = turn * BLOW_EVERY + BLOW_EVERY / 4.0 + Math.floorMod(hash, BLOW_EVERY / 2);
        double share = (tick - begins) / BLOW_TICKS;
        return Math.floorMod(hash >>> 8, walls) == wall && share >= 0 && share < 1 ? (float) share : 1f;
    }
}
