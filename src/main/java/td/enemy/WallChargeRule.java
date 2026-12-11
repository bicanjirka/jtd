package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/**
 * Charges each wall of its lane that it comes to the straight before, while that still stands and its fall would
 * shorten the lane: it runs, and reaching the wall brings it down. Dazed on the way, or hurt by as much as the run is
 * worth, it is staggered: the wall stands, and it charges that one no more.
 *
 * @param worthByPhase what a run is worth for each cell of it, a share of its full health, the first phase's first;
 *                     the last holds for every phase after
 * @param dazeTicks    how long hurting it by its run's worth Dazes it, before its tenacity
 */
public record WallChargeRule(List<Float> worthByPhase, int dazeTicks) implements EnemyMechanic {

    public WallChargeRule {
        worthByPhase = List.copyOf(worthByPhase);
        if (worthByPhase.isEmpty() || worthByPhase.stream().anyMatch(worth -> worth <= 0f) || dazeTicks < 1) {
            throw new IllegalArgumentException("A charge is stopped by something in every phase: " + worthByPhase);
        }
    }

    /** What a run is worth for each cell of it in {@code phase}, the first being 0, as a share of full health. */
    public float worthIn(int phase) {
        return this.worthByPhase.get(Math.min(phase, this.worthByPhase.size() - 1));
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobWallCharge(this);
    }

    @Override
    public Optional<AbilityEntry> entry() {
        StringBuilder later = new StringBuilder();
        for (int phase = 1; phase < this.worthByPhase.size(); phase++) {
            later.append(", ").append(TermNumbers.percent(this.worthByPhase.get(phase))).append(' ')
                    .append(PhaseSpan.from(phase).told());
        }
        return Optional.of(new AbilityEntry(AbilityTerm.CHARGE, TermText.of("runs at each wall it can bring down as it comes to it, and"
                + " brings it down, unless it is Dazed on the way or loses " + TermNumbers.percent(this.worthIn(0))
                + later + " of its full health for each cell of the run: then it stumbles, Dazed, and the wall stands")));
    }
}
