package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.PlaceDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The hive awake: cells of its comb run full and dry, workers go from cell to cell, and the queen's amber breathes, more
 * with each of the last rounds. Across the forest only the wind goes over the empty village.
 */
final class BroodLife implements HiveLife {

    /** Over so many rounds up to the last one the queen breathes deeper each round, and faster in all of them but that one. */
    private static final int NEARING = 3;
    private static final Color AMBER = new Color(0xB87418);
    private static final Color AMBER_LIT = new Color(0xF0BC58);
    private static final Color WORKER = new Color(0x160A02);
    private static final Color WORKER_BACK = new Color(0x8F6424);
    private static final Color LEAF = new Color(0xA07C4C);
    private static final Color LEAF_DARK = new Color(0x6E5230);
    private static final Color WATER_LIT = new Color(0x2C4244);
    private static final int WORKERS = 9;
    /** How many of them, and of the cells that change, are at the queen's side of the comb, toward the forest. */
    private static final int NEAR = 4;
    /** In cells: how far from its middle a worker goes round in a cell that has no other beside it. */
    private static final double ROUND = 0.42;
    /** How many cells a worker goes through before it turns back, how fast it goes and how long it stays in one. */
    private static final int WAY = 5;
    private static final double PACE = 0.42;
    private static final double STAYS = 1.4;
    /** In cells: how far apart two cells of the comb are that a worker goes between, at the most. */
    private static final double NEXT = 2.2;
    private static final int LEAVES = 3;

    private final HiveMap map;
    /** The cells of the comb whose honey runs. */
    private final List<HiveComb.Hollow> hollows;
    /** Those of them that lie nearest the queen on her side toward the forest. */
    private final List<HiveComb.Hollow> near;
    private final List<List<Vec2>> ways = new ArrayList<>();
    private final KeptBees bees;
    /** How many of the last rounds have come. */
    private final int nearing;

    BroodLife(HiveMap map, List<HiveComb.Hollow> hollows) {
        this.map = map;
        List<HiveComb.Hollow> running = hollows.stream().filter(hollow -> hollow.honey().runs()).toList();
        this.near = nearest(map, running);
        this.hollows = running.stream().filter(hollow -> !this.near.contains(hollow)).toList();
        int left = map.stage().rounds() - map.stage().past();
        this.nearing = Math.max(0, NEARING + 1 - left);
        this.bees = left <= NEARING + 1 ? KeptBees.restless() : KeptBees.none();
        List<Vec2> cells = hollows.stream().map(HiveComb.Hollow::middle).filter(at -> at.x() > 0 && at.y() > 0 && at.y() < map.tall()).toList();
        List<Vec2> besideHer = nearest(map, hollows).stream().map(HiveComb.Hollow::middle).toList();
        List<Vec2> besides = cells.stream().filter(at -> !besideHer.contains(at)).toList();
        for (int i = 0; i < WORKERS && !besides.isEmpty(); i++) {
            Vec2 home = i < besideHer.size() ? besideHer.get(i) : besides.get((int) (Noise.of(i, 862) * besides.size()));
            this.ways.add(this.way(i, home, cells));
        }
    }

    /** The cells of {@code hollows} nearest the queen's on her side toward the forest, the nearest first. */
    private static List<HiveComb.Hollow> nearest(HiveMap map, List<HiveComb.Hollow> hollows) {
        List<Landmark> chambers = map.all(LandmarkKind.CHAMBER);
        if (chambers.isEmpty()) {
            return List.of();
        }
        Vec2 queen = HiveMap.middle(chambers.getFirst());
        return hollows.stream().filter(hollow -> hollow.middle().x() > queen.x() && hollow.middle().y() > 0 && hollow.middle().y() < map.tall())
                .sorted(Comparator.comparingDouble(hollow -> Math.hypot(hollow.middle().x() - queen.x(), hollow.middle().y() - queen.y())))
                .limit(NEAR).toList();
    }

