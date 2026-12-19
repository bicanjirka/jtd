package td.tower.scorcher;

import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Unchained: the fuel the stream burns charges a bar, and once a cast's cost is in, the captive breaks loose and pours
 * the tower's own fire over its own shape. Each captive's cast costs its own; a captive switched in starts the bar over,
 * as a new wave does.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class UnchainedMechanic implements ScorcherMechanic {

    /** The fuel from the tank that earns one unit of Strain. */
    public static final float FUEL_PER_UNIT = 160f;

    private final float fuelPerUnit;
    /** The fuel it charges for; oil, which no captive gives, until a captive's is served. */
    private ScorcherFuel serving = ScorcherFuel.OIL;
    private Optional<AbilityCharge> charge = Optional.empty();

    /** Unchained whose bar earns a unit of Strain for every {@code fuelPerUnit} fuel the stream draws from its tank. */
    public UnchainedMechanic(float fuelPerUnit) {
        this.fuelPerUnit = fuelPerUnit;
    }

    @Override
    public void serve(ScorcherFuel fuel) {
        if (fuel != this.serving) {
            this.serving = fuel;
            this.charge = fuel.breakout().map(breakout -> new AbilityCharge(Ability.of(TowerTerm.UNCHAINED,
                    TowerTerm.STRAIN, breakout.cost())));
        }
    }

    @Override
    public void burned(float fuel) {
        this.charge.ifPresent(bar -> bar.earn(AbilityUnits.of(fuel / this.fuelPerUnit)));
    }

    @Override
    public boolean breaksLoose() {
        return true;
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.charge;
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.UNCHAINED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + Math.round(this.fuelPerUnit) + " fuel the stream pours from its tank earns a "
                        + "unit of ").plus(TowerTerm.STRAIN).plus(". Once a cast's cost is in and an enemy is on the board, "
                        + "the captive breaks loose in an ").plus(TowerTerm.UNCHAINED).plus(": its own shape, pouring the "
                        + "tower's ").plus(TowerTerm.FLAME).plus(" with what the tower's nodes put on an enemy, but none of "
                        + "its stream's bands, and a stop for whom it reaches. A cast costs ").plus(costs());
    }

    /** What a cast costs with each captive's fuel, from each captive's own cost. */
    private static TermText costs() {
        return TermText.join(", ", Arrays.stream(ScorcherFuel.values())
                .flatMap(fuel -> fuel.breakout().map(breakout -> TermText.of(breakout.cost() + " units with ")
                        .plus(fuel.term())).stream())
                .toList());
    }
}
