package td.tower.scorcher;

import td.term.Term;
import td.term.TermText;

import java.util.Set;

/**
 * A fuel for the tank: Oil, which every Scorcher holds from the start, or what a captive gives. Its stream is the
 * tower's attack, so the tower holds no check for it; the fuel's numbers are its node's own.
 */
public final class FuelMechanic implements ScorcherMechanic {

    private final ScorcherFuel fuel;
    private final PreyHold hold;

    /** A fuel whose breath holds its prey as {@code hold} does: {@link PreyHold#none()} for one that lets it go. */
    public FuelMechanic(ScorcherFuel fuel, PreyHold hold) {
        this.fuel = fuel;
        this.hold = hold;
    }

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withFuel(this.fuel, this.hold);
    }

    @Override
    public Set<Term> applies() {
        return this.fuel.applies();
    }

    @Override
    public TermText describe() {
        return this.fuel.describe(this.hold);
    }
}