    @Override
    public void paintGround(Graphics2D g, PlaceDraw place) {
        double seconds = place.seconds();
        for (int i = 0; i < this.hollows.size(); i++) {
            cell(g, this.hollows.get(i), HiveTimes.changed(i, seconds), place.life());
        }
        for (int i = 0; i < this.near.size(); i++) {
            cell(g, this.near.get(i), HiveTimes.changedInTurn(i, this.near.size(), seconds), place.life());
        }
        double breath = this.breath(seconds) * place.life();
        for (Landmark chamber : this.map.all(LandmarkKind.CHAMBER)) {
            Vec2 at = HiveMap.middle(chamber);
            Glows.paint(g, at.x(), at.y(), 2.1 + 0.45 * this.nearing, AMBER, breath * (0.2 + 0.065 * this.nearing));
        }
        for (int i = 0; i < this.ways.size(); i++) {
            worker(g, this.ways.get(i), i, seconds, place.life());
        }
        int stretch = HiveTimes.stretch(seconds);
        if (HiveTimes.isGust(stretch)) {
            this.gust(g, stretch, HiveTimes.since(seconds) / HiveTimes.GUST, place.loudness());
        }
    }

    @Override
    public void paintBehind(Graphics2D g, Landmark at, PlaceDraw place) {
        if (at.kind() == LandmarkKind.VILLAGE_HIVE) {
            this.bees.paintBehind(g, at, place.seconds(), place.life());
        }
    }

    @Override
    public void paintOn(Graphics2D g, Landmark at, PlaceDraw place) {
        if (at.kind() == LandmarkKind.VILLAGE_HIVE) {
            this.bees.paintBefore(g, at, place.seconds(), place.life());
        } else if (at.kind() == LandmarkKind.CHAMBER) {
            Vec2 foot = HiveMap.foot(at);
            Glows.paint(g, foot.x() - 0.1, foot.y() - 1.35, 0.8, AMBER_LIT, this.breath(place.seconds()) * place.life() * (0.12 + 0.08 * this.nearing));
        }
    }

    /** She breathes faster the nearer her round is, and never hastily. */
    private double breath(double seconds) {
        return HiveTimes.breath(seconds, 5.6 - 0.8 * Math.min(NEARING - 1, this.nearing));
    }

    /** {@code hollow} as far from what it was as {@code changed} says. */
    private static void cell(Graphics2D g, HiveComb.Hollow hollow, double changed, double life) {
        if (changed <= 0) {
            return;
        }
        double shown = life * Math.min(1, changed * 8);
        g.setColor(ColorAlpha.faded(hollow.honey().empty(), shown));
        g.fill(hollow.hole());
        g.setColor(ColorAlpha.faded(hollow.honey().full(), shown));
        g.fill(hollow.pool(hollow.honey().isFull() ? 1 - changed : changed));
    }

    /**
     * Where worker {@code i} goes from {@code home}: through {@code cells}, one beside the other and never over a road, or round
     * in its own where none is beside it. It comes back the same way.
     */
    private List<Vec2> way(int i, Vec2 home, List<Vec2> cells) {
        List<Vec2> way = new ArrayList<>();
        Vec2 at = home;
        way.add(at);
        for (int step = 1; step < WAY; step++) {
            Vec2 from = at;
            List<Vec2> next = cells.stream().filter(to -> !way.contains(to) && this.isNext(from, to)).toList();
            if (next.isEmpty()) {
                break;
            }
            at = next.get((int) (Noise.of(i * 7 + step, 863) * next.size()) % next.size());
            way.add(at);
        }
        boolean isAlone = way.size() == 1;
        for (int step = 0; isAlone && step < WAY; step++) {
            way.add(new Vec2(home.x() + ROUND * Math.cos(1.3 * step + i), home.y() + ROUND * Math.sin(1.3 * step + i)));
        }
        return List.copyOf(way);
    }

    private boolean isNext(Vec2 from, Vec2 to) {
        return Math.hypot(from.x() - to.x(), from.y() - to.y()) < NEXT && this.map.gap((from.x() + to.x()) / 2, (from.y() + to.y()) / 2) > 0.6;
    }

