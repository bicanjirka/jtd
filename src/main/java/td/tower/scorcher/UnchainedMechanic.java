package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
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
 * Unchained: the fuel the stream burns charges a bar, and once a cast's cost is in, the captive breaks loose over the
 * biggest crowd the tower may see and pours the tower's own fire in its own shape. Each captive's cast costs its own; a
 * captive switched in starts the bar over, as a new wave does.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class UnchainedMechanic implements ScorcherMechanic {

    /** The fuel from the tank that earns one unit of Strain. */
    public static final float FUEL_PER_UNIT = 160f;

    private final float fuelPerUnit;
    // Earned on the game loop; a save reads the charge from any thread, so the fuel and its charge are one value
    // replaced whole.
    private volatile Serving serving = new Serving(ScorcherFuel.OIL, Optional.empty());

    /** Unchained whose bar earns a unit of Strain for every {@code fuelPerUnit} fuel the stream draws from its tank. */
    public UnchainedMechanic(float fuelPerUnit) {
        this.fuelPerUnit = fuelPerUnit;
    }

    @Override
    public void serve(ScorcherFuel fuel) {
        if (fuel != this.serving.fuel()) {
            this.serving = new Serving(fuel, fuel.breakout().map(breakout -> new AbilityCharge(
                    Ability.of(TowerTerm.UNCHAINED, TowerTerm.STRAIN, breakout.cost()))));
        }
    }

    @Override
    public void burned(float fuel) {
        this.serving.charge().ifPresent(bar -> bar.earn(AbilityUnits.of(fuel / this.fuelPerUnit)));
    }

    @Override
    public boolean breaksLoose() {
        return true;
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.serving.charge();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.UNCHAINED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + Math.round(this.fuelPerUnit) + " fuel the stream pours from its tank earns a "
                        + "unit of ").plus(TowerTerm.STRAIN).plus(". Once a cast's cost is in, the captive breaks "
                        + "loose in an ").plus(TowerTerm.UNCHAINED).plus(" over the biggest crowd the tower may see, "
                        + "anywhere on the board, inside its own reach too: the enemy it may see with the most others "
                        + "it may see within " + TermNumbers.cells(LooseCaptives.RADIUS_CELLS) + ". While it sees no "
                        + "enemy, the full bar waits. "
                        + "A loose captive pours the tower's ").plus(TowerTerm.FLAME).plus(" with what the tower's nodes "
                        + "put on an enemy, but none of its stream's bands. ").plus(TermText.join(". ",
                        Arrays.stream(ScorcherFuel.values())
                                .flatMap(fuel -> fuel.breakout().map(breakout -> cast(fuel, breakout)).stream())
                                .toList()));
    }

    /** What the cast of the captive {@code fuel} is drained from does, and what it costs. */
    private static TermText cast(ScorcherFuel fuel, Breakout breakout) {
        TermText stop = TermText.of(breakout.freezes() ? EffectKind.FREEZE : EffectKind.DAZED)
                .plus(" for " + TermNumbers.seconds(LooseCaptives.STOP_SECONDS));
        TermText text = TermText.of("With ").plus(fuel.term()).plus(", for " + breakout.cost() + " units, ");
        if (breakout.hovers()) {
            return text.plus("it hovers over the crowd for " + TermNumbers.seconds(LooseCaptives.HOVER_SECONDS)
                    + ", pouring " + TermNumbers.times(LooseCaptives.HEAT) + " the tower's ").plus(TowerTerm.FLAME)
                    .plus(" as its fuel does into every enemy within " + TermNumbers.cells(LooseCaptives.RADIUS_CELLS)
                            + "; each enemy there as it breaks loose gets ").plus(stop);
        }
        return text.plus("it flies at " + TermNumbers.number(LooseCaptives.FLIGHT_CELLS_PER_SECOND) + " cells a second "
                + "across the whole board, from the edge behind the tower through the tower and the crowd; each enemy "
                + "within " + TermNumbers.cells(LooseCaptives.FLIGHT_WIDTH_CELLS) + " of its line takes "
                + TermNumbers.seconds(LooseCaptives.FLIGHT_POUR_SECONDS) + " of the tower's ").plus(TowerTerm.FLAME)
                .plus(" at once, only the first time, and ").plus(stop)
                .plus("; when the tower's breath leaves a line of ground alight, the flight lays its patches all "
                        + "along its way");
    }

    /** The fuel it charges for, oil (which no captive gives) until a captive's is served, and that captive's charge. */
    private record Serving(ScorcherFuel fuel, Optional<AbilityCharge> charge) {
    }
}
