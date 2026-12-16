package td;

import td.cell.CellGrid;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.tower.upgrade.UpgradeNode;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The towers that fill the harness's board: one of each, or a set that stresses one kind of visual.
 *
 * @param types what stands on the buildable cells, in turn
 * @param whole the highest tier each type buys every node it is offered of; a type left out buys none this way
 * @param nodes what the others buy of their trees, with the nodes on the way to each
 */
record HarnessTowers(List<Type> types, Map<Type, Integer> whole, Set<String> nodes) {

    private static final int EVERY_TIER = Integer.MAX_VALUE;

    static HarnessTowers everyType() {
        return new HarnessTowers(List.of(Type.values()), Map.of(), Set.of());
    }

    /** One of every type, each with every node up to {@code tier}. */
    static HarnessTowers everyTypeTo(int tier) {
        return new HarnessTowers(List.of(Type.values()),
                Arrays.stream(Type.values()).collect(Collectors.toMap(Function.identity(), _ -> tier)), Set.of());
    }

    /** The towers that leave ground zones, with the upgrades that make the most of them. */
    static HarnessTowers zones() {
        return new HarnessTowers(List.of(Type.MORTAR), Map.of(),
                Set.of("mortar.barrage", "mortar.napalm", "mortar.flare"));
    }

    /** Beacons with every node among the towers they light. */
    static HarnessTowers beacons() {
        return new HarnessTowers(List.of(Type.BEACON, Type.SNIPER, Type.BURST, Type.MORTAR), Map.of(Type.BEACON, EVERY_TIER),
                Set.of());
    }

    /** Hexers casting Doom and Backlash, two at a cast and jumping on as their carriers die, among towers that burn and shoot. */
    static HarnessTowers hexes() {
        return new HarnessTowers(List.of(Type.BURST, Type.SCORCHER, Type.BURST, Type.SNIPER, Type.BURST, Type.MORTAR),
                Map.of(), Set.of("burst.hex_of_doom", "burst.hex_of_backlash", "burst.twin_hex", "burst.contagion"));
    }

    /** Barrages of shells, Heavies drawn often, and Heavies fused into Nukes. */
    static HarnessTowers nukes() {
        return new HarnessTowers(List.of(Type.MORTAR), Map.of(),
                Set.of("mortar.barrage", "mortar.big_bore", "mortar.heavy_rack", "mortar.fusion"));
    }

    /** One type alone, every one with every node. */
    static HarnessTowers only(String name) {
        Type type = Arrays.stream(Type.values()).filter(one -> one.name().equalsIgnoreCase(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No tower type " + name + "; one of "
                        + Arrays.toString(Type.values())));
        return new HarnessTowers(List.of(type), Map.of(type, EVERY_TIER), Set.of());
    }

    /** Puts a tower on every buildable cell and buys its nodes, the first one's whole tree. */
    void fill(GameEngine engine) {
        this.place(engine);
        List<Tower> towers = engine.getTowers();
        towers.forEach(this::upgrade);
        buyOffered(towers.getFirst(), EVERY_TIER);
        Set<String> missing = new TreeSet<>(this.nodes);
        towers.forEach(tower -> missing.removeIf(tower.upgrades()::owns));
        if (!missing.isEmpty()) {
            throw new IllegalStateException("No tower on the board could buy " + missing + ": has a node been renamed?");
        }
    }

    private void place(GameEngine engine) {
        CellGrid grid = engine.cells();
        int scale = engine.getGameWorld().getBoard().scale();
        int placed = 0;
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (!grid.at(x, y).buildable()) {
                    continue;
                }
                engine.startPlacing(this.types.get(placed % this.types.size()), 0f);
                engine.mouseClicked(x * scale + scale / 2, y * scale + scale / 2);
                if (grid.at(x, y).hasTower()) {
                    placed++;
                }
            }
        }
    }

    private void upgrade(Tower tower) {
        if (this.whole.containsKey(tower.getType())) {
            buyOffered(tower, this.whole.get(tower.getType()));
            return;
        }
        for (UpgradeNode node : tower.upgradeTree().nodes()) {
            if (this.nodes.contains(node.id())) {
                tower.upgradeTree().pathTo(node).forEach(tower::buyUpgrade);
            }
        }
    }

    /** Buys whatever {@code tower} is offered up to {@code tier} until nothing more is. */
    private static void buyOffered(Tower tower, int tier) {
        boolean bought = true;
        while (bought) {
            bought = tower.offeredUpgrades().stream().filter(node -> node.tier() <= tier).findFirst()
                    .filter(tower::buyUpgrade).isPresent();
        }
    }
}