    /** Worker {@code i}, a speck with an amber tail: it crawls from cell to cell, stays in each a while and turns there to the next. */
    private static void worker(Graphics2D g, List<Vec2> way, int i, double seconds, double life) {
        double leg = NEXT / PACE + STAYS;
        double turn = seconds / leg + 8 * Noise.of(i, 861);
        int step = (int) Math.floor(turn);
        double at = (turn - step) * leg;
        double gone = Easing.inOut(at / (NEXT / PACE));
        Vec2 from = stop(way, step);
        Vec2 to = stop(way, step + 1);
        double angle = heading(from, to);
        double left = heading(to, stop(way, step + 2)) - angle;
        angle += (left - 2 * Math.PI * Math.rint(left / (2 * Math.PI))) * Easing.inOut((at - NEXT / PACE) / STAYS) + 0.18 * Math.sin(gone * 22);
        // Each keeps to a side of its own, so two that meet pass each other.
        double x = from.x() + (to.x() - from.x()) * gone + 0.2 * Math.cos(2.4 * i);
        double y = from.y() + (to.y() - from.y()) * gone + 0.2 * Math.sin(2.4 * i);
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        g.setColor(ColorAlpha.faded(WORKER, 0.9 * life));
        g.fill(FlatShapes.sliver(x - dx * 0.05, y - dy * 0.05, x + dx * 0.13, y + dy * 0.13, 0.08));
        g.setColor(ColorAlpha.faded(WORKER_BACK, life));
        g.fill(FlatShapes.sliver(x - dx * 0.14, y - dy * 0.14, x + dx * 0.03, y + dy * 0.03, 0.09));
    }

    /** The cell of {@code way} it is in after {@code steps}, there and back again. */
    private static Vec2 stop(List<Vec2> way, int steps) {
        int last = way.size() - 1;
        int at = Math.floorMod(steps, 2 * last);
        return way.get(at <= last ? at : 2 * last - at);
    }

    private static double heading(Vec2 from, Vec2 to) {
        return Math.atan2(to.y() - from.y(), to.x() - from.x());
    }

    /** Wind over the village: dry leaves turn over the ground, and the water wrinkles under it. */
    private void gust(Graphics2D g, int seed, double way, double life) {
        if (way <= 0 || way >= 1 || life <= 0) {
            return;
        }
        List<Landmark> ponds = this.map.all(LandmarkKind.POND);
        if (ponds.isEmpty()) {
            return;
        }
        Vec2 middle = HiveMap.middle(ponds.getFirst());
        double lane = (Noise.of(seed, 871) - 0.5) * 3.4;
        // The wind comes from anywhere, along the ground more than across it.
        double from = 2 * Math.PI * Noise.of(seed, 876);
        double east = Math.cos(from);
        double south = 0.8 * Math.sin(from);
        for (int i = 0; i < LEAVES; i++) {
            double at = Math.clamp(way * 1.3 - 0.3 * Noise.of(i + seed * 7, 872), 0, 1);
            double shown = Math.sin(Math.PI * at);
            double along = -3.6 + 7.2 * Easing.inOut(at) + 0.8 * (Noise.of(i + seed * 7, 873) - 0.5);
            double aside = lane + 1.5 * (Noise.of(i + seed * 7, 874) - 0.5) + 0.22 * Math.sin(at * 9 + 2 * i);
            leaf(g, middle.x() + along * east - aside * south, middle.y() + along * south + aside * east, at * 11 + i, 0.18 * shown * Math.min(1, life * 2));
        }
        g.setColor(ColorAlpha.faded(WATER_LIT, life * 0.8 * Math.sin(Math.PI * way)));
        for (int i = 0; i < 3; i++) {
            double x = middle.x() - 0.5 + 0.35 * i + 0.5 * east * (way - 0.5);
            double y = middle.y() - 0.35 + 0.3 * i;
            double half = 0.17 + 0.08 * Noise.of(i + seed, 875);
            g.fill(FlatShapes.sliver(x - half, y, x + half, y - 0.03, 0.05));
        }
    }

    private static void leaf(Graphics2D g, double x, double y, double turn, double size) {
        if (size < 0.01) {
            return;
        }
        double dx = Math.cos(turn) * size;
        double dy = Math.sin(turn) * size * 0.8;
        // It turns over as it goes, so it is now broad, now thin.
        double wide = size * (0.35 + 0.75 * Math.abs(Math.sin(turn * 0.8)));
        g.setColor(Math.sin(turn * 0.8) > 0 ? LEAF : LEAF_DARK);
        g.fill(FlatShapes.sliver(x - dx, y - dy, x + dx, y + dy, wide));
    }
}
