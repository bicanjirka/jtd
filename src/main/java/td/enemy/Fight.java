package td.enemy;

import td.board.BoardMood;

import java.util.List;
import java.util.Optional;

/**
 * What makes a fight of an enemy, if it is a boss.
 *
 * @param score     what killing it scores in place of its bounty weighed by rank
 * @param phases    the phases it fights through
 * @param way       the course it walks from its lane to its exit
 * @param mechanics the rules of its fight that remember, in the order they follow it each tick, no two of a kind
 * @param left      the mood it leaves the board in once it has fallen, for as long as it lies there
 * @param moodHeld  for how many ticks after its fall the mood it fell in holds, before the one it leaves
 */
public record Fight(Optional<BossScore> score, Phases phases, Way way, List<EnemyMechanic> mechanics, BoardMood left, int moodHeld) {

    private static final Fight NONE = new Fight(Optional.empty(), Phases.none(), Way.lane(), List.of(), BoardMood.calm(), 0);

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
        return new Fight(Optional.of(score), this.phases, this.way, this.mechanics, this.left, this.moodHeld);
    }

    Fight withPhases(Phases phases) {
        return new Fight(this.score, phases, this.way, this.mechanics, this.left, this.moodHeld);
    }

    Fight withWay(Way way) {
        return new Fight(this.score, this.phases, way, this.mechanics, this.left, this.moodHeld);
    }

    Fight withMechanics(List<EnemyMechanic> mechanics) {
        return new Fight(this.score, this.phases, this.way, mechanics, this.left, this.moodHeld);
    }

    Fight withMoodLeft(BoardMood left) {
        return new Fight(this.score, this.phases, this.way, this.mechanics, left, this.moodHeld);
    }

    Fight withMoodHeld(int ticks) {
        return new Fight(this.score, this.phases, this.way, this.mechanics, this.left, ticks);
    }
}
