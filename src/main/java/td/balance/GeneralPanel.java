package td.balance;

import td.tower.TowerFactory.Type;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The general teams a boss of {@link BossArena} is measured against: each placed as a player places it, where its kinds
 * cover most lane and its purse split evenly between them, with no search for the boss it meets. The best of them sets a
 * boss's 100, so a boss with one hard counter is not levelled against that counter.
 */
final class GeneralPanel {

    private static final Map<String, List<Type>> TEAMS = teams();

    private GeneralPanel() {
    }

    private static Map<String, List<Type>> teams() {
        Map<String, List<Type>> teams = new LinkedHashMap<>();
        teams.put("burn", List.of(Type.SCORCHER, Type.MORTAR, Type.AERIE));
        teams.put("control", List.of(Type.OBELISK, Type.AERIE, Type.MORTAR, Type.SNIPER));
        teams.put("hex", List.of(Type.BURST, Type.SNIPER, Type.OBELISK));
        teams.put("shred", List.of(Type.SNIPER, Type.MORTAR, Type.SCORCHER, Type.BURST));
        teams.put("six", List.of(Type.SNIPER, Type.BURST, Type.MORTAR, Type.SCORCHER, Type.AERIE, Type.OBELISK));
        return teams;
    }

    /** A team of the panel as placed on one arena. */
    record Placed(String team, BossDefence defence) {
    }

    /** A placed team and its limit. */
    record Best(String team, BossDefence defence, int limit) {
    }

    /** Every team of the panel, placed on {@code arena}, in a fixed order. */
    static List<Placed> placed(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts) {
        DefenceSearch placer = new DefenceSearch(arena, EnumSet.allOf(Type.class), loadouts);
        return TEAMS.entrySet().stream().map(team -> new Placed(team.getKey(), placer.placed(team.getValue()))).toList();
    }

    /** The team with the highest limit on {@code arena}; of two as high, the first. */
    static Best best(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts) {
        return placed(arena, loadouts).stream()
                .map(team -> new Best(team.team(), team.defence(), BossBench.limit(arena, team.defence())))
                .max(Comparator.comparingInt(Best::limit)).orElseThrow();
    }
}
