package td.balance;

import td.tower.TowerFactory.Type;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Stream;

/**
 * The general teams a boss of {@link BossArena} is measured against: each placed as a player places it, where its kinds
 * cover most lane and its purse split evenly between them, with no search for the boss it meets. The best of them sets a
 * boss's 100, so a boss with one hard counter is not levelled against that counter.
 */
final class GeneralPanel {

    /** The named strategies, by name, and one of every judged tower. A team's first member gets the best cell. */
    private static final List<Team> TEAMS = Stream.concat(
            StrategyTeams.all().stream().sorted(Comparator.comparing(StrategyTeams.Strategy::name))
                    .map(strategy -> new Team(strategy.name(), strategy.members())),
            Stream.of(new Team("six", Arrays.stream(Type.values()).filter(type -> TowerSheet.isRival(type.name())).toList())))
            .toList();

    private GeneralPanel() {
    }

    private record Team(String name, List<Type> members) {
    }

    /** A team of the panel as placed on one arena. */
    record Placed(String team, BossDefence defence) {
    }

    /** A placed team and its limit; none if it loses even to the weakest boss a script may send. */
    record Best(String team, BossDefence defence, OptionalInt limit) {
    }

    /** Every team of the panel, placed on {@code arena}, in a fixed order. */
    static List<Placed> placed(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts) {
        DefenceSearch placer = new DefenceSearch(arena, EnumSet.allOf(Type.class), loadouts);
        return TEAMS.stream().map(team -> new Placed(team.name(), placer.placed(team.members()))).toList();
    }

    /** The team with the highest limit on {@code arena}; of two as high, the first. */
    static Best best(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts) {
        return best(arena, placed(arena, loadouts));
    }

    /** The one of {@code placed} with the highest limit on {@code arena}; of two as high, the first. */
    static Best best(BossArena arena, List<Placed> placed) {
        return placed.stream()
                .map(team -> new Best(team.team(), team.defence(), arena.limit(team.defence())))
                .max(Comparator.comparingInt(one -> one.limit().orElse(0))).orElseThrow();
    }
}
