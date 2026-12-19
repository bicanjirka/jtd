package td;

import td.cell.CellGrid;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory.Type;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Towers of few types on every buildable cell, or on as many as the purse buys when each copy costs more than the last:
 * far more of one kind of visual than any game holds, to learn what it costs in a crowd.
 *
 * @param types what stands on the cells, in turn
 * @param whole the types that buy every node they are offered
 * @param nodes what each buys of its tree before that, with the nodes on the way to each
 */
record CrowdedTowers(List<Type> types, Set<Type> whole, Set<String> nodes) implements HarnessBoard {

    CrowdedTowers {
        types = List.copyOf(types);
        whole = Set.copyOf(whole);
        nodes = Set.copyOf(nodes);
    }

    /** The towers that leave ground zones, with the upgrades that make the most of them. */
    static CrowdedTowers zones() {
        return new CrowdedTowers(List.of(Type.MORTAR), Set.of(),
                Set.of("mortar.barrage", "mortar.napalm", "mortar.flare"));
    }

    /** Beacons with every node among the towers they light. */
    static CrowdedTowers beacons() {
        return new CrowdedTowers(List.of(Type.BEACON, Type.SNIPER, Type.BURST, Type.MORTAR), Set.of(Type.BEACON),
                Set.of());
    }

    /** Hexers casting Doom and Backlash, two at a cast and jumping on as their carriers die, among towers that burn and shoot. */
    static CrowdedTowers hexes() {
        return new CrowdedTowers(List.of(Type.BURST, Type.SCORCHER, Type.BURST, Type.SNIPER, Type.BURST, Type.MORTAR),
                Set.of(), Set.of("burst.hex_of_doom", "burst.hex_of_backlash", "burst.twin_hex", "burst.contagion"));
    }

    /** Barrages of shells, Heavies drawn often, and Heavies fused into Nukes. */
    static CrowdedTowers nukes() {
        return new CrowdedTowers(List.of(Type.MORTAR), Set.of(),
                Set.of("mortar.barrage", "mortar.big_bore", "mortar.heavy_rack", "mortar.fusion"));
    }

    /** One type alone, every one with every node. */
    static CrowdedTowers only(String name) {
        Type type = Arrays.stream(Type.values()).filter(one -> one.name().equalsIgnoreCase(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No tower type " + name + "; one of "
                        + Arrays.toString(Type.values())));
        return new CrowdedTowers(List.of(type), Set.of(type), Set.of());
    }

    CrowdedTowers withPicks(Set<String> picks) {
        Set<String> both = new HashSet<>(this.nodes);
        both.addAll(picks);
        return new CrowdedTowers(this.types, this.whole, both);
    }

    @Override
    public void build(GameEngine engine) {
        this.place(engine);
        engine.getTowers().forEach(this::upgrade);
        // The first is the one the run inspects: its whole tree gives its panel the most to show.
        buyOffered(engine.getTowers().getFirst());
        HarnessBoard.requireBought(this.nodes, engine.getTowers());
    }

    private void place(GameEngine engine) {
        CellGrid grid = engine.cells();
        int placed = 0;
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (!grid.at(x, y).buildable()) {
                    continue;
                }
                Type next = this.types.get(placed % this.types.size());
                if (engine.getGameWorld().towers().priceOf(next) > engine.getGameWorld().economy().getCredits()) {
                    return;
                }
                HarnessBoard.place(engine, next, new Point(x, y));
                placed++;
            }
        }
    }

    private void upgrade(Tower tower) {
        HarnessBoard.buyNamed(tower, this.nodes);
        if (this.whole.contains(tower.getType())) {
            buyOffered(tower);
        }
    }

    private static void buyOffered(Tower tower) {
        boolean bought = true;
        while (bought) {
            bought = tower.offeredUpgrades().stream().findFirst().filter(tower::buyUpgrade).isPresent();
        }
    }
}
