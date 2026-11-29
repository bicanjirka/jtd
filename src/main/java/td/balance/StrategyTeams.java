package td.balance;

import td.tower.TowerFactory;

import java.util.List;
import java.util.Set;

/**
 * The teams named as strategies: a few towers meant to work together and the nodes that make them that team. The bench
 * measures each beside the team of every tower, so the report can say whether one way of combining towers leads
 * everywhere or each leads somewhere.
 */
final class StrategyTeams {

    private static final List<Strategy> STRATEGIES = List.of(
            new Strategy("control", List.of(TowerFactory.Type.OBELISK, TowerFactory.Type.AERIE, TowerFactory.Type.MORTAR,
                    TowerFactory.Type.SNIPER), Set.of("mortar.cryo")),
            new Strategy("shred", List.of(TowerFactory.Type.SNIPER, TowerFactory.Type.MORTAR, TowerFactory.Type.SCORCHER,
                    TowerFactory.Type.BURST), Set.of("scorcher.meltdown", "burst.flint_stones")),
            new Strategy("burn", List.of(TowerFactory.Type.SCORCHER, TowerFactory.Type.MORTAR, TowerFactory.Type.AERIE),
                    Set.of("mortar.napalm", "scorcher.thermal_shock")),
            new Strategy("hex", List.of(TowerFactory.Type.BURST, TowerFactory.Type.SNIPER, TowerFactory.Type.OBELISK),
                    Set.of("burst.hexer")));

    private StrategyTeams() {
    }

    /**
     * One named team.
     *
     * @param members its towers, one of each
     * @param picks   the nodes that make it this team: each member is bought whole in a way that owns those of its
     *                own tree, and its other choices are searched
     */
    record Strategy(String name, List<TowerFactory.Type> members, Set<String> picks) {

        Strategy {
            members = List.copyOf(members);
            picks = Set.copyOf(picks);
        }
    }

    static List<Strategy> all() {
        return STRATEGIES;
    }
}
