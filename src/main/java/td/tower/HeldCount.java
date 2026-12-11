package td.tower;

import td.term.Term;

import java.util.Collections;
import java.util.List;

/**
 * A count a tower's own fight holds, which its sheet shows as a row of places: what it is and what it says, the kind
 * each held unit is, front first, how many places it has, and how far the next unit is toward the first free place.
 * How far the last held unit is toward going is its {@code state}'s clock.
 *
 * @param places at least as many as it holds
 * @param coming 0 to 1; 0 while nothing comes
 */
public record HeldCount(TowerBuffState state, List<Term> units, int places, float coming) {

    public HeldCount {
        units = List.copyOf(units);
        places = Math.max(places, units.size());
    }

    /** {@code state}'s count: {@code units} in {@code places}, nothing coming. */
    public static HeldCount of(TowerBuffState state, List<Term> units, int places) {
        return new HeldCount(state, units, places, 0f);
    }

    /** {@code count} units of {@code state}'s own term in {@code places}. */
    public static HeldCount stacks(TowerBuffState state, int count, int places) {
        return of(state, Collections.nCopies(count, state.term()), places);
    }

    public HeldCount withComing(float coming) {
        return new HeldCount(this.state, this.units, this.places, Math.clamp(coming, 0f, 1f));
    }

    /** How far the last held unit is through its wait before it goes, 0 to 1; 0 while none goes. */
    public float fading() {
        if (this.units.isEmpty() || this.state.remainingTicks().isEmpty() || this.state.clockTicks() <= 0) {
            return 0f;
        }
        return Math.clamp(1f - (float) this.state.remainingTicks().getAsInt() / this.state.clockTicks(), 0f, 1f);
    }
}
