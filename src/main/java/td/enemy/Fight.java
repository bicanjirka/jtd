package td.enemy;

import java.util.List;
import java.util.Optional;

/**
 * What makes a fight of an enemy, if it is a boss.
 *
 * @param score     what killing it scores in place of its bounty weighed by rank
 * @param phases    the phases it fights through
 * @param way       the course it walks from its lane to its exit
 * @param mechanics the rules of its fight that remember, in the order they follow it each tick, no two of a kind
 */
public record Fight(Optional<BossScore> score, Phases phases, Way way, List<EnemyMechanic> mechanics) {

    private static final Fight NONE = new Fight(Optional.empty(), Phases.none(), Way.lane(), List.of());

    public Fight {
        mechanics = List.copyOf(mechanics);
        if (mechanics.stream().map(Object::getClass).distinct().count() < mechanics.size()) {
            throw new IllegalArgumentException("Two mechanics of a kind: " + mechanics);
        }
    }

    /** Its mechanic of {@code type}, if it has one: no two are of a kind. Read with no lambda, for the frame build. */
    public <T extends EnemyMechanic> Optional<T> mechanic(Class<T> type) {
        for (EnemyMechanic mechanic : this.mechanics) {
            if (type.isInstance(mechanic)) {
                return Optional.of(type.cast(mechanic));
            }
        }
        return Optional.empty();
    }

    /** That of an enemy that is no boss. */
    public static Fight none() {
        return NONE;
    }

    Fight withScore(BossScore score) {
        return new Fight(Optional.of(score), this.phases, this.way, this.mechanics);
    }

    Fight withPhases(Phases phases) {
        return new Fight(this.score, phases, this.way, this.mechanics);
    }

    Fight withWay(Way way) {
        return new Fight(this.score, this.phases, way, this.mechanics);
    }

    Fight withMechanics(List<EnemyMechanic> mechanics) {
        return new Fight(this.score, this.phases, this.way, mechanics);
    }
}
