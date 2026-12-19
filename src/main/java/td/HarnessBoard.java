package td;

import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.tower.upgrade.UpgradeNode;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** The towers a run of the harness plays with: which stand where, and what each has bought. */
interface HarnessBoard {

    /** Builds them on {@code engine}'s empty board, whose purse holds whatever they cost. */
    void build(GameEngine engine);

    /** What no tower of {@code engine}'s board has of the trees of the kinds that stand there, so no frame shows it. */
    static List<String> nodesLacking(GameEngine engine) {
        Set<String> lacking = new LinkedHashSet<>();
        for (Tower tower : engine.getTowers()) {
            tower.upgradeTree().nodes().stream().filter(node -> !tower.upgradeTree().isGranted(node)).map(UpgradeNode::id)
                    .forEach(lacking::add);
        }
        engine.getTowers().forEach(tower -> lacking.removeIf(tower.upgrades()::owns));
        return List.copyOf(lacking);
    }

    /** Builds a tower of {@code type} on {@code cell}, which must be free. */
    static Tower place(GameEngine engine, Type type, Point cell) {
        int scale = engine.getGameWorld().getBoard().scale();
        int before = engine.getTowers().size();
        engine.startPlacing(type, 0f);
        engine.mouseClicked(cell.x() * scale + scale / 2, cell.y() * scale + scale / 2);
        if (engine.getTowers().size() == before) {
            throw new IllegalStateException("No " + type + " could be built at " + cell);
        }
        return engine.getTowers().getLast();
    }

    /** Refuses a board none of whose {@code towers} has one of the nodes asked for. */
    static void requireBought(Collection<String> asked, List<Tower> towers) {
        Set<String> missing = new TreeSet<>(asked);
        towers.forEach(tower -> missing.removeIf(tower.upgrades()::owns));
        if (!missing.isEmpty()) {
            throw new IllegalStateException("No tower on the board could buy " + missing
                    + ": is it a node's id, and can it stand beside the others asked for?");
        }
    }

    /** Buys {@code tower} those of {@code nodes} that are in its tree, with the nodes on the way to each. */
    static void buyNamed(Tower tower, Collection<String> nodes) {
        tower.upgradeTree().nodes().stream().filter(node -> nodes.contains(node.id()))
                .forEach(node -> tower.upgradeTree().pathTo(node).forEach(tower::buyUpgrade));
    }
}
