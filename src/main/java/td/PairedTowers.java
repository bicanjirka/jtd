package td;

import td.cell.CellGrid;
import td.path.PathSamples;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.tower.upgrade.UpgradeNode;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The board a strong player ends a level with: two towers of every type, each on the free cell with the most path in its
 * reach, or on a board with fewer free cells one of every type and the others while cells are left. Where a tree makes
 * them choose, the first takes the side offered first and the second the one offered last, so between them they show
 * both.
 *
 * @param spots where they stand: one of every type, then the other of each
 * @param tier  the highest whose nodes they buy
 * @param picks nodes the first of their type takes before any other
 */
record PairedTowers(List<Spot> spots, int tier, Set<String> picks) implements HarnessBoard {

    private static final int COPIES = 2;

    /** A cell and the type of tower on it. */
    record Spot(Type type, Point cell) {
    }

    PairedTowers {
        spots = List.copyOf(spots);
        picks = Set.copyOf(picks);
    }

    /** For the level loaded on {@code trial}, a funded engine whose board is empty and is not played on afterwards. */
    static PairedTowers of(GameEngine trial, int tier, Set<String> picks) {
        int scale = trial.getGameWorld().getBoard().scale();
        PathSamples paths = PathSamples.of(trial.getGameWorld().level().paths().stream().map(PathRuntime::path).toList(),
                trial.getGameWorld().getBoard().pixelWidth(), trial.getGameWorld().getBoard().pixelHeight());
        List<Point> free = freeCells(trial);
        Map<Type, Double> reach = new EnumMap<>(Type.class);
        for (Type type : Type.values()) {
            reach.put(type, (double) HarnessBoard.place(trial, type, free.get(type.ordinal())).getRangeReal());
        }
        List<Spot> spots = new ArrayList<>();
        for (int copy = 0; copy < COPIES; copy++) {
            for (Type type : Type.values()) {
                if (free.isEmpty()) {
                    return new PairedTowers(spots, tier, picks);
                }
                Point best = free.stream()
                        .max(Comparator.comparingDouble(cell -> paths.within(cell.centre(scale), reach.get(type)))).orElseThrow();
                free.remove(best);
                spots.add(new Spot(type, best));
            }
        }
        return new PairedTowers(spots, tier, picks);
    }

    /** What stands, for the report: whether every type has its pair. */
    String named() {
        return this.spots.size() == COPIES * Type.values().length ? "two of every tower"
                : this.spots.size() + " towers, one of every type first";
    }

    PairedTowers to(int highest) {
        return new PairedTowers(this.spots, highest, this.picks);
    }

    @Override
    public void build(GameEngine engine) {
        for (int i = 0; i < this.spots.size(); i++) {
            Tower tower = HarnessBoard.place(engine, this.spots.get(i).type(), this.spots.get(i).cell());
            boolean first = i < Type.values().length;
            if (first) {
                HarnessBoard.buyNamed(tower, this.picks);
            }
            this.buyOffered(tower, first);
        }
        HarnessBoard.requireBought(this.picks, engine.getTowers());
    }

    private static List<Point> freeCells(GameEngine engine) {
        CellGrid grid = engine.cells();
        List<Point> free = new ArrayList<>();
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (grid.at(x, y).buildable()) {
                    free.add(new Point(x, y));
                }
            }
        }
        return free;
    }

    private void buyOffered(Tower tower, boolean first) {
        boolean bought = true;
        while (bought) {
            List<UpgradeNode> offered = tower.offeredUpgrades().stream().filter(node -> node.tier() <= this.tier).toList();
            bought = (first ? offered : offered.reversed()).stream().anyMatch(tower::buyUpgrade);
        }
    }
}
