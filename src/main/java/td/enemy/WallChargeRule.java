package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/**
 * Charges each wall of its lane that it comes to the straight before, while that still stands and its fall would
 * shorten the lane: it runs behind a hide, a shield of a share of its full health, and reaching the wall brings it down,
 * the game held still a moment, and leaves it standing Dazed. Dazed on the way once its hide is broken, it is stopped:
 * it stands Dazed, the wall stands, and it charges that one no more. Every Daze it gives itself lasts its full time,
 * whatever its tenacity.
 *
 * @param hideByPhase  its hide at the start of each run, a share of its full health, the first phase's first; the last
 *                     holds for every phase after
 * @param stoppedTicks how long it stands Dazed once stopped
 * @param impactTicks  how long it stands Dazed once through
 */
public record WallChargeRule(List<Float> hideByPhase, int stoppedTicks, int impactTicks) implements EnemyMechanic {

    public WallChargeRule {
        hideByPhase = List.copyOf(hideByPhase);
        if (hideByPhase.isEmpty() || hideByPhase.stream().anyMatch(hide -> hide <= 0f) || stoppedTicks < 1 || impactTicks < 1) {
            throw new IllegalArgumentException("A charge has a hide in every phase and Dazes it: " + hideByPhase);
        }
    }

    /** Its hide at the start of a run in {@code phase}, the first being 0, as a share of full health. */
    public float hideIn(int phase) {
        return this.hideByPhase.get(Math.min(phase, this.hideByPhase.size() - 1));
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobWallCharge(this);
    }

    @Override
    public Optional<AbilityEntry> entry() {
        StringBuilder later = new StringBuilder();
        for (int phase = 1; phase < this.hideByPhase.size(); phase++) {
            later.append(", ").append(TermNumbers.percent(this.hideByPhase.get(phase))).append(' ')
                    .append(PhaseSpan.from(phase).told());
        }
        return Optional.of(new AbilityEntry(AbilityTerm.CHARGE, TermText.of("runs at each wall it can bring down as it comes to it,"
                + " behind a hide of " + TermNumbers.percent(this.hideIn(0)) + later + " of its full health, and brings it down;"
                + " then it stands Dazed " + seconds(this.impactTicks) + ". Dazed on the way once the hide is broken, it stands"
                + " Dazed " + seconds(this.stoppedTicks) + " and the wall stands. Its tenacity shortens neither")));
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
