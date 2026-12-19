package td.balance;

import td.balance.BenchBuilds.Build;
import td.balance.BenchLane.Stand;
import td.path.Point;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Which tower of a team stands on which cell of the bench's lane: the same in every team, a support in the middle. */
final class BenchTeam {

    /** Every tower, the supports first. */
    static final List<TowerFactory.Type> EVERYONE = Arrays.stream(TowerFactory.Type.values())
            .sorted(Comparator.comparing(type -> TowerSheet.isRival(type.name()))).toList();
    /** Every tower that is judged. */
    static final List<TowerFactory.Type> JUDGED = EVERYONE.stream().filter(type -> TowerSheet.isRival(type.name())).toList();

    private BenchTeam() {
    }

    /** One tower of a team, as it was bought. */
    record Member(TowerFactory.Type type, Build build) {
    }

    /** {@code members} on their cells, a second tower of a kind on the cell of its own. */
    static List<Stand> standing(List<Member> members) {
        List<Stand> stands = new ArrayList<>();
        for (Member member : members) {
            int kind = EVERYONE.indexOf(member.type());
            Point cell = Stream.of(BenchLane.TEAM.get(kind), BenchLane.TWINS.get(kind))
                    .filter(free -> stands.stream().noneMatch(stand -> stand.cell().equals(free))).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("A team has two " + member.type() + " at most"));
            stands.add(member.build().on(member.type(), cell));
        }
        return stands;
    }
}
